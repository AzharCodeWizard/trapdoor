package io.github.azharcodewizard.trapdoor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CassetteCodecTest {
    private class FixedClock(private val ms: Long) : TrapdoorClock {
        override fun nowEpochMs(): Long = ms
    }

    @Test
    fun exportsRedactedCassetteRulesCurlAndUnitTestSnippet() {
        val engine = DefaultTrapdoorEngine(
            config = TrapdoorConfig(maxTransactions = 10),
            clock = FixedClock(123456L)
        )
        val tx = HttpTransaction(
            id = 1L,
            startedAtMs = 1000L,
            durationMs = 42L,
            request = HttpRequestSnapshot(
                method = "POST",
                url = "https://api.example.com/v1/login",
                host = "api.example.com",
                path = "/v1/login",
                headers = mapOf("Authorization" to "Bearer top-secret", "Content-Type" to "application/json"),
                body = """{"email":"a@b.com","password":"pw"}""",
                contentType = "application/json"
            ),
            response = HttpResponseSnapshot(
                statusCode = 200,
                statusMessage = "OK",
                headers = mapOf("Content-Type" to "application/json"),
                body = """{"accessToken":"tok-999","user":"sam"}""",
                contentType = "application/json"
            ),
            source = TrafficSource.LIVE
        )
        engine.recordTransaction(tx)

        val cassette = engine.exportCassette("login-flow")
        val encoded = engine.encodeCassette(cassette)
        val decoded = engine.decodeCassette(encoded)
        assertEquals(1, decoded.entries.size)
        assertEquals("[REDACTED]", decoded.entries[0].requestHeaders["Authorization"])
        assertFalse(encoded.contains("top-secret"))
        assertFalse(encoded.contains("tok-999"))
        assertFalse(encoded.contains("\"pw\""))

        val createdRule = engine.createRuleFromTransaction(tx.id, overrideStatusCode = 401, overrideBody = """{"err":"denied"}""")
        assertNotNull(createdRule)
        val encodedRules = engine.encodeRules(engine.mockRules.value)
        assertEquals(1, engine.decodeRules(encodedRules).size)

        val curl = engine.toCurl(tx)
        assertTrue(curl.contains("curl -X POST"))
        assertTrue(curl.contains("[REDACTED]"))

        val snippet = engine.toKotlinMockRuleSnippet(tx)
        assertTrue(snippet.contains("Trapdoor.addMockRule"))
        assertTrue(snippet.contains("[REDACTED]"))

        val player = CassettePlayer(decoded)
        val match = player.nextMatch("POST", "/v1/login", "api.example.com")
        assertNotNull(match)
        assertEquals(200, match.statusCode)
    }
}
