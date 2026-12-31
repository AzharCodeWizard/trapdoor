package io.github.azharcodewizard.trapdoor.okhttp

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
import kotlinx.coroutines.runBlocking
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

class TrapdoorOkHttpInterceptor(
    private val engine: TrapdoorEngine = Trapdoor
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (engine.mockMode.value == MockMode.OFF) {
            return chain.proceed(request)
        }

        val startedAtMs = engine.clock.nowEpochMs()
        val txId = engine.allocateTransactionId()
        val requestSnapshot = snapshotRequest(request)

        val evaluation = engine.evaluate(requestSnapshot)
        if (evaluation is RuleEvaluation.Synthetic) {
            val spec = evaluation.response
            sleepIfNeeded(spec.delayMs)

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

            val synthetic = buildSyntheticResponse(request, spec)
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = snapshotFromSpec(spec),
                    source = TrafficSource.MOCKED,
                    matchedRuleId = evaluation.ruleId,
                    matchedRuleName = evaluation.ruleName
                )
            )
            return synthetic
        }

        val inFlight = engine.inFlightInterceptor
        if (inFlight != null) {
            val preDecision = runBlocking { inFlight.decide(requestSnapshot, null) }
            if (preDecision is InFlightDecision.Override) {
                val spec = preDecision.response
                sleepIfNeeded(spec.delayMs)
                val overrideResponse = buildSyntheticResponse(request, spec)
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
                return overrideResponse
            }
        }

        val response = try {
            chain.proceed(request)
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

        val rawBody = response.body
        val mediaType = rawBody.contentType()
        val contentType = mediaType?.toString() ?: response.header("Content-Type")
        val contentLength = rawBody.contentLength()
        val isBinary = isBinaryContentType(contentType)
        val shouldSkipBody = (!engine.config.captureBinaryBodies && isBinary) ||
            (contentLength > engine.config.maxBodyBytes && evaluation !is RuleEvaluation.PatchLive)

        if (shouldSkipBody && inFlight == null) {
            engine.recordTransaction(
                HttpTransaction(
                    id = txId,
                    startedAtMs = startedAtMs,
                    durationMs = (engine.clock.nowEpochMs() - startedAtMs).coerceAtLeast(0L),
                    request = requestSnapshot,
                    response = HttpResponseSnapshot(
                        statusCode = response.code,
                        statusMessage = response.message,
                        headers = flattenHeaders(response.headers),
                        body = null,
                        contentType = contentType,
                        bodyTruncated = true
                    ),
                    source = TrafficSource.LIVE
                )
            )
            return response
        }

        val rawBytes = rawBody.bytes()
        val truncated = rawBytes.size > engine.config.maxBodyBytes && evaluation !is RuleEvaluation.PatchLive
        val capturedText = if (isBinary && !engine.config.captureBinaryBodies) {
            null
        } else {
            val slice = if (truncated) rawBytes.copyOf(engine.config.maxBodyBytes) else rawBytes
            slice.decodeToString()
        }

        var finalBytes = rawBytes
        var finalCode = response.code
        var finalMessage = response.message
        var finalHeaders = response.headers
        var finalSource = TrafficSource.LIVE
        var matchedRuleId: String? = null
        var matchedRuleName: String? = null
        var finalBodyText = capturedText

        if (evaluation is RuleEvaluation.PatchLive) {
            val spec = evaluation.response
            sleepIfNeeded(spec.delayMs)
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
            if (spec.statusCode != 200 || response.code == 200) {
                finalCode = spec.statusCode
                finalMessage = spec.statusMessage
            }
            if (spec.headers.isNotEmpty()) {
                val merged = response.headers.newBuilder()
                spec.headers.forEach { (key, value) -> merged[key] = value }
                finalHeaders = merged.build()
            }
            finalSource = TrafficSource.PATCHED
            matchedRuleId = evaluation.ruleId
            matchedRuleName = evaluation.ruleName
        }

        val liveSnapshot = HttpResponseSnapshot(
            statusCode = finalCode,
            statusMessage = finalMessage,
            headers = flattenHeaders(finalHeaders),
            body = finalBodyText,
            contentType = contentType,
            bodyTruncated = truncated
        )

        if (inFlight != null) {
            val postDecision = runBlocking { inFlight.decide(requestSnapshot, liveSnapshot) }
            if (postDecision is InFlightDecision.Override) {
                val spec = postDecision.response
                sleepIfNeeded(spec.delayMs)
                val overrideResponse = buildSyntheticResponse(request, spec)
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
                return overrideResponse
            }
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

        val rebuiltHeaders = finalHeaders.newBuilder()
            .removeAll("Content-Encoding")
            .set("Content-Length", finalBytes.size.toString())
            .build()

        return response.newBuilder()
            .code(finalCode)
            .message(finalMessage)
            .headers(rebuiltHeaders)
            .body(finalBytes.toResponseBody(mediaType))
            .build()
    }

    private fun buildSyntheticResponse(request: Request, spec: MockResponseSpec): Response {
        val mediaType = spec.contentType?.toMediaTypeOrNull()
        val bodyBytes = spec.body.encodeToByteArray()
        val headersBuilder = Headers.Builder()
        spec.headers.forEach { (key, value) -> headersBuilder.add(key, value) }
        val specContentType = spec.contentType
        if (specContentType != null && headersBuilder["Content-Type"] == null) {
            headersBuilder["Content-Type"] = specContentType
        }
        headersBuilder["Content-Length"] = bodyBytes.size.toString()

        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(spec.statusCode)
            .message(spec.statusMessage)
            .headers(headersBuilder.build())
            .body(bodyBytes.toResponseBody(mediaType))
            .build()
    }

    private fun snapshotRequest(request: Request): HttpRequestSnapshot {
        val url = request.url
        val queryMap = linkedMapOf<String, String>()
        url.queryParameterNames.forEach { name ->
            queryMap[name] = url.queryParameterValues(name).filterNotNull().joinToString(",")
        }
        val requestBody = request.body
        val contentType = requestBody?.contentType()?.toString() ?: request.header("Content-Type")
        var bodyText: String? = null
        var truncated = false

        if (requestBody != null && !requestBody.isOneShot() && !requestBody.isDuplex()) {
            val buffer = Buffer()
            runCatching { requestBody.writeTo(buffer) }
            val max = engine.config.maxBodyBytes.toLong()
            truncated = buffer.size > max
            val byteCount = minOf(buffer.size, max)
            bodyText = buffer.readUtf8(byteCount)
        }

        return HttpRequestSnapshot(
            method = request.method.uppercase(),
            url = url.toString(),
            host = url.host,
            path = url.encodedPath.ifEmpty { "/" },
            queryParams = queryMap,
            headers = flattenHeaders(request.headers),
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
        val result = linkedMapOf<String, String>()
        for (i in 0 until headers.size) {
            result[headers.name(i)] = headers.value(i)
        }
        return result
    }

    private fun sleepIfNeeded(delayMs: Long) {
        if (delayMs <= 0L) return
        try {
            Thread.sleep(delayMs)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw InterruptedIOException("Trapdoor delay interrupted")
        }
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
            FaultKind.TIMEOUT -> SocketTimeoutException(message)
            else -> IOException(message)
        }
    }

    companion object {
        private const val IN_FLIGHT_RULE_ID: String = "__trapdoor_in_flight__"
    }
}
