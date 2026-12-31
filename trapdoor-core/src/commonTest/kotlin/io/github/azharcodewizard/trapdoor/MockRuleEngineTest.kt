package io.github.azharcodewizard.trapdoor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class MockRuleEngineTest {
    private val checkoutReq = HttpRequestSnapshot(
        method = "POST",
        url = "https://api.example.com/v1/checkout?dryRun=true",
        host = "api.example.com",
        path = "/v1/checkout",
        queryParams = mapOf("dryRun" to "true"),
        headers = mapOf("X-Env" to "staging"),
        body = """{"cartId":"c1"}""",
        contentType = "application/json"
    )

    @Test
    fun supportsPrioritySequenceAndMaxHits() {
        val engine = DefaultMockRuleEngine(MockMode.MOCK_FIRST)
        engine.addMockRule {
            id("low")
            name("Fallback 200")
            post(path = "/v1/checkout")
            priority(1)
            respond(statusCode = 200, body = """{"source":"fallback"}""")
        }
        engine.addMockRule {
            id("retry")
            name("Retry Flow")
            post(path = "/v1/checkout", host = "api\\.example\\.com")
            query("dryRun", "true")
            header("x-env", "staging")
            bodyContains("cartId")
            priority(10)
            maxHits(2)
            respondSequence(
                MockResponseSpec(statusCode = 503, body = """{"error":"busy"}"""),
                MockResponseSpec(statusCode = 201, body = """{"ok":true}""")
            )
        }

        val first = assertIs<RuleEvaluation.Synthetic>(engine.evaluate(checkoutReq))
        val second = assertIs<RuleEvaluation.Synthetic>(engine.evaluate(checkoutReq))
        val third = assertIs<RuleEvaluation.Synthetic>(engine.evaluate(checkoutReq))

        assertEquals("retry", first.ruleId)
        assertEquals(503, first.response.statusCode)
        assertEquals("retry", second.ruleId)
        assertEquals(201, second.response.statusCode)
        assertEquals("low", third.ruleId)
        assertEquals(200, third.response.statusCode)
        assertEquals(2, engine.ruleHitCount("retry"))
    }

    @Test
    fun respectsMockModesAndPatchRules() {
        val engine = DefaultMockRuleEngine(MockMode.MOCK_FIRST)
        engine.addMockRule {
            id("patch")
            get(path = "/v1/profile")
            respondPatch(set = mapOf("isPro" to "true"))
        }

        val profileReq = HttpRequestSnapshot(
            method = "GET",
            url = "https://api.example.com/v1/profile",
            host = "api.example.com",
            path = "/v1/profile"
        )

        val patchEval = assertIs<RuleEvaluation.PatchLive>(engine.evaluate(profileReq))
        assertEquals("patch", patchEval.ruleId)

        engine.setMockMode(MockMode.PASSTHROUGH_RECORD)
        assertIs<RuleEvaluation.NoMatch>(engine.evaluate(profileReq))

        engine.setMockMode(MockMode.MOCK_ONLY)
        val unmatched = assertIs<RuleEvaluation.Synthetic>(engine.evaluate(checkoutReq))
        assertEquals(DefaultMockRuleEngine.MOCK_ONLY_RULE_ID, unmatched.ruleId)
        assertEquals(503, unmatched.response.statusCode)

        engine.setMockMode(MockMode.OFF)
        assertIs<RuleEvaluation.NoMatch>(engine.evaluate(checkoutReq))
    }
}
