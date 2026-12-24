package com.github.teamjegl.common.kafka

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import tools.jackson.databind.json.JsonMapper

/** `ai.*` events from `/ai-agent-service` pass the shared [CloudEventCodec] and envelope 1.6.0, not 1.5.0. */
class AiAgentEnvelopeContractTest {
    private val codec = CloudEventCodec(JsonMapper.builder().build())
    private val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
    private val envelope160 = registry.getSchema(resource("/schemas/cloudevent-envelope-1.6.0.schema.json"))
    private val envelope150 = registry.getSchema(resource("/schemas/cloudevent-envelope-1.5.0.schema.json"))

    @ParameterizedTest
    @ValueSource(strings = ["valid-ai-agent-created", "valid-ai-agent-offline"])
    fun `ai agent events round trip and are allowed only from envelope 1_6_0`(example: String) {
        val json = resource("/examples/cloudevent-envelope/$example.json")

        val event = codec.decode(json.toByteArray())
        val record = codec.toRecord(TOPIC, event)

        assertThat(event.source).isEqualTo("/ai-agent-service")
        assertThat(event.type).startsWith("ai.agent.")
        assertThat(record.key()).isEqualTo(event.partitionKey)
        assertThat(envelope160.validate(record.value().decodeToString(), InputFormat.JSON)).isEmpty()
        assertThat(envelope150.validate(json, InputFormat.JSON)).isNotEmpty()
        assertThat(codec.decode(record.value())).isEqualTo(event)
    }

    private fun resource(path: String): String = checkNotNull(javaClass.getResource(path)) { path }.readText()

    private companion object {
        const val TOPIC = "ai.agent.events"
    }
}
