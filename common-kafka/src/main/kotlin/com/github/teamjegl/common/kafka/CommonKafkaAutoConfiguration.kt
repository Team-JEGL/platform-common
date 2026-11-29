package com.github.teamjegl.common.kafka

import org.apache.kafka.common.TopicPartition
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.CommonErrorHandler
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer.HeaderNames.HeadersToAdd
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.util.backoff.FixedBackOff
import tools.jackson.databind.json.JsonMapper

@AutoConfiguration(
    afterName = [
        "org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration",
        "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration",
    ],
)
class CommonKafkaAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    fun cloudEventCodec(mapper: ObjectProvider<JsonMapper>): CloudEventCodec =
        CloudEventCodec(mapper.getIfUnique() ?: JsonMapper.builder().build())

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnBean(KafkaTemplate::class)
    @ConditionalOnProperty(
        prefix = "platform.common.kafka.retry",
        name = ["enabled"],
        havingValue = "true",
        matchIfMissing = true,
    )
    @EnableConfigurationProperties(KafkaRetryProperties::class)
    class RetryConfiguration {
        @Bean
        @ConditionalOnMissingBean(CommonErrorHandler::class)
        fun platformKafkaErrorHandler(
            template: KafkaTemplate<*, *>,
            properties: KafkaRetryProperties,
        ): DefaultErrorHandler {
            val recoverer =
                DeadLetterPublishingRecoverer(template) { record, _ ->
                    TopicPartition(record.topic() + properties.dltSuffix, record.partition())
                }
            recoverer.setFailIfSendResultIsError(true)
            recoverer.setVerifyPartition(false)
            recoverer.excludeHeader(HeadersToAdd.EX_MSG, HeadersToAdd.EX_STACKTRACE)
            return DefaultErrorHandler(recoverer, FixedBackOff(properties.intervalMs, properties.maxRetries)).apply {
                addNotRetryableExceptions(InvalidCloudEventException::class.java)
                setResetStateOnRecoveryFailure(false)
                setResetStateOnExceptionChange(false)
            }
        }
    }
}
