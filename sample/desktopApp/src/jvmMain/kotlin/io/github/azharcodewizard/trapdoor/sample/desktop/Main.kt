package io.github.azharcodewizard.trapdoor.sample.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.azharcodewizard.trapdoor.sample.TrapdoorSampleApp

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Trapdoor Demo",
        state = rememberWindowState(width = 440.dp, height = 860.dp)
    ) {
        TrapdoorSampleApp(openInspectorInitially = false)
    }
}
