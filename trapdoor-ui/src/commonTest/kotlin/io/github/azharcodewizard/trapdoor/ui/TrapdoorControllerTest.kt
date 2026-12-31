package io.github.azharcodewizard.trapdoor.ui

import io.github.azharcodewizard.trapdoor.DefaultTrapdoorEngine
import io.github.azharcodewizard.trapdoor.HttpRequestSnapshot
import io.github.azharcodewizard.trapdoor.HttpResponseSnapshot
import io.github.azharcodewizard.trapdoor.HttpTransaction
import io.github.azharcodewizard.trapdoor.TrafficSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TrapdoorControllerTest {

    @Test
    fun filtersTrafficCreatesRuleFromTransactionAndImportsCassette() = runTest {
        val engine = DefaultTrapdoorEngine()
        val controller = TrapdoorController(engine = engine, scope = backgroundScope)

        val liveTx = HttpTransaction(
            id = 1L,
            startedAtMs = 100L,
            durationMs = 54L,
            request = HttpRequestSnapshot(
                method = "GET",
                url = "https://api.example.com/v1/profile",
                host = "api.example.com",
                path = "/v1/profile"
            ),
            response = HttpResponseSnapshot(
                statusCode = 200,
                statusMessage = "OK",
                body = """{"name":"Azhar","isPro":false}""",
                contentType = "application/json"
            ),
            source = TrafficSource.LIVE
        )
        val faultTx = HttpTransaction(
            id = 2L,
            startedAtMs = 200L,
            durationMs = 12L,
            request = HttpRequestSnapshot(
                method = "POST",
                url = "https://api.example.com/v1/pay",
                host = "api.example.com",
                path = "/v1/pay"
            ),
            errorMessage = "timeout",
            source = TrafficSource.FAULT
        )
        engine.recordTransaction(liveTx)
        engine.recordTransaction(faultTx)
        testScheduler.runCurrent()

        assertEquals(2, controller.uiState.value.filteredTransactions.size)

        controller.selectTrafficFilter(TrafficFilter.FAULT)
        assertEquals(1, controller.uiState.value.filteredTransactions.size)
        assertEquals(2L, controller.uiState.value.filteredTransactions.first().id)

        controller.selectTrafficFilter(TrafficFilter.ALL)
        controller.updateSearchQuery("profile")
        assertEquals(1, controller.uiState.value.filteredTransactions.size)

        controller.startRuleFromTransaction(liveTx)
        assertNotNull(controller.uiState.value.editorDraft)
        controller.updateDraft {
            it.copy(
                kind = RuleKind.PATCH,
                patchSetText = "isPro=true"
            )
        }
        controller.saveDraftRule()
        testScheduler.runCurrent()

        assertEquals(1, controller.uiState.value.rules.size)
        assertEquals(1, controller.uiState.value.activeRuleCount)

        controller.generateCassetteJson()
        val json = controller.uiState.value.exportedCassetteJson
        assertTrue(json.contains("/v1/profile"))

        engine.clearMockRules()
        testScheduler.runCurrent()
        controller.updateImportCassetteJson(json)
        controller.importCassette()
        testScheduler.runCurrent()

        assertEquals(1, controller.uiState.value.cassetteLoadedCount)
        assertEquals(1, controller.uiState.value.rules.size)
        controller.dispose()
    }
}
