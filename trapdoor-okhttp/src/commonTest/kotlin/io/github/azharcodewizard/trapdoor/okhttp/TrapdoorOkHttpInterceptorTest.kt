package io.github.azharcodewizard.trapdoor.okhttp

import io.github.azharcodewizard.trapdoor.DefaultTrapdoorEngine
import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.MockMode
import io.github.azharcodewizard.trapdoor.TrafficSource
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TrapdoorOkHttpInterceptorTest {

    @Test
    fun interceptsMocksPatchesAndInjectsFaults() {
        val server = MockWebServer()
        server.enqueue(
            MockResponse(
                code = 200,
                body = """{"user":"azhar","isPro":false}"""
            )
        )
        server.start()
        try {
            val engine = DefaultTrapdoorEngine()
            engine.addMockRule {
                id("mock-config")
                get(path = "/config")
                respond(statusCode = 200, body = """{"flag":true}""")
            }
            engine.addMockRule {
                id("patch-user")
                get(path = "/user")
                respondPatch(set = mapOf("isPro" to "true"))
            }
            engine.addMockRule {
                id("fault-pay")
                get(path = "/pay")
                respondFault(FaultKind.TIMEOUT, message = "slow network")
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(TrapdoorOkHttpInterceptor(engine))
                .build()

            val configRes = client.newCall(Request.Builder().url(server.url("/config")).build()).execute()
            assertEquals("""{"flag":true}""", configRes.body.string())
            assertEquals(0, server.requestCount)

            val userRes = client.newCall(Request.Builder().url(server.url("/user")).build()).execute()
            assertEquals("""{"user":"azhar","isPro":true}""", userRes.body.string())
            assertEquals(1, server.requestCount)

            assertFailsWith<SocketTimeoutException> {
                client.newCall(Request.Builder().url(server.url("/pay")).build()).execute()
            }

            val transactions = engine.transactions.value
            assertEquals(3, transactions.size)
            assertEquals(TrafficSource.FAULT, transactions[0].source)
            assertEquals(TrafficSource.PATCHED, transactions[1].source)
            assertEquals(TrafficSource.MOCKED, transactions[2].source)

            engine.setMockMode(MockMode.MOCK_ONLY)
            val unmatchedRes = client.newCall(Request.Builder().url(server.url("/other")).build()).execute()
            assertEquals(503, unmatchedRes.code)
            assertEquals(1, server.requestCount)
        } finally {
            server.close()
        }
    }
}
