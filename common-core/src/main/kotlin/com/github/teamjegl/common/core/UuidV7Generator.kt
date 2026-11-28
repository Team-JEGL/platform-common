package com.github.teamjegl.common.core

import java.time.Clock
import java.util.UUID

class UuidV7Generator(
    private val clock: Clock = Clock.systemUTC(),
) {
    fun next(): UUID = UUID(clock.millis(), 0L)
}
