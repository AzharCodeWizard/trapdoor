package io.github.azharcodewizard.trapdoor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

class MockRuleDslBuilder internal constructor() {
    private var id: String? = null
    private var name: String = ""
    private var enabled: Boolean = true
    private var priority: Int = 0
    private var maxHits: Int? = null
    private val methods = linkedSetOf<String>()
    private var hostRegex: String? = null
    private var pathRegex: String? = null
    private val queryEquals = linkedMapOf<String, String>()
    private val headerEquals = linkedMapOf<String, String>()
    private var bodyContains: String? = null
    private val responses = mutableListOf<MockResponseSpec>()

    fun id(value: String) {
        id = value
    }

    fun name(value: String) {
        name = value
    }

    fun enabled(value: Boolean) {
        enabled = value
    }

    fun priority(value: Int) {
        priority = value
    }

    fun once() {
        maxHits = 1
    }

    fun maxHits(count: Int) {
        maxHits = count
    }

    fun get(path: String, host: String? = null) = match("GET", path, host)
    fun post(path: String, host: String? = null) = match("POST", path, host)
    fun put(path: String, host: String? = null) = match("PUT", path, host)
    fun patch(path: String, host: String? = null) = match("PATCH", path, host)
    fun delete(path: String, host: String? = null) = match("DELETE", path, host)

    fun match(method: String? = null, path: String? = null, host: String? = null) {
        if (method != null) methods += method.uppercase()
        if (path != null) pathRegex = path
        if (host != null) hostRegex = host
    }

    fun query(key: String, value: String) {
        queryEquals[key] = value
    }

    fun header(key: String, value: String) {
        headerEquals[key] = value
    }

    fun bodyContains(substring: String) {
        bodyContains = substring
    }

    fun respond(
        statusCode: Int = 200,
        body: String = "",
        headers: Map<String, String> = mapOf("Content-Type" to "application/json"),
        contentType: String? = "application/json",
        delayMs: Long = 0L
    ) {
        responses += MockResponseSpec(
            statusCode = statusCode,
            body = body,
            headers = headers,
            contentType = contentType,
            delayMs = delayMs
        )
    }

    fun respondFault(
        fault: FaultKind = FaultKind.IO_FAILURE,
        message: String? = null,
        delayMs: Long = 0L
    ) {
        responses += MockResponseSpec(
            statusCode = 503,
            body = "",
            headers = emptyMap(),
            contentType = null,
            delayMs = delayMs,
            fault = fault,
            faultMessage = message
        )
    }

    fun respondPatch(
        set: Map<String, String> = emptyMap(),
        remove: Set<String> = emptySet(),
        statusCodeOverride: Int? = null,
        delayMs: Long = 0L
    ) {
        responses += MockResponseSpec(
            statusCode = statusCodeOverride ?: 200,
            headers = emptyMap(),
            body = "",
            contentType = "application/json",
            delayMs = delayMs,
            patch = MockPatch(set = set, remove = remove),
            passthrough = true
        )
    }

    fun respondSequence(vararg specs: MockResponseSpec) {
        responses += specs.toList()
    }

    internal fun build(generatedId: String): MockRule {
        val resolvedId = id?.takeIf { it.isNotBlank() } ?: generatedId
        val resolvedName = name.ifBlank {
            val methodPrefix = if (methods.isEmpty()) "ANY" else methods.joinToString("/")
            "$methodPrefix ${pathRegex ?: "*"}"
        }
        return MockRule(
            id = resolvedId,
            name = resolvedName,
            enabled = enabled,
            priority = priority,
            maxHits = maxHits,
            sequence = responses.toList(),
            matcher = MockMatcher(
                methods = methods.toSet(),
                hostRegex = hostRegex,
                pathRegex = pathRegex,
                queryEquals = queryEquals.toMap(),
                headerEquals = headerEquals.toMap(),
                bodyContains = bodyContains
            )
        )
    }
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

class DefaultMockRuleEngine(
    initialMode: MockMode = MockMode.MOCK_FIRST
) : MockRuleEngine {
    private val nextRuleSeq = MutableStateFlow(1L)
    private val hitCounts = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val _mockMode = MutableStateFlow(initialMode)
    override val mockMode: StateFlow<MockMode> = _mockMode.asStateFlow()

    private val _mockRules = MutableStateFlow<List<MockRule>>(emptyList())
    override val mockRules: StateFlow<List<MockRule>> = _mockRules.asStateFlow()

    override fun setMockMode(mode: MockMode) {
        _mockMode.value = mode
    }

    override fun addMockRule(rule: MockRule) {
        _mockRules.update { current ->
            val withoutSameId = current.filterNot { it.id == rule.id }
            (withoutSameId + rule).sortedByDescending { it.priority }
        }
        hitCounts.update { it - rule.id }
    }

    override fun addMockRule(block: MockRuleDslBuilder.() -> Unit): MockRule {
        val sequenceId = nextRuleSeq.getAndUpdate { it + 1L }
        val rule = MockRuleDslBuilder().apply(block).build(generatedId = "rule-$sequenceId")
        addMockRule(rule)
        return rule
    }

    override fun updateRuleEnabled(ruleId: String, enabled: Boolean) {
        _mockRules.update { current ->
            current.map { rule ->
                if (rule.id == ruleId) rule.copy(enabled = enabled) else rule
            }
        }
    }

    override fun removeMockRule(ruleId: String) {
        _mockRules.update { current -> current.filterNot { it.id == ruleId } }
        hitCounts.update { it - ruleId }
    }

    override fun clearMockRules() {
        _mockRules.value = emptyList()
        hitCounts.value = emptyMap()
    }

    override fun resetRuleHits() {
        hitCounts.value = emptyMap()
    }

    override fun ruleHitCount(ruleId: String): Int = hitCounts.value[ruleId] ?: 0

    override fun evaluate(request: HttpRequestSnapshot): RuleEvaluation {
        val mode = _mockMode.value
        if (mode == MockMode.OFF || mode == MockMode.PASSTHROUGH_RECORD) {
            return RuleEvaluation.NoMatch
        }

        val candidates = _mockRules.value
        for (rule in candidates) {
            if (!rule.enabled) continue
            if (!matches(rule.matcher, request)) continue

            val previousHits = reserveHit(rule) ?: continue
            val specIndex = previousHits.coerceAtMost(rule.sequence.lastIndex)
            val spec = rule.sequence[specIndex]
            return if (spec.passthrough || spec.patch != null) {
                RuleEvaluation.PatchLive(rule.id, rule.name, spec)
            } else {
                RuleEvaluation.Synthetic(rule.id, rule.name, spec)
            }
        }

        return if (mode == MockMode.MOCK_ONLY) {
            RuleEvaluation.Synthetic(
                ruleId = MOCK_ONLY_RULE_ID,
                ruleName = "Mock-Only Unmatched",
                response = MockResponseSpec(
                    statusCode = 503,
                    statusMessage = "Service Unavailable",
                    body = """{"error":"trapdoor_mock_only_unmatched","path":"${escapeJson(request.path)}"}""",
                    contentType = "application/json"
                )
            )
        } else {
            RuleEvaluation.NoMatch
        }
    }

    private fun reserveHit(rule: MockRule): Int? {
        while (true) {
            val currentMap = hitCounts.value
            val currentCount = currentMap[rule.id] ?: 0
            val limit = rule.maxHits
            if (limit != null && currentCount >= limit) return null
            val nextMap = currentMap + (rule.id to currentCount + 1)
            if (hitCounts.compareAndSet(currentMap, nextMap)) {
                return currentCount
            }
        }
    }

    private fun matches(matcher: MockMatcher, request: HttpRequestSnapshot): Boolean {
        if (matcher.methods.isNotEmpty() && request.method.uppercase() !in matcher.methods) {
            return false
        }
        if (matcher.hostRegex != null && !matchesRegex(matcher.hostRegex, request.host)) {
            return false
        }
        if (matcher.pathRegex != null && !matchesRegex(matcher.pathRegex, request.path)) {
            return false
        }
        if (matcher.queryEquals.any { (key, value) -> request.queryParams[key] != value }) {
            return false
        }
        if (matcher.headerEquals.any { (key, value) ->
                val actual = request.headers.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
                actual != value
            }
        ) {
            return false
        }
        if (matcher.bodyContains != null) {
            val body = request.body ?: return false
            if (!body.contains(matcher.bodyContains)) return false
        }
        return true
    }

    private fun matchesRegex(pattern: String, target: String): Boolean =
        runCatching { Regex(pattern).matches(target) }.getOrDefault(false)

    private fun escapeJson(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"")

    companion object {
        const val MOCK_ONLY_RULE_ID: String = "__trapdoor_mock_only__"
    }
}
