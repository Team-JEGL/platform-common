package com.github.teamjegl.common.kafka

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

class CloudEventCodecTest {
    private val mapper = JsonMapper.builder().build()
    private val codec = CloudEventCodec(mapper)
    private val key = "019ac35c-8500-7000-8000-000000000001"
    private val event =
        CloudEvent(
            id = "019ac35c-8500-7000-8000-000000000002",
            source = "/challenge-service",
            type = "challenge.participation.completed.v1",
            subject = "participation/$key",
            time = Instant.parse("2026-11-28T00:00:00Z"),
            schema = "urn:team-jegl:contracts:challenge-service:event:challenge.participation.completed.v1",
            partitionKey = key,
            data = mapper.readTree("""{"score":10}"""),
        )

    @Test
    fun `writes a structured Kafka record and reads it back`() {
        val record = codec.toRecord("challenge.participation.events", event)
        val json = mapper.readTree(record.value())

        assertThat(record.key()).isEqualTo(key)
        assertThat(String(record.headers().lastHeader("content-type").value(), Charsets.UTF_8))
            .isEqualTo("application/cloudevents+json; charset=UTF-8")
        assertThat(json.path("specversion").stringValue()).isEqualTo("1.0")
        assertThat(json.path("partitionkey").stringValue()).isEqualTo(key)
        assertThat(codec.decode(record.value())).isEqualTo(event)
    }

    @Test
    fun `ignores unknown attributes but rejects an incompatible spec version`() {
        val json = String(codec.encode(event), Charsets.UTF_8)
        val extended = json.replaceFirst("{", """{"futureextension":"future",""")

        assertThat(codec.decode(extended.toByteArray())).isEqualTo(event)
        assertThatThrownBy { codec.decode(json.replace("1.0", "0.3").toByteArray()) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rejects malformed JSON and invalid envelope fields with a dedicated exception`() {
        val json = codec.encode(event).decodeToString()
        val invalid =
            listOf(
                "{",
                "[]",
                json.replace(""""specversion":"1.0",""", ""),
                json.replace(""""specversion":"1.0"""", """"specversion":1"""),
                json.replace("application/json", "text/plain"),
                json.replace("2026-11-28T00:00:00Z", "2026-11-28T00:00:00+00:00"),
                json.replace("2026-11-28T00:00:00Z", "invalidZ"),
                json.replace("""{"score":10}""", "[]"),
            )

        for (value in invalid) {
            assertThatThrownBy { codec.decode(value.toByteArray()) }
                .isInstanceOf(InvalidCloudEventException::class.java)
        }
    }

    @Test
    fun `round trips tracing and correlation extensions`() {
        val traced =
            event.copy(
                traceParent = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
                traceState = "vendor=value",
                correlationId = event.id,
                causationId = key,
            )

        assertThat(codec.decode(codec.encode(traced))).isEqualTo(traced)
    }

    @Test
    fun `rejects a partition key that differs from the subject aggregate ID`() {
        assertThatThrownBy { event.copy(partitionKey = event.id) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
