package io.github.azharcodewizard.trapdoor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

class DefaultTrapdoorEngine(
    override val config: TrapdoorConfig = TrapdoorConfig(),
    override val clock: TrapdoorClock = SystemTrapdoorClock,
    override val redactor: TrafficRedactor = DefaultTrafficRedactor(
        redactedHeaders = config.redactedHeaders,
        redactedJsonKeys = config.redactedJsonKeys
    ),
    override val patcher: JsonPatcher = JsonPatcher(),
    private val ruleEngine: MockRuleEngine = DefaultMockRuleEngine(config.defaultMockMode),
    private val transactionStore: TransactionStore = DefaultTransactionStore(config.maxTransactions),
    private val cassetteCodec: CassetteCodec = DefaultCassetteCodec(clock, redactor)
) : TrapdoorEngine,
    MockRuleEngine by ruleEngine,
    TransactionStore by transactionStore,
    CassetteCodec by cassetteCodec {

    private val _isOpen = MutableStateFlow(false)
    override val isOpen: StateFlow<Boolean> = _isOpen.asStateFlow()

    private val _inFlightInterceptor = MutableStateFlow<InFlightInterceptor?>(null)
    override val inFlightInterceptor: InFlightInterceptor?
        get() = _inFlightInterceptor.value

    override fun open() {
        _isOpen.value = true
    }

    override fun close() {
        _isOpen.value = false
    }

    override fun toggleOpen() {
        _isOpen.value = !_isOpen.value
    }

    override fun setInFlightInterceptor(interceptor: InFlightInterceptor?) {
        _inFlightInterceptor.value = interceptor
    }

    override fun createRuleFromTransaction(
        transactionId: Long,
        name: String?,
        overrideStatusCode: Int?,
        overrideBody: String?,
        delayMs: Long,
        maxHits: Int?
    ): MockRule? {
        val tx = findTransaction(transactionId) ?: return null
        val res = tx.response
        val ruleName = name?.takeIf { it.isNotBlank() } ?: "Mock ${tx.request.method} ${tx.request.path}"
        val statusCode = overrideStatusCode ?: res?.statusCode ?: 200
        val contentType = res?.contentType ?: "application/json"
        val headers = res?.headers ?: mapOf("Content-Type" to contentType)
        val body = overrideBody ?: res?.body.orEmpty()

        val rule = MockRule(
            id = "tx-${tx.id}-${clock.nowEpochMs()}",
            name = ruleName,
            enabled = true,
            priority = 0,
            maxHits = maxHits,
            sequence = listOf(
                MockResponseSpec(
                    statusCode = statusCode,
                    headers = headers,
                    body = body,
                    contentType = contentType,
                    delayMs = delayMs
                )
            ),
            matcher = MockMatcher(
                methods = setOf(tx.request.method.uppercase()),
                hostRegex = Regex.escape(tx.request.host),
                pathRegex = Regex.escape(tx.request.path)
            )
        )
        addMockRule(rule)
        return rule
    }

    override fun exportCassette(name: String): Cassette =
        buildCassette(name = name, transactions = transactions.value)

    override fun loadCassetteAsRules(cassette: Cassette, priority: Int) {
        cassette.entries.forEachIndexed { index, entry ->
            addMockRule(
                MockRule(
                    id = "cassette-${cassette.name}-$index",
                    name = "${cassette.name}: ${entry.method} ${entry.path}",
                    enabled = true,
                    priority = priority,
                    maxHits = null,
                    sequence = listOf(
                        MockResponseSpec(
                            statusCode = entry.statusCode,
                            statusMessage = entry.statusMessage.ifEmpty {
                                MockResponseSpec.defaultReasonPhrase(entry.statusCode)
                            },
                            headers = entry.responseHeaders.ifEmpty {
                                entry.responseContentType?.let { mapOf("Content-Type" to it) } ?: emptyMap()
                            },
                            body = entry.responseBody.orEmpty(),
                            contentType = entry.responseContentType
                        )
                    ),
                    matcher = MockMatcher(
                        methods = setOf(entry.method.uppercase()),
                        hostRegex = Regex.escape(entry.host),
                        pathRegex = Regex.escape(entry.path)
                    )
                )
            )
        }
    }
}
