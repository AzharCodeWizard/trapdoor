package io.github.azharcodewizard.trapdoor.ui.platform

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry

@OptIn(ExperimentalComposeUiApi::class)
actual fun textToClipEntry(text: String): ClipEntry =
    ClipEntry.withPlainText(text)
