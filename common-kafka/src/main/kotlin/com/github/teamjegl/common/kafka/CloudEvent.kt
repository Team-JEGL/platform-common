package com.github.teamjegl.common.kafka

import tools.jackson.databind.JsonNode
import java.time.Instant

data class CloudEvent(
    val id: String,
    val source: String,
    val type: String,
    val subject: String,
    val time: Instant,
    val schema: String,
    val partitionKey: String,
    val data: JsonNode,
    val traceParent: String? = null,
    val traceState: String? = null,
    val correlationId: String? = null,
    val causationId: String? = null,
) {
    init {
        require(uuidV7.matches(id)) { "CloudEvent id must be a canonical UUID v7" }
        require(serviceSource.matches(source)) { "CloudEvent source must be a service path" }
        require(versionedType.matches(type)) { "CloudEvent type must have a positive version" }
        require(subjectPattern.matches(subject)) { "CloudEvent subject must identify an aggregate" }
        require(partitionKey == subject.substringAfter('/')) { "CloudEvent partition key must match the subject ID" }
        require(schemaPattern.matches(schema)) { "CloudEvent data schema must be a platform event schema URN" }
        require(data.isObject) { "CloudEvent data must be a JSON object" }
        require(traceParent == null || traceParentPattern.matches(traceParent)) { "Invalid CloudEvent traceparent" }
        require(traceState == null || traceState.length <= MAX_TRACE_STATE_LENGTH) { "Invalid CloudEvent tracestate" }
        require(correlationId == null || uuidV7.matches(correlationId)) { "Invalid CloudEvent correlationid" }
        require(causationId == null || uuidV7.matches(causationId)) { "Invalid CloudEvent causationid" }
    }

    private companion object {
        const val UUID_V7 = "[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"
        const val MAX_TRACE_STATE_LENGTH = 512
        val uuidV7 = Regex(UUID_V7)
        val serviceSource = Regex("/[a-z]+(?:-[a-z]+)*-service")
        val versionedType = Regex("[a-z]+\\.[a-z]+(?:-[a-z]+)*\\.[a-z]+(?:-[a-z]+)*\\.v[1-9][0-9]*")
        val subjectPattern = Regex("[a-z]+(?:-[a-z]+)*/$UUID_V7")
        val schemaPattern = Regex("urn:team-jegl:contracts:[a-z-]+:event:[a-z.-]+\\.v[1-9][0-9]*")
        val traceParentPattern = Regex("00-(?!0{32}-)[0-9a-f]{32}-(?!0{16}-)[0-9a-f]{16}-[0-9a-f]{2}")
    }
}
