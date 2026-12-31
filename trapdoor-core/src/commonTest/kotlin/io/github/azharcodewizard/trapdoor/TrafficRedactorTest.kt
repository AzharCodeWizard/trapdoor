package io.github.azharcodewizard.trapdoor

import kotlin.test.Test
import kotlin.test.assertEquals

class TrafficRedactorTest {
    private val redactor = DefaultTrafficRedactor()

    @Test
    fun redactsSensitiveHeadersAndNestedJsonFields() {
        val headers = redactor.redactHeaders(
            mapOf(
                "Content-Type" to "application/json",
                "Authorization" to "Bearer secret",
                "X-Api-Key" to "key-123"
            )
        )
        assertEquals("application/json", headers["Content-Type"])
        assertEquals(DefaultTrafficRedactor.REDACTED_PLACEHOLDER, headers["Authorization"])
        assertEquals(DefaultTrafficRedactor.REDACTED_PLACEHOLDER, headers["X-Api-Key"])

        val body = redactor.redactBody(
            body = """{"user":"azhar","auth":{"access_token":"xyz","refreshToken":"r1"},"ok":true}""",
            contentType = "application/json"
        )
        assertEquals(
            """{"user":"azhar","auth":{"access_token":"[REDACTED]","refreshToken":"[REDACTED]"},"ok":true}""",
            body
        )
    }
}
