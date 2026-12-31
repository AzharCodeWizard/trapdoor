package io.github.azharcodewizard.trapdoor.ui.platform

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection

@OptIn(ExperimentalComposeUiApi::class)
actual fun textToClipEntry(text: String): ClipEntry =
    ClipEntry(StringSelection(text))
