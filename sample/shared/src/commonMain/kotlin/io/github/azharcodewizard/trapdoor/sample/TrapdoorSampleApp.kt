package io.github.azharcodewizard.trapdoor.sample

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.azharcodewizard.trapdoor.FaultKind
import io.github.azharcodewizard.trapdoor.Trapdoor
import io.github.azharcodewizard.trapdoor.ktor.TrapdoorKtorPlugin
import io.github.azharcodewizard.trapdoor.sample.resources.Res
import io.github.azharcodewizard.trapdoor.sample.resources.sample_btn_checkout
import io.github.azharcodewizard.trapdoor.sample.resources.sample_btn_items
import io.github.azharcodewizard.trapdoor.sample.resources.sample_btn_live_profile
import io.github.azharcodewizard.trapdoor.sample.resources.sample_btn_open_inspector
import io.github.azharcodewizard.trapdoor.sample.resources.sample_hint_shortcut
import io.github.azharcodewizard.trapdoor.sample.resources.sample_result_idle
import io.github.azharcodewizard.trapdoor.sample.resources.sample_result_label
import io.github.azharcodewizard.trapdoor.sample.resources.sample_subtitle
import io.github.azharcodewizard.trapdoor.sample.resources.sample_title
import io.github.azharcodewizard.trapdoor.ui.TrapdoorHost
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorTheme
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

class SampleNetworkClient {
    val client = HttpClient(
        MockEngine { request ->
            val path = request.url.encodedPath
            val jsonBody = when (path) {
                "/v1/profile" -> """{"id":"u-42","name":"Azhar","isPro":false,"accessToken":"demo-secret-token"}"""
                "/v1/catalog" -> """{"items":[{"sku":"TD-01","title":"Drafting Notebook","price":18},{"sku":"TD-02","title":"Steel Ruler","price":12}]}"""
                "/v1/checkout" -> """{"orderId":"ORD-9041","status":"confirmed","total":30}"""
                else -> """{"error":"not_found"}"""
            }
            respond(
                content = jsonBody,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }
    ) {
        install(TrapdoorKtorPlugin)
    }
}

fun seedTrapdoorDemoData() {
    if (Trapdoor.mockRules.value.isNotEmpty()) return
    Trapdoor.addMockRule {
        id("demo-patch-pro")
        name("Force Pro Profile")
        get(path = "/v1/profile", host = "api\\.trapdoor\\.dev")
        respondPatch(set = mapOf("isPro" to "true"))
    }
    Trapdoor.addMockRule {
        id("demo-timeout")
        name("Checkout Timeout")
        post(path = "/v1/checkout", host = "api\\.trapdoor\\.dev")
        enabled(false)
        respondFault(FaultKind.TIMEOUT, message = "Simulated checkout timeout")
    }
}

@Composable
fun TrapdoorSampleApp(
    openInspectorInitially: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val network = remember {
        seedTrapdoorDemoData()
        if (openInspectorInitially) Trapdoor.open()
        SampleNetworkClient()
    }
    val idleText = stringResource(Res.string.sample_result_idle)
    var lastResponse by remember { mutableStateOf(idleText) }

    fun executeCall(block: suspend () -> String) {
        scope.launch {
            lastResponse = runCatching { block() }.getOrElse { error ->
                "${error::class.simpleName}: ${error.message.orEmpty()}"
            }
        }
    }

    TrapdoorHost(showEdgeHandle = true) {
        TrapdoorTheme(darkTheme = false) {
            val colors = TrapdoorTheme.colors
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                color = colors.canvas
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.sample_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink
                    )
                    Text(
                        text = stringResource(Res.string.sample_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                executeCall {
                                    network.client.get("https://api.trapdoor.dev/v1/profile") {
                                        header("Authorization", "Bearer demo-live-header")
                                    }.bodyAsText()
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, colors.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.surface,
                                contentColor = colors.ink
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(Res.string.sample_btn_live_profile))
                        }
                        OutlinedButton(
                            onClick = {
                                executeCall {
                                    network.client.get("https://api.trapdoor.dev/v1/catalog").bodyAsText()
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, colors.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.surface,
                                contentColor = colors.ink
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(Res.string.sample_btn_items))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                executeCall {
                                    network.client.post("https://api.trapdoor.dev/v1/checkout") {
                                        contentType(ContentType.Application.Json)
                                        setBody("""{"cartId":"c-19","total":30}""")
                                    }.bodyAsText()
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, colors.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.surface,
                                contentColor = colors.ink
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(Res.string.sample_btn_checkout))
                        }
                        Button(
                            onClick = Trapdoor::open,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(Res.string.sample_btn_open_inspector))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.sample_result_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface, RoundedCornerShape(6.dp))
                            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = lastResponse,
                            style = TrapdoorTheme.typography.monoBody.copy(color = colors.ink)
                        )
                    }
                    Text(
                        text = stringResource(Res.string.sample_hint_shortcut),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                }
            }
        }
    }
}
