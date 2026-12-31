package io.github.azharcodewizard.trapdoor.ui

import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.HttpTransaction
import io.github.azharcodewizard.trapdoor.MockMatcher
import io.github.azharcodewizard.trapdoor.MockMode
import io.github.azharcodewizard.trapdoor.MockPatch
import io.github.azharcodewizard.trapdoor.MockResponseSpec
import io.github.azharcodewizard.trapdoor.MockRule
import io.github.azharcodewizard.trapdoor.TrafficSource
import io.github.azharcodewizard.trapdoor.TrapdoorEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TrapdoorController(
    private val engine: TrapdoorEngine,
    private val scope: CoroutineScope,
    initialDarkTheme: Boolean = false
) {
    private val _uiState = MutableStateFlow(
        TrapdoorUiState(
            mockMode = engine.mockMode.value,
            darkTheme = initialDarkTheme
        )
    )
    val uiState: StateFlow<TrapdoorUiState> = _uiState.asStateFlow()

    private val _feedback = Channel<TrapdoorFeedback>(Channel.BUFFERED)
    val feedback: Flow<TrapdoorFeedback> = _feedback.receiveAsFlow()

    private val jobs = mutableListOf<Job>()

    init {
        jobs += scope.launch {
            engine.mockMode.collect { mode ->
                _uiState.update { it.copy(mockMode = mode) }
            }
        }
        jobs += scope.launch {
            engine.transactions.collect { transactions ->
                _uiState.update { state ->
                    state.copy(
                        allTransactions = transactions,
                        filteredTransactions = filterTransactions(transactions, state.searchQuery, state.trafficFilter)
                    )
                }
            }
        }
        jobs += scope.launch {
            engine.mockRules.collect { rules ->
                _uiState.update { state ->
                    state.copy(
                        rules = rules,
                        activeRuleCount = rules.count { it.enabled },
                        ruleHits = rules.associate { it.id to engine.ruleHitCount(it.id) }
                    )
                }
            }
        }
    }

    fun selectTab(tab: TrapdoorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setMockMode(mode: MockMode) {
        engine.setMockMode(mode)
    }

    fun toggleDarkTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredTransactions = filterTransactions(state.allTransactions, query, state.trafficFilter)
            )
        }
    }

    fun selectTrafficFilter(filter: TrafficFilter) {
        _uiState.update { state ->
            state.copy(
                trafficFilter = filter,
                filteredTransactions = filterTransactions(state.allTransactions, state.searchQuery, filter)
            )
        }
    }

    fun openTransaction(id: Long) {
        _uiState.update { it.copy(selectedTransactionId = id, detailTab = DetailTab.OVERVIEW) }
    }

    fun closeTransaction() {
        _uiState.update { it.copy(selectedTransactionId = null) }
    }

    fun selectDetailTab(tab: DetailTab) {
        _uiState.update { it.copy(detailTab = tab) }
    }

    fun clearTransactions() {
        engine.clearTransactions()
        _uiState.update { it.copy(selectedTransactionId = null) }
    }

    fun startNewRule() {
        _uiState.update { it.copy(editorDraft = RuleDraft()) }
    }

    fun startRuleFromTransaction(transaction: HttpTransaction) {
        val draft = RuleDraft(
            name = "Mock ${transaction.request.method} ${transaction.request.path}",
            method = transaction.request.method.uppercase(),
            hostRegex = Regex.escape(transaction.request.host),
            pathRegex = Regex.escape(transaction.request.path),
            kind = RuleKind.SYNTHETIC,
            statusCode = (transaction.response?.statusCode ?: 200).toString(),
            body = transaction.response?.body.orEmpty().ifEmpty { "{}" }
        )
        _uiState.update { it.copy(editorDraft = draft) }
    }

    fun updateDraft(transform: (RuleDraft) -> RuleDraft) {
        _uiState.update { state ->
            state.editorDraft?.let { current ->
                state.copy(editorDraft = transform(current).copy(error = null))
            } ?: state
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(editorDraft = null) }
    }

    fun saveDraftRule() {
        val draft = _uiState.value.editorDraft ?: return
        val trimmedPath = draft.pathRegex.trim()
        if (trimmedPath.isEmpty()) {
            _uiState.update { it.copy(editorDraft = draft.copy(error = RuleEditorError.EMPTY_PATH)) }
            return
        }

        val parsedStatus = draft.statusCode.trim().toIntOrNull()
        if (draft.kind != RuleKind.FAULT && (parsedStatus == null || parsedStatus !in 100..599)) {
            _uiState.update { it.copy(editorDraft = draft.copy(error = RuleEditorError.INVALID_STATUS)) }
            return
        }

        val delayMs = draft.delayMs.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val priority = draft.priority.trim().toIntOrNull() ?: 0
        val maxHits = draft.maxHits.trim().toIntOrNull()?.takeIf { it > 0 }
        val resolvedName = draft.name.trim().ifEmpty { "${draft.method} $trimmedPath" }
        val hostRegex = draft.hostRegex.trim().takeIf { it.isNotEmpty() }

        val responseSpec = when (draft.kind) {
            RuleKind.SYNTHETIC -> MockResponseSpec(
                statusCode = parsedStatus ?: 200,
                body = draft.body,
                headers = mapOf("Content-Type" to "application/json"),
                contentType = "application/json",
                delayMs = delayMs
            )
            RuleKind.PATCH -> MockResponseSpec(
                statusCode = parsedStatus ?: 200,
                headers = emptyMap(),
                body = "",
                contentType = "application/json",
                delayMs = delayMs,
                patch = parsePatch(draft.patchSetText, draft.patchRemoveText),
                passthrough = true
            )
            RuleKind.FAULT -> MockResponseSpec(
                statusCode = 503,
                headers = emptyMap(),
                body = "",
                contentType = null,
                delayMs = delayMs,
                fault = draft.faultKind,
                faultMessage = draft.faultMessage.trim().takeIf { it.isNotEmpty() }
            )
        }

        val rule = MockRule(
            id = "ui-${engine.clock.nowEpochMs()}-${draft.hashCode().toUInt()}",
            name = resolvedName,
            enabled = true,
            priority = priority,
            maxHits = maxHits,
            sequence = listOf(responseSpec),
            matcher = MockMatcher(
                methods = if (draft.method == ANY_METHOD) emptySet() else setOf(draft.method.uppercase()),
                hostRegex = hostRegex,
                pathRegex = trimmedPath
            )
        )
        engine.addMockRule(rule)
        _uiState.update { it.copy(editorDraft = null) }
        _feedback.trySend(TrapdoorFeedback.RuleSaved)
    }

    fun toggleRuleEnabled(ruleId: String, enabled: Boolean) {
        engine.updateRuleEnabled(ruleId, enabled)
    }

    fun deleteRule(ruleId: String) {
        engine.removeMockRule(ruleId)
    }

    fun clearRules() {
        engine.clearMockRules()
    }

    fun resetRuleHits() {
        engine.resetRuleHits()
        refreshHits()
    }

    fun refreshHits() {
        _uiState.update { state ->
            state.copy(ruleHits = state.rules.associate { it.id to engine.ruleHitCount(it.id) })
        }
    }

    fun updateCassetteName(name: String) {
        _uiState.update { it.copy(cassetteName = name) }
    }

    fun generateCassetteJson() {
        val name = _uiState.value.cassetteName.trim().ifEmpty { "debug-flow" }
        val json = engine.encodeCassette(engine.exportCassette(name))
        _uiState.update { it.copy(exportedCassetteJson = json) }
    }

    fun updateImportCassetteJson(json: String) {
        _uiState.update { it.copy(importCassetteJson = json, cassetteImportError = false, cassetteLoadedCount = null) }
    }

    fun importCassette() {
        val raw = _uiState.value.importCassetteJson.trim()
        if (raw.isEmpty()) {
            _uiState.update { it.copy(cassetteImportError = true) }
            return
        }
        val decoded = runCatching { engine.decodeCassette(raw) }.getOrNull()
        if (decoded == null) {
            _uiState.update { it.copy(cassetteImportError = true, cassetteLoadedCount = null) }
            return
        }
        engine.loadCassetteAsRules(decoded)
        _uiState.update { it.copy(cassetteImportError = false, cassetteLoadedCount = decoded.entries.size) }
        _feedback.trySend(TrapdoorFeedback.CassetteLoaded(decoded.entries.size))
    }

    fun toCurl(transaction: HttpTransaction): String = engine.toCurl(transaction)

    fun toKotlinSnippet(transaction: HttpTransaction): String = engine.toKotlinMockRuleSnippet(transaction)

    fun close() {
        engine.close()
    }

    fun dispose() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        _feedback.close()
    }

    private fun filterTransactions(
        items: List<HttpTransaction>,
        query: String,
        filter: TrafficFilter
    ): List<HttpTransaction> {
        val trimmed = query.trim().lowercase()
        return items.filter { tx ->
            val matchesFilter = when (filter) {
                TrafficFilter.ALL -> true
                TrafficFilter.LIVE -> tx.source == TrafficSource.LIVE
                TrafficFilter.MOCKED -> tx.source == TrafficSource.MOCKED
                TrafficFilter.PATCHED -> tx.source == TrafficSource.PATCHED
                TrafficFilter.FAULT -> tx.source == TrafficSource.FAULT
                TrafficFilter.ERRORS -> (tx.response?.statusCode ?: 0) >= 400 || tx.errorMessage != null
            }
            val matchesQuery = trimmed.isEmpty() ||
                tx.request.path.lowercase().contains(trimmed) ||
                tx.request.host.lowercase().contains(trimmed) ||
                tx.request.method.lowercase().contains(trimmed) ||
                (tx.response?.statusCode?.toString()?.contains(trimmed) == true)
            matchesFilter && matchesQuery
        }
    }

    private fun parsePatch(setText: String, removeText: String): MockPatch {
        val setMap = linkedMapOf<String, String>()
        setText.lineSequence()
            .map { it.trim() }
            .filter { it.contains("=") }
            .forEach { line ->
                val separator = line.indexOf('=')
                val key = line.substring(0, separator).trim()
                val value = line.substring(separator + 1).trim()
                if (key.isNotEmpty()) {
                    setMap[key] = value
                }
            }
        val removeSet = removeText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        return MockPatch(set = setMap, remove = removeSet)
    }

    companion object {
        const val ANY_METHOD: String = "ANY"
        val SUPPORTED_METHODS: List<String> = listOf("ANY", "GET", "POST", "PUT", "PATCH", "DELETE")
    }
}
