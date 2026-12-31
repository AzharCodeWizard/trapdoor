package io.github.azharcodewizard.trapdoor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TrapdoorConfig(
    val maxTransactions: Int = 200,
    val maxBodyBytes: Int = 256 * 1024,
    val defaultMockMode: MockMode = MockMode.OFF,
    val redactedHeaders: Set<String> = DEFAULT_REDACTED_HEADERS,
    val redactedJsonKeys: Set<String> = DEFAULT_REDACTED_JSON_KEYS,
    val captureBinaryBodies: Boolean = false
) {
    companion object {
        val DEFAULT_REDACTED_HEADERS: Set<String> = emptySet()
        val DEFAULT_REDACTED_JSON_KEYS: Set<String> = emptySet()
    }
}

enum class MockMode {
    OFF,
    PASSTHROUGH_RECORD,
    MOCK_FIRST,
    MOCK_ONLY
}

enum class TrafficSource {
    LIVE,
    MOCKED,
    PATCHED,
    FAULT
}

enum class FaultKind {
    NONE,
    IO_FAILURE,
    TIMEOUT
}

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

data class HttpResponseSnapshot(
    val statusCode: Int,
    val statusMessage: String = "",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val contentType: String? = null,
    val bodyTruncated: Boolean = false
)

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

data class MockMatcher(
    val methods: Set<String> = emptySet(),
    val hostRegex: String? = null,
    val pathRegex: String? = null,
    val queryEquals: Map<String, String> = emptyMap(),
    val headerEquals: Map<String, String> = emptyMap(),
    val bodyContains: String? = null
)

data class MockPatch(
    val set: Map<String, String> = emptyMap(),
    val remove: Set<String> = emptySet()
)

data class MockResponseSpec(
    val statusCode: Int = 200,
    val statusMessage: String = "",
    val headers: Map<String, String> = emptyMap(),
    val body: String = "",
    val contentType: String? = "application/json",
    val delayMs: Long = 0L,
    val fault: FaultKind = FaultKind.NONE,
    val faultMessage: String? = null,
    val patch: MockPatch? = null,
    val passthrough: Boolean = false
)

data class MockRule(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val priority: Int = 0,
    val maxHits: Int? = null,
    val sequence: List<MockResponseSpec>,
    val matcher: MockMatcher
)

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

data class Cassette(
    val name: String,
    val createdAtMs: Long,
    val entries: List<CassetteEntry>
)

sealed interface RuleEvaluation {
    data object NoMatch : RuleEvaluation
    data class Synthetic(val ruleId: String, val ruleName: String, val response: MockResponseSpec) : RuleEvaluation
    data class PatchLive(val ruleId: String, val ruleName: String, val response: MockResponseSpec) : RuleEvaluation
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

interface TrapdoorClock {
    fun nowEpochMs(): Long
}

interface TrafficRedactor {
    fun isSensitiveHeader(name: String): Boolean
    fun isSensitiveJsonKey(key: String): Boolean
    fun redactHeaders(headers: Map<String, String>): Map<String, String>
    fun redactBody(body: String?, contentType: String?): String?
}

class JsonPatcher {
    fun apply(body: String, patch: MockPatch): String = body
}

class MockRuleDslBuilder internal constructor() {
    fun id(value: String) = Unit
    fun name(value: String) = Unit
    fun enabled(value: Boolean) = Unit
    fun priority(value: Int) = Unit
    fun once() = Unit
    fun maxHits(count: Int) = Unit
    fun get(path: String, host: String? = null) = Unit
    fun post(path: String, host: String? = null) = Unit
    fun put(path: String, host: String? = null) = Unit
    fun patch(path: String, host: String? = null) = Unit
    fun delete(path: String, host: String? = null) = Unit
    fun match(method: String? = null, path: String? = null, host: String? = null) = Unit
    fun query(key: String, value: String) = Unit
    fun header(key: String, value: String) = Unit
    fun bodyContains(substring: String) = Unit
    fun respond(
        statusCode: Int = 200,
        body: String = "",
        headers: Map<String, String> = emptyMap(),
        contentType: String? = "application/json",
        delayMs: Long = 0L
    ) = Unit
    fun respondFault(fault: FaultKind = FaultKind.IO_FAILURE, message: String? = null, delayMs: Long = 0L) = Unit
    fun respondPatch(
        set: Map<String, String> = emptyMap(),
        remove: Set<String> = emptySet(),
        statusCodeOverride: Int? = null,
        delayMs: Long = 0L
    ) = Unit
    fun respondSequence(vararg specs: MockResponseSpec) = Unit
}

interface MockRuleEngine {
    val mockMode: StateFlow<MockMode>
    val mockRules: StateFlow<List<MockRule>>

    fun setMockMode(mode: MockMode)
    fun addMockRule(rule: MockRule)
    fun addMockRule(block: MockRuleDslBuilder.() -> Unit): MockRule
    fun updateRuleEnabled(ruleId: String, enabled: Boolean)
    fun removeMockRule(ruleId: String)
    fun clearMockRules()
    fun resetRuleHits()
    fun ruleHitCount(ruleId: String): Int
    fun evaluate(request: HttpRequestSnapshot): RuleEvaluation
}

interface TransactionStore {
    val transactions: StateFlow<List<HttpTransaction>>

    fun allocateTransactionId(): Long
    fun recordTransaction(transaction: HttpTransaction)
    fun findTransaction(id: Long): HttpTransaction?
    fun deleteTransaction(id: Long)
    fun clearTransactions()
}

interface CassetteCodec {
    fun buildCassette(name: String, transactions: List<HttpTransaction>): Cassette
    fun encodeCassette(cassette: Cassette): String
    fun decodeCassette(json: String): Cassette
    fun encodeRules(rules: List<MockRule>): String
    fun decodeRules(json: String): List<MockRule>
    fun toCurl(transaction: HttpTransaction): String
    fun toKotlinMockRuleSnippet(transaction: HttpTransaction): String
}

interface TrapdoorEngine : MockRuleEngine, TransactionStore, CassetteCodec {
    val config: TrapdoorConfig
    val isOpen: StateFlow<Boolean>
    val inFlightInterceptor: InFlightInterceptor?
    val redactor: TrafficRedactor
    val patcher: JsonPatcher
    val clock: TrapdoorClock

    fun open()
    fun close()
    fun toggleOpen()
    fun setInFlightInterceptor(interceptor: InFlightInterceptor?)
    fun createRuleFromTransaction(
        transactionId: Long,
        name: String? = null,
        overrideStatusCode: Int? = null,
        overrideBody: String? = null,
        delayMs: Long = 0L,
        maxHits: Int? = null
    ): MockRule?
    fun exportCassette(name: String): Cassette
    fun loadCassetteAsRules(cassette: Cassette, priority: Int = 0)
}

object Trapdoor : TrapdoorEngine {
    private val emptyRulesFlow = MutableStateFlow<List<MockRule>>(emptyList()).asStateFlow()
    private val emptyTransactionsFlow = MutableStateFlow<List<HttpTransaction>>(emptyList()).asStateFlow()
    private val offModeFlow = MutableStateFlow(MockMode.OFF).asStateFlow()
    private val closedFlow = MutableStateFlow(false).asStateFlow()

    override val config: TrapdoorConfig = TrapdoorConfig()
    override val isOpen: StateFlow<Boolean> = closedFlow
    override val inFlightInterceptor: InFlightInterceptor? = null
    override val redactor: TrafficRedactor = object : TrafficRedactor {
        override fun isSensitiveHeader(name: String): Boolean = false
        override fun isSensitiveJsonKey(key: String): Boolean = false
        override fun redactHeaders(headers: Map<String, String>): Map<String, String> = headers
        override fun redactBody(body: String?, contentType: String?): String? = body
    }
    override val patcher: JsonPatcher = JsonPatcher()
    override val clock: TrapdoorClock = object : TrapdoorClock {
        override fun nowEpochMs(): Long = 0L
    }
    override val mockMode: StateFlow<MockMode> = offModeFlow
    override val mockRules: StateFlow<List<MockRule>> = emptyRulesFlow
    override val transactions: StateFlow<List<HttpTransaction>> = emptyTransactionsFlow

    fun configure(config: TrapdoorConfig = TrapdoorConfig(), engine: TrapdoorEngine = this) = Unit
    override fun open() = Unit
    override fun close() = Unit
    override fun toggleOpen() = Unit
    override fun setInFlightInterceptor(interceptor: InFlightInterceptor?) = Unit
    override fun setMockMode(mode: MockMode) = Unit
    override fun addMockRule(rule: MockRule) = Unit
    override fun addMockRule(block: MockRuleDslBuilder.() -> Unit): MockRule = MockRule(
        id = "noop",
        name = "noop",
        enabled = false,
        sequence = listOf(MockResponseSpec()),
        matcher = MockMatcher()
    )
    override fun updateRuleEnabled(ruleId: String, enabled: Boolean) = Unit
    override fun removeMockRule(ruleId: String) = Unit
    override fun clearMockRules() = Unit
    override fun resetRuleHits() = Unit
    override fun ruleHitCount(ruleId: String): Int = 0
    override fun evaluate(request: HttpRequestSnapshot): RuleEvaluation = RuleEvaluation.NoMatch
    override fun allocateTransactionId(): Long = 0L
    override fun recordTransaction(transaction: HttpTransaction) = Unit
    override fun findTransaction(id: Long): HttpTransaction? = null
    override fun deleteTransaction(id: Long) = Unit
    override fun clearTransactions() = Unit
    override fun createRuleFromTransaction(
        transactionId: Long,
        name: String?,
        overrideStatusCode: Int?,
        overrideBody: String?,
        delayMs: Long,
        maxHits: Int?
    ): MockRule? = null
    override fun exportCassette(name: String): Cassette = Cassette(name, 0L, emptyList())
    override fun loadCassetteAsRules(cassette: Cassette, priority: Int) = Unit
    override fun buildCassette(name: String, transactions: List<HttpTransaction>): Cassette = Cassette(name, 0L, emptyList())
    override fun encodeCassette(cassette: Cassette): String = "{}"
    override fun decodeCassette(json: String): Cassette = Cassette("", 0L, emptyList())
    override fun encodeRules(rules: List<MockRule>): String = "[]"
    override fun decodeRules(json: String): List<MockRule> = emptyList()
    override fun toCurl(transaction: HttpTransaction): String = ""
    override fun toKotlinMockRuleSnippet(transaction: HttpTransaction): String = ""
}
