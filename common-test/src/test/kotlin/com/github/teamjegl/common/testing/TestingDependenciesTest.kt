package com.github.teamjegl.common.testing

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant

class TestingDependenciesTest {
    @Test
    fun `mocks a clock and asserts its configured instant`() {
        val clock = mockk<Clock>()
        every { clock.instant() } returns Instant.EPOCH

        assertThat(clock.instant()).isEqualTo(Instant.EPOCH)
    }
}
