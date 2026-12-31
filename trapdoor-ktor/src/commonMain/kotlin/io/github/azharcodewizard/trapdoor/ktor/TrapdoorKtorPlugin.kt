package io.github.azharcodewizard.trapdoor.ktor

import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.HttpRequestSnapshot
import io.github.azharcodewizard.trapdoor.HttpResponseSnapshot
import io.github.azharcodewizard.trapdoor.HttpTransaction
import io.github.azharcodewizard.trapdoor.InFlightDecision
import io.github.azharcodewizard.trapdoor.MockMode
import io.github.azharcodewizard.trapdoor.MockResponseSpec
import io.github.azharcodewizard.trapdoor.RuleEvaluation
import io.github.azharcodewizard.trapdoor.TrafficSource
import io.github.azharcodewizard.trapdoor.Trapdoor
import io.github.azharcodewizard.trapdoor.TrapdoorEngine
import io.ktor.client.HttpClient
import io.ktor.client.call.HttpClientCall
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.utils.EmptyContent
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.InternalAPI
import io.ktor.utils.io.toByteArray
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.io.IOException

class TrapdoorKtorConfig {
    var engine: TrapdoorEngine = Trapdoor
}

class TrapdoorTimeoutException(message: String) : IOException(message)

@OptIn(InternalAPI::class)
val TrapdoorKtorPlugin: ClientPlugin<TrapdoorKtorConfig> = createClientPlugin(
    name = "TrapdoorKtorPlugin",
    createConfiguration = ::TrapdoorKtorConfig
) {
    val engine = pluginConfig.engine

    on(Send) { requestBuilder ->
        val mode = engine.mockMode.value
        if (mode == MockMode.OFF) {
            return@on proceed(requestBuilder)
        }

        val startedAtMs = engine.clock.nowEpochMs()
        val txId = engine.allocateTransactionId()
        val requestSnapshot = snapshotRequest(requestBuilder, engine)

        val evaluation = engine.evaluate(requestSnapshot)
        if (evaluation is RuleEvaluation.Synthetic) {
            val spec = evaluation.response
            if (spec.delayMs > 0L) delay(spec.delayMs)

            if (spec.fault != FaultKind.NONE) {
                val exception = createFaultException(spec)
                engine.recordTransaction(
                    HttpTransaction(
                        id = txId,
                        startedAtMs = startedAtMs,
                        durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                        request = requestSnapshot,
                        response = null,
                        errorMessage = exception.message ?: spec.fault.name,
                        source = TrafficSource.FAULT,
                        matchedRuleId = evaluation.ruleId,
                        matchedRuleName = evaluation.ruleName
                    )
                )
                throw exception
            }

            val syntheticCall = buildSyntheticCall(client, requestBuilder, spec)
            val responseSnapshot = snapshotFromSpec(spec)
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = responseSnapshot,
                    source = TrafficSource.MOCKED,
                    matchedRuleId = evaluation.ruleId,
                    matchedRuleName = evaluation.ruleName
                )
            )
            return@on syntheticCall
        }

        val preDecision = engine.inFlightInterceptor?.decide(requestSnapshot, null)
        if (preDecision is InFlightDecision.Override) {
            val spec = preDecision.response
            if (spec.delayMs > 0L) delay(spec.delayMs)
            val overrideCall = buildSyntheticCall(client, requestBuilder, spec)
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = snapshotFromSpec(spec),
                    source = TrafficSource.MOCKED,
                    matchedRuleId = IN_FLIGHT_RULE_ID,
                    matchedRuleName = "In-Flight Override"
                )
            )
            return@on overrideCall
        }

        val call = try {
            proceed(requestBuilder)
        } catch (t: Throwable) {
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = null,
                    errorMessage = t.message ?: t::class.simpleName,
                    source = TrafficSource.LIVE
                )
            )
            throw t
        }

        val response = call.response
        val contentType = response.headers[HttpHeaders.ContentType]
        val contentLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
        val isBinary = isBinaryContentType(contentType)
        val shouldSkipBody = (!engine.config.captureBinaryBodies && isBinary) ||
            (contentLength != null && contentLength > engine.config.maxBodyBytes && evaluation !is RuleEvaluation.PatchLive)

        if (shouldSkipBody && engine.inFlightInterceptor == null) {
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = HttpResponseSnapshot(
                        statusCode = response.status.value,
                        statusMessage = response.status.description,
                        headers = flattenHeaders(response.headers),
                        body = null,
                        contentType = contentType,
                        bodyTruncated = true
                    ),
                    source = TrafficSource.LIVE
                )
            )
            return@on call
        }

        val rawBytes = response.bodyAsChannel().toByteArray()
        val truncated = rawBytes.size > engine.config.maxBodyBytes && evaluation !is RuleEvaluation.PatchLive
        val capturedText = if (isBinary && !engine.config.captureBinaryBodies) {
            null
        } else {
            val slice = if (truncated) rawBytes.copyOf(engine.config.maxBodyBytes) else rawBytes
            slice.decodeToString()
        }

        var finalBytes = rawBytes
        var finalStatus = response.status
        var finalHeaders = response.headers
        var finalSource = TrafficSource.LIVE
        var matchedRuleId: String? = null
        var matchedRuleName: String? = null
        var finalBodyText = capturedText

        if (evaluation is RuleEvaluation.PatchLive) {
            val spec = evaluation.response
            if (spec.delayMs > 0L) delay(spec.delayMs)
            val patch = spec.patch
            val patchedText = if (patch != null && capturedText != null) {
                engine.patcher.apply(capturedText, patch)
            } else {
                capturedText
            }
            if (patchedText != null) {
                finalBodyText = patchedText
                finalBytes = patchedText.encodeToByteArray()
            }
            if (spec.statusCode != 200 || response.status.value == 200) {
                finalStatus = HttpStatusCode(spec.statusCode, spec.statusMessage)
            }
            if (spec.headers.isNotEmpty()) {
                finalHeaders = mergeHeaders(response.headers, spec.headers)
            }
            finalSource = TrafficSource.PATCHED
            matchedRuleId = evaluation.ruleId
            matchedRuleName = evaluation.ruleName
        }

        val liveSnapshot = HttpResponseSnapshot(
            statusCode = finalStatus.value,
            statusMessage = finalStatus.description,
            headers = flattenHeaders(finalHeaders),
            body = finalBodyText,
            contentType = finalHeaders[HttpHeaders.ContentType] ?: contentType,
            bodyTruncated = truncated
        )

        val postDecision = engine.inFlightInterceptor?.decide(requestSnapshot, liveSnapshot)
        if (postDecision is InFlightDecision.Override) {
            val spec = postDecision.response
            if (spec.delayMs > 0L) delay(spec.delayMs)
            response.coroutineContext.cancel()
            val overrideCall = buildSyntheticCall(client, requestBuilder, spec)
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = snapshotFromSpec(spec),
                    source = TrafficSource.PATCHED,
                    matchedRuleId = IN_FLIGHT_RULE_ID,
                    matchedRuleName = "In-Flight Override"
                )
            )
            return@on overrideCall
        }

        engine.recordTransaction(
            HttpTransaction(
                id = txId,
                startedAtMs = startedAtMs,
                durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                request = requestSnapshot,
                response = liveSnapshot,
                source = finalSource,
                matchedRuleId = matchedRuleId,
                matchedRuleName = matchedRuleName
            )
        )

        val rebuiltHeaders = sanitizeContentLength(finalHeaders, finalBytes.size)
        val requestData = buildRequestData(requestBuilder)
        val responseData = HttpResponseData(
            statusCode = finalStatus,
            requestTime = response.requestTime,
            headers = rebuiltHeaders,
            version = response.version,
            body = ByteReadChannel(finalBytes),
            callContext = response.coroutineContext
        )
        HttpClientCall(client, requestData, responseData)
    }
}

@OptIn(InternalAPI::class)
private fun buildSyntheticCall(
    client: HttpClient,
    requestBuilder: HttpRequestBuilder,
    spec: MockResponseSpec
): HttpClientCall {
    val bodyBytes = spec.body.encodeToByteArray()
    val headerPairs = spec.headers.entries.map { it.key to listOf(it.value) }.toMap().toMutableMap()
    val specContentType = spec.contentType
    if (specContentType != null && headerPairs.keys.none { it.equals(HttpHeaders.ContentType, ignoreCase = true) }) {
        headerPairs[HttpHeaders.ContentType] = listOf(specContentType)
    }
    headerPairs[HttpHeaders.ContentLength] = listOf(bodyBytes.size.toString())

    val requestData = buildRequestData(requestBuilder)
    val responseData = HttpResponseData(
        statusCode = HttpStatusCode(spec.statusCode, spec.statusMessage),
        requestTime = GMTDate(),
        headers = Headers.build {
            headerPairs.forEach { (key, values) -> appendAll(key, values) }
        },
        version = HttpProtocolVersion.HTTP_1_1,
        body = ByteReadChannel(bodyBytes),
        callContext = requestBuilder.executionContext
    )
    return HttpClientCall(client, requestData, responseData)
}

@OptIn(InternalAPI::class)
private fun buildRequestData(builder: HttpRequestBuilder): HttpRequestData = HttpRequestData(
    url = builder.url.build(),
    method = builder.method,
    headers = builder.headers.build(),
    body = builder.body as? OutgoingContent ?: EmptyContent,
    executionContext = builder.executionContext,
    attributes = builder.attributes
)

private fun snapshotRequest(builder: HttpRequestBuilder, engine: TrapdoorEngine): HttpRequestSnapshot {
    val builtUrl = builder.url.build()
    val headersMap = flattenHeaders(builder.headers.build())
    val outgoing = builder.body as? OutgoingContent
    val contentType = outgoing?.contentType?.toString()
        ?: headersMap.entries.firstOrNull { it.key.equals(HttpHeaders.ContentType, ignoreCase = true) }?.value

    val rawBodyBytes = (outgoing as? OutgoingContent.ByteArrayContent)?.bytes()
    val truncated = rawBodyBytes != null && rawBodyBytes.size > engine.config.maxBodyBytes
    val bodyText = rawBodyBytes?.let { bytes ->
        val slice = if (truncated) bytes.copyOf(engine.config.maxBodyBytes) else bytes
        slice.decodeToString()
    }
    val queryMap = linkedMapOf<String, String>()
    builtUrl.parameters.forEach { key, values ->
        queryMap[key] = values.joinToString(",")
    }

    return HttpRequestSnapshot(
        method = builder.method.value.uppercase(),
        url = builtUrl.toString(),
        host = builtUrl.host,
        path = builtUrl.encodedPath.ifEmpty { "/" },
        queryParams = queryMap,
        headers = headersMap,
        body = bodyText,
        contentType = contentType,
        bodyTruncated = truncated
    )
}

private fun snapshotFromSpec(spec: MockResponseSpec): HttpResponseSnapshot = HttpResponseSnapshot(
    statusCode = spec.statusCode,
    statusMessage = spec.statusMessage,
    headers = spec.headers,
    body = spec.body,
    contentType = spec.contentType
)

private fun flattenHeaders(headers: Headers): Map<String, String> {
    val map = linkedMapOf<String, String>()
    headers.forEach { name, values ->
        map[name] = values.joinToString(", ")
    }
    return map
}

private fun mergeHeaders(base: Headers, overrides: Map<String, String>): Headers = Headers.build {
    val overrideKeys = overrides.keys.map { it.lowercase() }.toSet()
    base.forEach { name, values ->
        if (name.lowercase() !in overrideKeys) {
            appendAll(name, values)
        }
    }
    overrides.forEach { (key, value) -> append(key, value) }
}

private fun sanitizeContentLength(base: Headers, newLength: Int): Headers = Headers.build {
    base.forEach { name, values ->
        if (!name.equals(HttpHeaders.ContentLength, ignoreCase = true) &&
            !name.equals(HttpHeaders.ContentEncoding, ignoreCase = true)
        ) {
            appendAll(name, values)
        }
    }
    append(HttpHeaders.ContentLength, newLength.toString())
}

private fun isBinaryContentType(contentType: String?): Boolean {
    if (contentType == null) return false
    val normalized = contentType.lowercase()
    return normalized.startsWith("image/") ||
        normalized.startsWith("video/") ||
        normalized.startsWith("audio/") ||
        normalized.startsWith("font/") ||
        normalized.contains("octet-stream") ||
        normalized.contains("application/pdf") ||
        normalized.contains("application/zip")
}

private fun createFaultException(spec: MockResponseSpec): IOException {
    val message = spec.faultMessage ?: "Trapdoor injected fault: ${spec.fault.name}"
    return when (spec.fault) {
        FaultKind.TIMEOUT -> TrapdoorTimeoutException(message)
        else -> IOException(message)
    }
}

private const val IN_FLIGHT_RULE_ID: String = "__trapdoor_in_flight__"
