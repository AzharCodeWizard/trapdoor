package io.github.azharcodewizard.trapdoor

import kotlin.time.Clock

interface TrapdoorClock {
    fun nowEpochMs(): Long
}

internal object SystemTrapdoorClock : TrapdoorClock {
    override fun nowEpochMs(): Long = Clock.System.now().toEpochMilliseconds()
}
