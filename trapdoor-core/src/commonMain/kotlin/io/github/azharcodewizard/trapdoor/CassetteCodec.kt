package io.github.azharcodewizard.trapdoor

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

interface CassetteCodec {
    fun buildCassette(
        name: String,
        transactions: List<HttpTransaction>
    ): Cassette

    fun encodeCassette(cassette: Cassette): String
    fun decodeCassette(json: String): Cassette
    fun encodeRules(rules: List<MockRule>): String
    fun decodeRules(json: String): List<MockRule>
    fun toCurl(transaction: HttpTransaction): String
    fun toKotlinMockRuleSnippet(transaction: HttpTransaction): String
}

class DefaultCassetteCodec(
    private val clock: TrapdoorClock,
    private val redactor: TrafficRedactor,
    private val jsonCodec: Json = PRETTY_JSON
) : CassetteCodec {

    override fun buildCassette(name: String, transactions: List<HttpTransaction>): Cassette {
        val entries = transactions
            .filter { it.response != null }
            .sortedBy { it.id }
            .map { tx ->
                val res = tx.response!!
                CassetteEntry(
                    method = tx.request.method,
                    url = tx.request.url,
                    host = tx.request.host,
                    path = tx.request.path,
                    queryParams = tx.request.queryParams,
                    requestHeaders = redactor.redactHeaders(tx.request.headers),
                    requestBody = redactor.redactBody(tx.request.body, tx.request.contentType),
                    statusCode = res.statusCode,
                    statusMessage = res.statusMessage,
                    responseHeaders = redactor.redactHeaders(res.headers),
                    responseContentType = res.contentType,
                    responseBody = redactor.redactBody(res.body, res.contentType)
                )
            }
        return Cassette(
            name = name,
            createdAtMs = clock.nowEpochMs(),
            entries = entries
        )
    }

    override fun encodeCassette(cassette: Cassette): String =
        jsonCodec.encodeToString(Cassette.serializer(), cassette)

    override fun decodeCassette(json: String): Cassette =
        jsonCodec.decodeFromString(Cassette.serializer(), json)

    override fun encodeRules(rules: List<MockRule>): String =
        jsonCodec.encodeToString(ListSerializer(MockRule.serializer()), rules)

    override fun decodeRules(json: String): List<MockRule> =
        jsonCodec.decodeFromString(ListSerializer(MockRule.serializer()), json)

    override fun toCurl(transaction: HttpTransaction): String = buildString {
        val req = transaction.request
        append("curl -X ${req.method} '${escapeSingleQuote(req.url)}'")
        redactor.redactHeaders(req.headers).forEach { (key, value) ->
            append(" -H '${escapeSingleQuote("$key: $value")}'")
        }
        val body = redactor.redactBody(req.body, req.contentType)
        if (!body.isNullOrEmpty()) {
            append(" --data '${escapeSingleQuote(body)}'")
        }
    }

    override fun toKotlinMockRuleSnippet(transaction: HttpTransaction): String {
        val req = transaction.request
        val res = transaction.response
        val status = res?.statusCode ?: 200
        val body = redactor.redactBody(res?.body, res?.contentType).orEmpty()
        val escapedPath = Regex.escape(req.path)
        return buildString {
            appendLine("Trapdoor.addMockRule {")
            appendLine("    name(\"Mock ${req.method} ${req.path}\")")
            appendLine("    match(method = \"${req.method}\", path = \"$escapedPath\", host = \"${Regex.escape(req.host)}\")")
            appendLine("    respond(")
            appendLine("        statusCode = $status,")
            appendLine("        body = \"\"\"$body\"\"\"")
            appendLine("    )")
            append("}")
        }
    }

    private fun escapeSingleQuote(value: String): String =
        value.replace("'", "'\"'\"'")

    companion object {
        val PRETTY_JSON: Json = Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }
    }
}

class CassettePlayer(
    private val cassette: Cassette
) {
    private val consumedIndices = mutableSetOf<Int>()

    fun nextMatch(method: String, path: String, host: String): CassetteEntry? {
        val upperMethod = method.uppercase()
        val exactMatchIndex = cassette.entries.indices.firstOrNull { index ->
            index !in consumedIndices &&
                cassette.entries[index].method.equals(upperMethod, ignoreCase = true) &&
                cassette.entries[index].host.equals(host, ignoreCase = true) &&
                cassette.entries[index].path == path
        }
        if (exactMatchIndex != null) {
            consumedIndices += exactMatchIndex
            return cassette.entries[exactMatchIndex]
        }
        return cassette.entries.firstOrNull { entry ->
            entry.method.equals(upperMethod, ignoreCase = true) &&
                entry.path == path
        }
    }

    fun reset() {
        consumedIndices.clear()
    }
}
