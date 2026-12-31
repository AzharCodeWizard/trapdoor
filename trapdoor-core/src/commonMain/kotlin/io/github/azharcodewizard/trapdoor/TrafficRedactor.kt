package io.github.azharcodewizard.trapdoor

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

interface TrafficRedactor {
    fun isSensitiveHeader(name: String): Boolean
    fun isSensitiveJsonKey(key: String): Boolean
    fun redactHeaders(headers: Map<String, String>): Map<String, String>
    fun redactBody(body: String?, contentType: String?): String?
}

class DefaultTrafficRedactor(
    redactedHeaders: Set<String> = TrapdoorConfig.DEFAULT_REDACTED_HEADERS,
    redactedJsonKeys: Set<String> = TrapdoorConfig.DEFAULT_REDACTED_JSON_KEYS,
    private val jsonCodec: Json = DEFAULT_JSON
) : TrafficRedactor {
    private val normalizedHeaders: Set<String> = redactedHeaders
        .map { it.lowercase() }
        .filter { it.isNotEmpty() }
        .toSet()

    private val normalizedJsonKeys: Set<String> = redactedJsonKeys
        .map(::normalizeToken)
        .filter { it.isNotEmpty() }
        .toSet()

    override fun isSensitiveHeader(name: String): Boolean =
        name.lowercase() in normalizedHeaders

    override fun isSensitiveJsonKey(key: String): Boolean {
        val normalized = normalizeToken(key)
        return normalizedJsonKeys.any { token -> normalized.contains(token) }
    }

    override fun redactHeaders(headers: Map<String, String>): Map<String, String> =
        if (headers.isEmpty()) {
            headers
        } else {
            headers.mapValues { (key, value) ->
                if (isSensitiveHeader(key)) REDACTED_PLACEHOLDER else value
            }
        }

    override fun redactBody(body: String?, contentType: String?): String? {
        if (body.isNullOrBlank()) return body
        val looksLikeJson = contentType?.contains("json", ignoreCase = true) == true ||
            body.trimStart().let { it.startsWith("{") || it.startsWith("[") }
        if (!looksLikeJson) return body

        val parsed = runCatching { jsonCodec.parseToJsonElement(body) }.getOrNull() ?: return body
        val redacted = redactElement(parsed)
        return jsonCodec.encodeToString(JsonElement.serializer(), redacted)
    }

    private fun redactElement(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> JsonObject(
            element.mapValues { (key, value) ->
                if (isSensitiveJsonKey(key)) {
                    JsonPrimitive(REDACTED_PLACEHOLDER)
                } else {
                    redactElement(value)
                }
            }
        )
        is JsonArray -> JsonArray(element.map(::redactElement))
        is JsonPrimitive -> element
    }

    private fun normalizeToken(raw: String): String =
        raw.lowercase().filter { it.isLetterOrDigit() }

    companion object {
        const val REDACTED_PLACEHOLDER: String = "[REDACTED]"
        private val DEFAULT_JSON: Json = Json { ignoreUnknownKeys = true }
    }
}
