package com.github.teamjegl.common.core

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UuidV7Test {
    @Test
    fun `encodes the clock timestamp and RFC 9562 version and variant`() {
        val instant = Instant.parse("2026-11-28T01:02:03.456Z")
        val generator = UuidV7Generator(Clock.fixed(instant, ZoneOffset.UTC))

        val uuid = generator.next()

        assertThat(uuid.mostSignificantBits ushr 16).isEqualTo(instant.toEpochMilli())
        assertThat(uuid.version()).isEqualTo(7)
        assertThat(uuid.variant()).isEqualTo(2)
    }

    @Test
    fun `generates distinct IDs within one millisecond`() {
        val generator = UuidV7Generator(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC))

        assertThat(List(1000) { generator.next() }).doesNotHaveDuplicates()
    }
}
