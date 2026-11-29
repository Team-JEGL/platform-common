package com.github.teamjegl.common.kafka

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.clients.producer.ProducerRecord
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.ListenerExecutionFailedException
import org.springframework.kafka.support.KafkaHeaders
import java.util.concurrent.CompletableFuture

class KafkaDeadLetterTest {
    @Test
    fun `publishes malformed events directly to the configured DLT without sensitive exception headers`() {
        val template = mockk<KafkaTemplate<String, ByteArray>>(relaxed = true)
        val published = slot<ProducerRecord<String, ByteArray>>()
        every { template.send(capture(published)) } returns CompletableFuture.completedFuture(mockk(relaxed = true))
        val properties = KafkaRetryProperties(maxRetries = 2, intervalMs = 0, dltSuffix = ".dead")
        val handler = CommonKafkaAutoConfiguration.RetryConfiguration().platformKafkaErrorHandler(template, properties)
        val record = ConsumerRecord("sample.events", 1, 42L, "key", "{".toByteArray())
        val failure = ListenerExecutionFailedException("listener failure", InvalidCloudEventException("private input"))

        assertThat(handler.handleOne(failure, record, mockk(), mockk())).isTrue()

        verify(exactly = 1) { template.send(any<ProducerRecord<String, ByteArray>>()) }
        val dead = published.captured
        assertThat(dead.topic()).isEqualTo("sample.events.dead")
        assertThat(dead.partition()).isEqualTo(1)
        assertThat(dead.key()).isEqualTo(record.key())
        assertThat(dead.value()).isEqualTo(record.value())
        assertThat(dead.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_MESSAGE)).isNull()
        assertThat(dead.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_STACKTRACE)).isNull()
        assertThat(dead.headers().lastHeader(KafkaHeaders.DLT_ORIGINAL_TOPIC)).isNotNull()
    }
}
