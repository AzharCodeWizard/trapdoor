package io.github.azharcodewizard.trapdoor.ui.platform

import androidx.compose.ui.platform.ClipEntry

expect fun textToClipEntry(text: String): ClipEntry
