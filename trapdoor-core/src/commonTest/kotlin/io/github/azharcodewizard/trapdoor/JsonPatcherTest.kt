package io.github.azharcodewizard.trapdoor

import kotlin.test.Test
import kotlin.test.assertEquals

class JsonPatcherTest {
    private val patcher = JsonPatcher()

    @Test
    fun setsNestedObjectArrayValuesAndRemovesKeys() {
        val original = """{"user":{"name":"Sam","isPro":false,"temp":"x"},"items":[{"price":10},{"price":20}]}"""
        val patched = patcher.apply(
            body = original,
            patch = MockPatch(
                set = mapOf(
                    "user.isPro" to "true",
                    "user.tier" to "gold",
                    "items[0].price" to "0",
                    "meta.source" to "trapdoor"
                ),
                remove = setOf("user.temp", "items[1]")
            )
        )

        assertEquals(
            """{"user":{"name":"Sam","isPro":true,"tier":"gold"},"items":[{"price":0}],"meta":{"source":"trapdoor"}}""",
            patched
        )
    }

    @Test
    fun leavesNonJsonBodyUnchanged() {
        val raw = "plain-text-body"
        val result = patcher.apply(raw, MockPatch(set = mapOf("a" to "1")))
        assertEquals(raw, result)
    }
}
