package io.github.azharcodewizard.trapdoor.ui.platform

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry

actual fun textToClipEntry(text: String): ClipEntry =
    ClipEntry(ClipData.newPlainText("Trapdoor", text))
