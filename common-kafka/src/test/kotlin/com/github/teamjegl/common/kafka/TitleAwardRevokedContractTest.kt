package com.github.teamjegl.common.kafka

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

/** Serialization contract for the draft `title.award.revoked.v1` event through the shared [CloudEventCodec]. */
class TitleAwardRevokedContractTest {
    private val mapper = JsonMapper.builder().build()
    private val codec = CloudEventCodec(mapper)
    private val schema =
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12) {
                it.schemas(mapOf(ENVELOPE_1_5_0 to resource("/schemas/cloudevent-envelope-1.5.0.schema.json")))
            }.getSchema(resource("/events/title.award.revoked.v1.schema.json"))

    @ParameterizedTest
    @ValueSource(strings = ["OPERATOR_REVOKED", "POLICY_VIOLATION", "DEFINITION_DEACTIVATED"])
    fun `producer serialization matches the draft schema and keys the record by award`(reasonCode: String) {
        val revocation =
            TitleAwardRevoked(
                awardId = AWARD_ID,
                titleId = "01940ba5-5000-7000-8000-000000000003",
                userId = "01940ba5-5000-7000-8000-000000000004",
                revocationId = "01940ba5-6000-7000-8000-000000000005",
                reasonCode = reasonCode,
                revokedAt = Instant.parse("2026-12-20T00:00:00Z"),
            )
        val event = revocation.toCloudEvent("01940ba5-6000-7000-8000-000000000001")

        val record = codec.toRecord(TOPIC, event)

        assertThat(record.topic()).isEqualTo(TOPIC)
        assertThat(record.key()).isEqualTo(AWARD_ID)
        assertThat(validate(record.value().decodeToString())).isEmpty()
        val decoded = codec.decode(record.value())
        assertThat(decoded).isEqualTo(event)
        assertThat(TitleAwardRevoked.from(decoded.data)).isEqualTo(revocation)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "valid-operator-revoked",
            "valid-policy-violation",
            "valid-definition-deactivated-with-causation",
        ],
    )
    fun `consumer deserialization links the revocation to the granted award`(example: String) {
        val json = resource("/examples/title.award.revoked.v1/$example.json")

        val event = codec.decode(json.toByteArray())
        val revocation = TitleAwardRevoked.from(event.data)

        assertThat(event.type).isEqualTo(TYPE)
        assertThat(event.subject).isEqualTo("title-award/${revocation.awardId}")
        assertThat(event.partitionKey).isEqualTo(revocation.awardId)
        assertThat(event.time).isEqualTo(revocation.revokedAt)
        assertThat(event.data.path("version").intValue()).isEqualTo(REVOKED_VERSION)
        val reencoded = codec.encode(event)
        assertThat(validate(reencoded.decodeToString())).isEmpty()
        assertThat(mapper.readTree(reencoded)).isEqualTo(mapper.readTree(json))
    }

    @Test
    fun `codec rejects a revocation whose partition key is not the award`() {
        val json =
            resource("/examples/title.award.revoked.v1/valid-operator-revoked.json")
                .replace("\"partitionkey\": \"$AWARD_ID\"", "\"partitionkey\": \"$OTHER_AWARD_ID\"")

        assertThatThrownBy { codec.decode(json.toByteArray()) }.isInstanceOf(InvalidCloudEventException::class.java)
    }

    private data class TitleAwardRevoked(
        val awardId: String,
        val titleId: String,
        val userId: String,
        val revocationId: String,
        val reasonCode: String,
        val revokedAt: Instant,
    ) {
        fun toCloudEvent(id: String): CloudEvent =
            CloudEvent(
                id = id,
                source = "/reward-service",
                type = TYPE,
                subject = "title-award/$awardId",
                time = revokedAt,
                schema = "urn:team-jegl:contracts:reward-service:event:$TYPE",
                partitionKey = awardId,
                data =
                    JsonMapper.builder().build().valueToTree(
                        linkedMapOf(
                            "awardId" to awardId,
                            "titleId" to titleId,
                            "userId" to userId,
                            "version" to REVOKED_VERSION,
                            "revocationId" to revocationId,
                            "reasonCode" to reasonCode,
                            "revokedAt" to revokedAt.toString(),
                        ),
                    ),
            )

        companion object {
            fun from(data: JsonNode): TitleAwardRevoked =
                TitleAwardRevoked(
                    awardId = data.path("awardId").stringValue(),
                    titleId = data.path("titleId").stringValue(),
                    userId = data.path("userId").stringValue(),
                    revocationId = data.path("revocationId").stringValue(),
                    reasonCode = data.path("reasonCode").stringValue(),
                    revokedAt = Instant.parse(data.path("revokedAt").stringValue()),
                )
        }
    }

    private fun validate(json: String) =
        schema.validate(json, InputFormat.JSON) { context ->
            context.executionConfig { it.formatAssertionsEnabled(true) }
        }

    private fun resource(path: String): String = checkNotNull(javaClass.getResource(path)) { path }.readText()

    private companion object {
        const val TOPIC = "title.award.events"
        const val TYPE = "title.award.revoked.v1"
        const val AWARD_ID = "01940ba5-5000-7000-8000-000000000002"
        const val OTHER_AWARD_ID = "01940ba5-5000-7000-8000-000000000099"
        const val REVOKED_VERSION = 2
        const val ENVELOPE_1_5_0 = "urn:team-jegl:contracts:platform-common:schema:cloudevent-envelope:1.5.0"
    }
}
