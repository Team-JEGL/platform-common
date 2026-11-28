package com.github.teamjegl.common.core

import java.time.Clock
import java.util.UUID

/**
 * Generates RFC 9562 UUID v7 values using Unix milliseconds and 74 random bits.
 * IDs generated in the same millisecond have random ordering.
 */
class UuidV7Generator(
    private val clock: Clock = Clock.systemUTC(),
) {
    fun next(): UUID {
        val timestamp = clock.millis()
        require(timestamp in 0..MAX_TIMESTAMP) { "Clock must supply a 48-bit unsigned Unix timestamp in milliseconds" }

        val randomUuid = UUID.randomUUID()
        val randA = randomUuid.mostSignificantBits and RAND_A_MASK
        val mostSignificantBits = (timestamp shl TIMESTAMP_SHIFT) or VERSION_BITS or randA
        // The low half of a v4 UUID already has the RFC variant and 62 random bits.
        return UUID(mostSignificantBits, randomUuid.leastSignificantBits)
    }

    private companion object {
        const val MAX_TIMESTAMP = 0xFFFF_FFFF_FFFFL
        const val TIMESTAMP_SHIFT = 16
        const val VERSION_BITS = 0x7000L
        const val RAND_A_MASK = 0x0FFFL
    }
}
