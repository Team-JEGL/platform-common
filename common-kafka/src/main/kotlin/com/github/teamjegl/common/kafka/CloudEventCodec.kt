package com.github.teamjegl.common.kafka

import org.apache.kafka.clients.producer.ProducerRecord
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.Instant
import java.time.format.DateTimeParseException

open class CloudEventCodec(
    private val mapper: JsonMapper,
) {
    open fun encode(event: CloudEvent): ByteArray {
        val attributes =
            mutableMapOf<String, Any>(
                "specversion" to SPEC_VERSION,
                "id" to event.id,
                "source" to event.source,
                "type" to event.type,
                "subject" to event.subject,
                "time" to event.time.toString(),
                "datacontenttype" to JSON,
                "dataschema" to event.schema,
                "partitionkey" to event.partitionKey,
                "data" to event.data,
            )
        event.traceParent?.let { attributes["traceparent"] = it }
        event.traceState?.let { attributes["tracestate"] = it }
        event.correlationId?.let { attributes["correlationid"] = it }
        event.causationId?.let { attributes["causationid"] = it }
        return mapper.writeValueAsBytes(attributes)
    }

    open fun decode(value: ByteArray): CloudEvent =
        try {
            decodeEnvelope(value)
        } catch (_: JacksonException) {
            throw InvalidCloudEventException("Malformed CloudEvent JSON")
        } catch (_: DateTimeParseException) {
            throw InvalidCloudEventException("Invalid CloudEvent timestamp")
        } catch (ex: IllegalArgumentException) {
            throw InvalidCloudEventException(ex.message ?: "Invalid CloudEvent envelope")
        }

    private fun decodeEnvelope(value: ByteArray): CloudEvent {
        val json = mapper.readTree(value)
        require(json.isObject) { "CloudEvent must be a JSON object" }
        require(json.requiredString("specversion") == SPEC_VERSION) { "Unsupported CloudEvent specversion" }
        require(json.requiredString("datacontenttype") == JSON) { "CloudEvent data must use application/json" }
        val time = json.requiredString("time")
        require(time.endsWith('Z')) { "CloudEvent time must be in UTC with a Z suffix" }
        return CloudEvent(
            id = json.requiredString("id"),
            source = json.requiredString("source"),
            type = json.requiredString("type"),
            subject = json.requiredString("subject"),
            time = Instant.parse(time),
            schema = json.requiredString("dataschema"),
            partitionKey = json.requiredString("partitionkey"),
            data = json.path("data"),
            traceParent = json.optionalString("traceparent"),
            traceState = json.optionalString("tracestate"),
            correlationId = json.optionalString("correlationid"),
            causationId = json.optionalString("causationid"),
        )
    }

    fun toRecord(
        topic: String,
        event: CloudEvent,
    ): ProducerRecord<String, ByteArray> =
        ProducerRecord(topic, event.partitionKey, encode(event)).apply {
            headers().add("content-type", CONTENT_TYPE.toByteArray(Charsets.UTF_8))
        }

    private fun JsonNode.requiredString(key: String): String = requireNotNull(optionalString(key)) { "Missing $key" }

    private fun JsonNode.optionalString(field: String): String? {
        val node = path(field)
        if (node.isMissingNode) return null
        require(node.isString) { "CloudEvent $field must be a JSON string" }
        return node.stringValue()
    }

    companion object {
        const val CONTENT_TYPE = "application/cloudevents+json; charset=UTF-8"
        private const val SPEC_VERSION = "1.0"
        private const val JSON = "application/json"
    }
}
