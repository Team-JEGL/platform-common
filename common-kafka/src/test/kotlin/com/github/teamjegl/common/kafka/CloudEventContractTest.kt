package com.github.teamjegl.common.kafka

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

class CloudEventContractTest {
    private val codec = CloudEventCodec(JsonMapper.builder().build())
    private val schema =
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(fixture("cloudevent-envelope.schema.json"))

    @Test
    fun `valid example and its encoded round trip agree with the producer schema`() {
        val json = fixture("valid-challenge-completed.json")

        assertThat(schema.validate(json, InputFormat.JSON)).isEmpty()
        val event = codec.decode(json.toByteArray())
        val encoded = codec.encode(event)
        assertThat(schema.validate(encoded.decodeToString(), InputFormat.JSON)).isEmpty()
        assertThat(codec.decode(encoded)).isEqualTo(event)
    }

    @Test
    fun `invalid examples are rejected by the producer schema`() {
        val invalidEnvelopes =
            listOf("invalid-event-id-uuid-v4.json", "invalid-specversion-0.3.json", "invalid-type-without-version.json")

        for (file in invalidEnvelopes) {
            val json = fixture(file)
            assertThat(schema.validate(json, InputFormat.JSON)).describedAs(file).isNotEmpty()
            assertThatThrownBy { codec.decode(json.toByteArray()) }.isInstanceOf(InvalidCloudEventException::class.java)
        }

        val unknownExtension = fixture("invalid-unknown-extension.json")
        assertThat(schema.validate(unknownExtension, InputFormat.JSON)).isNotEmpty()
        assertThat(codec.decode(unknownExtension.toByteArray()))
            .isEqualTo(codec.decode(fixture("valid-challenge-completed.json").toByteArray()))
    }

    private fun fixture(name: String): String = checkNotNull(javaClass.getResource("/contracts/$name")).readText()
}
