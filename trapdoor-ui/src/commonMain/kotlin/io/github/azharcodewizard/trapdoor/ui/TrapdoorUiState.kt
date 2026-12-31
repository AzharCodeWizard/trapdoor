package io.github.azharcodewizard.trapdoor.ui

import androidx.compose.runtime.Immutable
import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.HttpTransaction
import io.github.azharcodewizard.trapdoor.MockMode
import io.github.azharcodewizard.trapdoor.MockRule

enum class TrapdoorTab {
    TRAFFIC,
    RULES,
    CASSETTES
}

enum class TrafficFilter {
    ALL,
    LIVE,
    MOCKED,
    PATCHED,
    FAULT,
    ERRORS
}

enum class DetailTab {
    OVERVIEW,
    REQUEST,
    RESPONSE
}

enum class RuleKind {
    SYNTHETIC,
    PATCH,
    FAULT
}

enum class RuleEditorError {
    INVALID_STATUS,
    EMPTY_PATH
}

@Immutable
data class RuleDraft(
    val name: String = "",
    val method: String = "GET",
    val hostRegex: String = "",
    val pathRegex: String = "/",
    val kind: RuleKind = RuleKind.SYNTHETIC,
    val statusCode: String = "200",
    val body: String = "{}",
    val delayMs: String = "0",
    val priority: String = "0",
    val maxHits: String = "",
    val patchSetText: String = "",
    val patchRemoveText: String = "",
    val faultKind: FaultKind = FaultKind.IO_FAILURE,
    val faultMessage: String = "",
    val error: RuleEditorError? = null
)

@Immutable
data class TrapdoorUiState(
    val activeTab: TrapdoorTab = TrapdoorTab.TRAFFIC,
    val mockMode: MockMode = MockMode.MOCK_FIRST,
    val darkTheme: Boolean = false,
    val searchQuery: String = "",
    val trafficFilter: TrafficFilter = TrafficFilter.ALL,
    val allTransactions: List<HttpTransaction> = emptyList(),
    val filteredTransactions: List<HttpTransaction> = emptyList(),
    val selectedTransactionId: Long? = null,
    val detailTab: DetailTab = DetailTab.OVERVIEW,
    val rules: List<MockRule> = emptyList(),
    val ruleHits: Map<String, Int> = emptyMap(),
    val editorDraft: RuleDraft? = null,
    val cassetteName: String = "debug-flow",
    val exportedCassetteJson: String = "",
    val importCassetteJson: String = "",
    val cassetteImportError: Boolean = false,
    val cassetteLoadedCount: Int? = null,
    val activeRuleCount: Int = 0
) {
    val selectedTransaction: HttpTransaction?
        get() = selectedTransactionId?.let { id -> allTransactions.firstOrNull { it.id == id } }
}

sealed interface TrapdoorFeedback {
    data object RuleSaved : TrapdoorFeedback
    data class CassetteLoaded(val count: Int) : TrapdoorFeedback
}
