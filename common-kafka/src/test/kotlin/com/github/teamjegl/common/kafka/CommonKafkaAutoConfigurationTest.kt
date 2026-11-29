package com.github.teamjegl.common.kafka

import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.CommonErrorHandler
import org.springframework.kafka.listener.DefaultErrorHandler

class CommonKafkaAutoConfigurationTest {
    private val context =
        ApplicationContextRunner().withConfiguration(AutoConfigurations.of(CommonKafkaAutoConfiguration::class.java))

    @Test
    fun `registers the codec without enabling retries or requiring a Kafka template`() {
        context.run {
            assertThat(it).hasSingleBean(CloudEventCodec::class.java)
            assertThat(it).doesNotHaveBean(CommonErrorHandler::class.java)
        }
    }

    @Test
    fun `registers the bounded handler by default with a Kafka template`() {
        context
            .withUserConfiguration(TemplateConfiguration::class.java)
            .withPropertyValues(
                "platform.common.kafka.retry.max-retries=3",
                "platform.common.kafka.retry.interval-ms=500",
                "platform.common.kafka.retry.dlt-suffix=-dlt",
            ).run {
                assertThat(it).hasSingleBean(DefaultErrorHandler::class.java)
                assertThat(it.getBean(KafkaRetryProperties::class.java)).isEqualTo(KafkaRetryProperties(3, 500, "-dlt"))
            }
    }

    @Test
    fun `backs off when retries are explicitly disabled`() {
        context
            .withUserConfiguration(TemplateConfiguration::class.java)
            .withPropertyValues("platform.common.kafka.retry.enabled=false")
            .run { assertThat(it).doesNotHaveBean(CommonErrorHandler::class.java) }
    }

    @Test
    fun `preserves a service error handler when the shared retry policy is enabled`() {
        context
            .withUserConfiguration(TemplateConfiguration::class.java, CustomHandlerConfiguration::class.java)
            .withPropertyValues("platform.common.kafka.retry.enabled=true")
            .run {
                assertThat(it).hasSingleBean(CommonErrorHandler::class.java)
                assertThat(it).doesNotHaveBean(DefaultErrorHandler::class.java)
                assertThat(it.getBean(CloudEventCodec::class.java)).isSameAs(it.getBean("customCodec"))
            }
    }

    @Configuration(proxyBeanMethods = false)
    class TemplateConfiguration {
        @Bean
        fun kafkaTemplate(): KafkaTemplate<String, ByteArray> = mockk(relaxed = true)
    }

    @Configuration(proxyBeanMethods = false)
    class CustomHandlerConfiguration {
        @Bean
        fun customHandler(): CommonErrorHandler = mockk()

        @Bean
        fun customCodec(): CloudEventCodec = mockk()
    }
}
