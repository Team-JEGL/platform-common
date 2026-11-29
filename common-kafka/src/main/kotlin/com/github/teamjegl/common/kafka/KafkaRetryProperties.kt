package com.github.teamjegl.common.kafka

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("platform.common.kafka.retry")
data class KafkaRetryProperties(
    val maxRetries: Long = 2,
    val intervalMs: Long = DEFAULT_INTERVAL_MS,
    val dltSuffix: String = ".dlt",
) {
    init {
        require(maxRetries in 0..MAX_RETRIES) { "max-retries must be between 0 and $MAX_RETRIES" }
        require(intervalMs in 0..MAX_INTERVAL_MS) { "interval-ms must be between 0 and $MAX_INTERVAL_MS" }
        require(suffixPattern.matches(dltSuffix)) { "dlt-suffix must be a nonempty Kafka topic suffix" }
    }

    private companion object {
        const val DEFAULT_INTERVAL_MS = 1_000L
        const val MAX_RETRIES = 10L
        const val MAX_INTERVAL_MS = 60_000L
        val suffixPattern = Regex("[a-zA-Z0-9._-]+")
    }
}
