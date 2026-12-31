package io.github.azharcodewizard.trapdoor

import kotlinx.serialization.Serializable

@Serializable
enum class MockMode {
    OFF,
    PASSTHROUGH_RECORD,
    MOCK_FIRST,
    MOCK_ONLY
}

@Serializable
enum class TrafficSource {
    LIVE,
    MOCKED,
    PATCHED,
    FAULT
}

@Serializable
enum class FaultKind {
    NONE,
    IO_FAILURE,
    TIMEOUT
}

@Serializable
data class HttpRequestSnapshot(
    val method: String,
    val url: String,
    val host: String,
    val path: String,
    val queryParams: Map<String, String> = emptyMap(),
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val contentType: String? = null,
    val bodyTruncated: Boolean = false
)

@Serializable
data class HttpResponseSnapshot(
    val statusCode: Int,
    val statusMessage: String = "",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val contentType: String? = null,
    val bodyTruncated: Boolean = false
)

@Serializable
data class HttpTransaction(
    val id: Long,
    val startedAtMs: Long,
    val durationMs: Long,
    val request: HttpRequestSnapshot,
    val response: HttpResponseSnapshot? = null,
    val errorMessage: String? = null,
    val source: TrafficSource = TrafficSource.LIVE,
    val matchedRuleId: String? = null,
    val matchedRuleName: String? = null
)

@Serializable
data class MockMatcher(
    val methods: Set<String> = emptySet(),
    val hostRegex: String? = null,
    val pathRegex: String? = null,
    val queryEquals: Map<String, String> = emptyMap(),
    val headerEquals: Map<String, String> = emptyMap(),
    val bodyContains: String? = null
)

@Serializable
data class MockPatch(
    val set: Map<String, String> = emptyMap(),
    val remove: Set<String> = emptySet()
)

@Serializable
data class MockResponseSpec(
    val statusCode: Int = 200,
    val statusMessage: String = defaultReasonPhrase(statusCode),
    val headers: Map<String, String> = mapOf("Content-Type" to "application/json"),
    val body: String = "",
    val contentType: String? = "application/json",
    val delayMs: Long = 0L,
    val fault: FaultKind = FaultKind.NONE,
    val faultMessage: String? = null,
    val patch: MockPatch? = null,
    val passthrough: Boolean = false
) {
    init {
        require(statusCode in 100..599) { "statusCode must be between 100 and 599" }
        require(delayMs >= 0L) { "delayMs must not be negative" }
    }

    companion object {
        fun defaultReasonPhrase(code: Int): String = when (code) {
            200 -> "OK"
            201 -> "Created"
            204 -> "No Content"
            304 -> "Not Modified"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            408 -> "Request Timeout"
            409 -> "Conflict"
            422 -> "Unprocessable Entity"
            429 -> "Too Many Requests"
            500 -> "Internal Server Error"
            502 -> "Bad Gateway"
            503 -> "Service Unavailable"
            504 -> "Gateway Timeout"
            else -> ""
        }
    }
}

@Serializable
data class MockRule(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val priority: Int = 0,
    val maxHits: Int? = null,
    val sequence: List<MockResponseSpec>,
    val matcher: MockMatcher
) {
    init {
        require(id.isNotBlank()) { "rule id must not be blank" }
        require(name.isNotBlank()) { "rule name must not be blank" }
        require(sequence.isNotEmpty()) { "rule sequence must contain at least one response" }
        require(maxHits == null || maxHits > 0) { "maxHits must be greater than zero when set" }
    }
}

@Serializable
data class CassetteEntry(
    val method: String,
    val url: String,
    val host: String,
    val path: String,
    val queryParams: Map<String, String> = emptyMap(),
    val requestHeaders: Map<String, String> = emptyMap(),
    val requestBody: String? = null,
    val statusCode: Int,
    val statusMessage: String = "",
    val responseHeaders: Map<String, String> = emptyMap(),
    val responseContentType: String? = null,
    val responseBody: String? = null
)

@Serializable
data class Cassette(
    val name: String,
    val createdAtMs: Long,
    val entries: List<CassetteEntry>
)

sealed interface RuleEvaluation {
    data object NoMatch : RuleEvaluation

    data class Synthetic(
        val ruleId: String,
        val ruleName: String,
        val response: MockResponseSpec
    ) : RuleEvaluation

    data class PatchLive(
        val ruleId: String,
        val ruleName: String,
        val response: MockResponseSpec
    ) : RuleEvaluation
}

sealed interface InFlightDecision {
    data object Proceed : InFlightDecision
    data class Override(val response: MockResponseSpec) : InFlightDecision
}

fun interface InFlightInterceptor {
    suspend fun decide(
        request: HttpRequestSnapshot,
        liveResponse: HttpResponseSnapshot?
    ): InFlightDecision
}
