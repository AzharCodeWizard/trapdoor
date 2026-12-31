package io.github.azharcodewizard.trapdoor

import kotlinx.coroutines.flow.StateFlow
import kotlin.concurrent.Volatile

object Trapdoor : TrapdoorEngine {
    @Volatile
    private var delegate: TrapdoorEngine = DefaultTrapdoorEngine()

    fun configure(
        config: TrapdoorConfig = TrapdoorConfig(),
        engine: TrapdoorEngine = DefaultTrapdoorEngine(config = config)
    ) {
        delegate = engine
    }

    override val config: TrapdoorConfig
        get() = delegate.config

    override val isOpen: StateFlow<Boolean>
        get() = delegate.isOpen

    override val inFlightInterceptor: InFlightInterceptor?
        get() = delegate.inFlightInterceptor

    override val redactor: TrafficRedactor
        get() = delegate.redactor

    override val patcher: JsonPatcher
        get() = delegate.patcher

    override val clock: TrapdoorClock
        get() = delegate.clock

    override val mockMode: StateFlow<MockMode>
        get() = delegate.mockMode

    override val mockRules: StateFlow<List<MockRule>>
        get() = delegate.mockRules

    override val transactions: StateFlow<List<HttpTransaction>>
        get() = delegate.transactions

    override fun open() = delegate.open()
    override fun close() = delegate.close()
    override fun toggleOpen() = delegate.toggleOpen()

    override fun setInFlightInterceptor(interceptor: InFlightInterceptor?) =
        delegate.setInFlightInterceptor(interceptor)

    override fun setMockMode(mode: MockMode) = delegate.setMockMode(mode)

    override fun addMockRule(rule: MockRule) = delegate.addMockRule(rule)

    override fun addMockRule(block: MockRuleDslBuilder.() -> Unit): MockRule =
        delegate.addMockRule(block)

    override fun updateRuleEnabled(ruleId: String, enabled: Boolean) =
        delegate.updateRuleEnabled(ruleId, enabled)

    override fun removeMockRule(ruleId: String) = delegate.removeMockRule(ruleId)
    override fun clearMockRules() = delegate.clearMockRules()
    override fun resetRuleHits() = delegate.resetRuleHits()
    override fun ruleHitCount(ruleId: String): Int = delegate.ruleHitCount(ruleId)

    override fun evaluate(request: HttpRequestSnapshot): RuleEvaluation =
        delegate.evaluate(request)

    override fun allocateTransactionId(): Long = delegate.allocateTransactionId()

    override fun recordTransaction(transaction: HttpTransaction) =
        delegate.recordTransaction(transaction)

    override fun findTransaction(id: Long): HttpTransaction? =
        delegate.findTransaction(id)

    override fun deleteTransaction(id: Long) = delegate.deleteTransaction(id)
    override fun clearTransactions() = delegate.clearTransactions()

    override fun createRuleFromTransaction(
        transactionId: Long,
        name: String?,
        overrideStatusCode: Int?,
        overrideBody: String?,
        delayMs: Long,
        maxHits: Int?
    ): MockRule? = delegate.createRuleFromTransaction(
        transactionId = transactionId,
        name = name,
        overrideStatusCode = overrideStatusCode,
        overrideBody = overrideBody,
        delayMs = delayMs,
        maxHits = maxHits
    )

    override fun exportCassette(name: String): Cassette = delegate.exportCassette(name)

    override fun loadCassetteAsRules(cassette: Cassette, priority: Int) =
        delegate.loadCassetteAsRules(cassette, priority)

    override fun buildCassette(name: String, transactions: List<HttpTransaction>): Cassette =
        delegate.buildCassette(name, transactions)

    override fun encodeCassette(cassette: Cassette): String = delegate.encodeCassette(cassette)
    override fun decodeCassette(json: String): Cassette = delegate.decodeCassette(json)
    override fun encodeRules(rules: List<MockRule>): String = delegate.encodeRules(rules)
    override fun decodeRules(json: String): List<MockRule> = delegate.decodeRules(json)
    override fun toCurl(transaction: HttpTransaction): String = delegate.toCurl(transaction)
    override fun toKotlinMockRuleSnippet(transaction: HttpTransaction): String =
        delegate.toKotlinMockRuleSnippet(transaction)
}
