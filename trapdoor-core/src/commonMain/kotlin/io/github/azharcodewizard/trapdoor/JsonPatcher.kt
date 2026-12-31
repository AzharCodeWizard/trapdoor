package io.github.azharcodewizard.trapdoor

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class JsonPatcher(
    private val jsonCodec: Json = DEFAULT_JSON
) {
    fun apply(body: String, patch: MockPatch): String {
        if (patch.set.isEmpty() && patch.remove.isEmpty()) return body
        val trimmed = body.trimStart()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return body
        val root = runCatching { jsonCodec.parseToJsonElement(body) }.getOrNull() ?: return body
        if (root !is JsonObject && root !is JsonArray) return body
        var current = root
        patch.remove.forEach { rawPath ->
            val segments = parsePath(rawPath)
            if (segments.isNotEmpty()) {
                current = removeAt(current, segments, 0)
            }
        }
        patch.set.forEach { (rawPath, rawValue) ->
            val segments = parsePath(rawPath)
            if (segments.isNotEmpty()) {
                current = setAt(current, segments, 0, parseValue(rawValue))
            }
        }
        return jsonCodec.encodeToString(JsonElement.serializer(), current)
    }

    private fun parseValue(raw: String): JsonElement {
        val trimmed = raw.trim()
        return when {
            trimmed == "null" -> JsonNull
            trimmed == "true" -> JsonPrimitive(true)
            trimmed == "false" -> JsonPrimitive(false)
            trimmed.startsWith("{") || trimmed.startsWith("[") || (trimmed.startsWith("\"") && trimmed.endsWith("\"")) ->
                runCatching { jsonCodec.parseToJsonElement(trimmed) }.getOrElse { JsonPrimitive(raw) }
            trimmed.toLongOrNull() != null -> JsonPrimitive(trimmed.toLong())
            trimmed.toDoubleOrNull() != null -> JsonPrimitive(trimmed.toDouble())
            else -> JsonPrimitive(raw)
        }
    }

    private fun setAt(
        element: JsonElement,
        segments: List<PathSegment>,
        depth: Int,
        value: JsonElement
    ): JsonElement {
        val segment = segments[depth]
        val isLeaf = depth == segments.lastIndex
        return when (segment) {
            is PathSegment.Key -> {
                if (element !is JsonObject) return element
                val nextChild = if (isLeaf) {
                    value
                } else {
                    val existing = element[segment.name] ?: emptyContainerFor(segments[depth + 1])
                    setAt(existing, segments, depth + 1, value)
                }
                JsonObject(element + (segment.name to nextChild))
            }
            is PathSegment.Index -> {
                if (element !is JsonArray || segment.index !in element.indices) return element
                val nextChild = if (isLeaf) {
                    value
                } else {
                    setAt(element[segment.index], segments, depth + 1, value)
                }
                val mutable = element.toMutableList()
                mutable[segment.index] = nextChild
                JsonArray(mutable)
            }
        }
    }

    private fun removeAt(
        element: JsonElement,
        segments: List<PathSegment>,
        depth: Int
    ): JsonElement {
        val segment = segments[depth]
        val isLeaf = depth == segments.lastIndex
        return when (segment) {
            is PathSegment.Key -> {
                if (element !is JsonObject) return element
                if (isLeaf) {
                    JsonObject(element - segment.name)
                } else {
                    val child = element[segment.name] ?: return element
                    JsonObject(element + (segment.name to removeAt(child, segments, depth + 1)))
                }
            }
            is PathSegment.Index -> {
                if (element !is JsonArray || segment.index !in element.indices) return element
                val mutable = element.toMutableList()
                if (isLeaf) {
                    mutable.removeAt(segment.index)
                } else {
                    mutable[segment.index] = removeAt(element[segment.index], segments, depth + 1)
                }
                JsonArray(mutable)
            }
        }
    }

    private fun emptyContainerFor(next: PathSegment): JsonElement = when (next) {
        is PathSegment.Key -> JsonObject(emptyMap())
        is PathSegment.Index -> JsonArray(emptyList())
    }

    private fun parsePath(rawPath: String): List<PathSegment> {
        val segments = mutableListOf<PathSegment>()
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return emptyList()

        var index = 0
        val buffer = StringBuilder()
        fun flushKey() {
            if (buffer.isNotEmpty()) {
                segments += PathSegment.Key(buffer.toString())
                buffer.clear()
            }
        }

        while (index < trimmed.length) {
            when (val ch = trimmed[index]) {
                '.' -> flushKey()
                '[' -> {
                    flushKey()
                    val end = trimmed.indexOf(']', startIndex = index + 1)
                    if (end == -1) return emptyList()
                    val parsedIndex = trimmed.substring(index + 1, end).toIntOrNull() ?: return emptyList()
                    if (parsedIndex < 0) return emptyList()
                    segments += PathSegment.Index(parsedIndex)
                    index = end
                }
                else -> buffer.append(ch)
            }
            index += 1
        }
        flushKey()
        return segments
    }

    private sealed interface PathSegment {
        data class Key(val name: String) : PathSegment
        data class Index(val index: Int) : PathSegment
    }

    companion object {
        private val DEFAULT_JSON: Json = Json {
            ignoreUnknownKeys = true
        }
    }
}
