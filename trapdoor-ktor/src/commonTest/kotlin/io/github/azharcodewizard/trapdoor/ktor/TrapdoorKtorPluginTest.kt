package io.github.azharcodewizard.trapdoor.ktor

import io.github.azharcodewizard.trapdoor.Cassette
import io.github.azharcodewizard.trapdoor.CassettePlayer
import io.github.azharcodewizard.trapdoor.DefaultTrapdoorEngine
import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.HttpRequestSnapshot
import io.github.azharcodewizard.trapdoor.InFlightDecision
import io.github.azharcodewizard.trapdoor.InFlightInterceptor
import io.github.azharcodewizard.trapdoor.MockMode
import io.github.azharcodewizard.trapdoor.MockResponseSpec
import io.github.azharcodewizard.trapdoor.TrafficSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TrapdoorKtorPluginTest {

    @Test
    fun mocksPatchesInjectsFaultAndRecordsTransactions() = runTest {
        val trapdoorEngine = DefaultTrapdoorEngine()
        var liveCalls = 0

        val client = HttpClient(
            MockEngine { request ->
                liveCalls += 1
                respond(
                    content = """{"name":"Azhar","isPro":false}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
            }
        ) {
            install(TrapdoorKtorPlugin) {
                engine = trapdoorEngine
            }
        }

        trapdoorEngine.addMockRule {
            id("mock-items")
            get(path = "/items")
            respond(statusCode = 200, body = """[{"id":1}]""")
        }
        trapdoorEngine.addMockRule {
            id("patch-profile")
            get(path = "/profile")
            respondPatch(set = mapOf("isPro" to "true"))
        }
        trapdoorEngine.addMockRule {
            id("fault-submit")
            post(path = "/submit")
            respondFault(FaultKind.TIMEOUT, message = "simulated timeout")
        }

        val itemsResponse = client.get("https://api.example.com/items")
        assertEquals("""[{"id":1}]""", itemsResponse.bodyAsText())
        assertEquals(0, liveCalls)

        val profileResponse = client.get("https://api.example.com/profile")
        assertEquals("""{"name":"Azhar","isPro":true}""", profileResponse.bodyAsText())
        assertEquals(1, liveCalls)

        assertFailsWith<TrapdoorTimeoutException> {
            client.post("https://api.example.com/submit") {
                contentType(ContentType.Application.Json)
                setBody("""{"ok":true}""")
            }
        }

        val recorded = trapdoorEngine.transactions.value
        assertEquals(3, recorded.size)
        assertEquals(TrafficSource.FAULT, recorded[0].source)
        assertEquals(TrafficSource.PATCHED, recorded[1].source)
        assertEquals(TrafficSource.MOCKED, recorded[2].source)
        assertTrue(recorded[0].errorMessage?.contains("simulated timeout") == true)
    }

    @Test
    fun supportsInFlightOverrideAndCassetteReplay() = runTest {
        val trapdoorEngine = DefaultTrapdoorEngine()
        trapdoorEngine.setInFlightInterceptor(
            InFlightInterceptor { req: HttpRequestSnapshot, live ->
                if (live != null && req.path == "/balance") {
                    InFlightDecision.Override(
                        MockResponseSpec(statusCode = 200, body = """{"amount":999}""")
                    )
                } else {
                    InFlightDecision.Proceed
                }
            }
        )

        val client = HttpClient(
            MockEngine {
                respond(
                    content = """{"amount":5}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
            }
        ) {
            install(TrapdoorKtorPlugin) {
                engine = trapdoorEngine
            }
        }

        assertEquals("""{"amount":999}""", client.get("https://api.example.com/balance").bodyAsText())

        val cassette = trapdoorEngine.exportCassette("balance-flow")
        val player = CassettePlayer(cassette)
        val replayEngine = DefaultTrapdoorEngine()
        replayEngine.setMockMode(MockMode.MOCK_ONLY)
        val replayClient = HttpClient(
            MockEngine { request ->
                val hit = player.nextMatch(request.method.value, request.url.encodedPath, request.url.host)
                respond(
                    content = hit?.responseBody.orEmpty(),
                    status = HttpStatusCode.fromValue(hit?.statusCode ?: 404),
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
            }
        )
        assertEquals("""{"amount":999}""", replayClient.get("https://api.example.com/balance").bodyAsText())
    }

    @Test
    fun mockOnlyBlocksUnmatchedCalls() = runTest {
        val trapdoorEngine = DefaultTrapdoorEngine()
        trapdoorEngine.setMockMode(MockMode.MOCK_ONLY)
        var networkCalled = false
        val client = HttpClient(
            MockEngine {
                networkCalled = true
                respond(content = "should-not-happen", status = HttpStatusCode.OK)
            }
        ) {
            install(TrapdoorKtorPlugin) {
                engine = trapdoorEngine
            }
        }

        val res = client.get("https://api.example.com/unknown")
        assertEquals(503, res.status.value)
        assertEquals(false, networkCalled)
        assertEquals(1, trapdoorEngine.transactions.value.size)
    }

    @Test
    fun offModeBypassesCompletely() = runTest {
        val trapdoorEngine = DefaultTrapdoorEngine()
        trapdoorEngine.setMockMode(MockMode.OFF)
        trapdoorEngine.addMockRule {
            get(path = "/ping")
            respond(statusCode = 418, body = "teapot")
        }
        val client = HttpClient(
            MockEngine {
                respond(content = "live", status = HttpStatusCode.OK)
            }
        ) {
            install(TrapdoorKtorPlugin) {
                engine = trapdoorEngine
            }
        }

        assertEquals("live", client.get("https://api.example.com/ping").bodyAsText())
        assertTrue(trapdoorEngine.transactions.value.isEmpty())
    }
}
