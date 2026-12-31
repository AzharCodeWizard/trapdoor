package io.github.azharcodewizard.trapdoor

data class TrapdoorConfig(
    val maxTransactions: Int = 200,
    val maxBodyBytes: Int = 256 * 1024,
    val defaultMockMode: MockMode = MockMode.MOCK_FIRST,
    val redactedHeaders: Set<String> = DEFAULT_REDACTED_HEADERS,
    val redactedJsonKeys: Set<String> = DEFAULT_REDACTED_JSON_KEYS,
    val captureBinaryBodies: Boolean = false
) {
    init {
        require(maxTransactions > 0) { "maxTransactions must be greater than zero" }
        require(maxBodyBytes > 0) { "maxBodyBytes must be greater than zero" }
    }

    companion object {
        val DEFAULT_REDACTED_HEADERS: Set<String> = setOf(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key",
            "api-key",
            "x-auth-token"
        )
        val DEFAULT_REDACTED_JSON_KEYS: Set<String> = setOf(
            "password",
            "passwd",
            "secret",
            "token",
            "accesstoken",
            "refreshtoken",
            "apikey",
            "sessionid",
            "pin",
            "cvv",
            "ssn"
        )
    }
}
