package com.github.teamjegl.common.contracts;

import com.networknt.schema.InputFormat;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContractSchemaTest {
    private static final SchemaRegistry REGISTRY =
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);

    @ParameterizedTest(name = "{0}/{1}")
    @CsvSource({
        "cloudevent-envelope, valid-challenge-completed, true",
        "cloudevent-envelope, valid-badge-awarded, true",
        "cloudevent-envelope, invalid-event-id-uuid-v4, false",
        "cloudevent-envelope, invalid-specversion-0.3, false",
        "cloudevent-envelope, invalid-type-without-version, false",
        "cloudevent-envelope, invalid-unknown-extension, false",
        "problem-details, valid-not-found-with-detail, true",
        "problem-details, valid-validation-failed, true",
        "problem-details, invalid-about-blank-type, false",
        "problem-details, invalid-missing-code, false",
        "problem-details, invalid-success-status, false",
        "principal-ref, valid-user, true",
        "principal-ref, valid-system, true",
        "principal-ref, invalid-type, false",
        "principal-ref, invalid-uuid, false",
        "principal-ref, invalid-extra-property, false",
        "participation-scope, valid-individual, true",
        "participation-scope, valid-global, true",
        "participation-scope, valid-group, true",
        "participation-scope, invalid-unknown, false",
        "participation-scope, invalid-object, false",
        "resource-ref, valid-platform-content, true",
        "resource-ref, valid-external-creature, true",
        "resource-ref, invalid-namespace, false",
        "resource-ref, invalid-empty-id, false",
        "resource-ref, invalid-extra-property, false",
    })
    void validatesExamples(String contract, String example, boolean valid) throws IOException {
        validatesExample(contract, contract, example, valid);
    }

    @ParameterizedTest(name = "CloudEvent envelope versions/{0}")
    @CsvSource({
        "valid-challenge-completed, true, true, true, true, true, true, true",
        "valid-badge-awarded, true, true, true, true, true, true, true",
        "valid-social-group-created, false, true, true, true, true, true, true",
        "valid-content-item-registered, false, true, true, true, true, true, true",
        "valid-existing-social-follow-created, false, true, true, true, true, true, true",
        "valid-community-space-created, false, false, true, true, true, true, true",
        "invalid-community-source-under-1.1.0, false, false, true, true, true, true, true",
        "invalid-community-type-under-1.1.0, false, false, true, true, true, true, true",
        "invalid-event-id-uuid-v4, false, false, false, false, false, false, false",
        "invalid-specversion-0.3, false, false, false, false, false, false, false",
        "invalid-type-without-version, false, false, false, false, false, false, false",
        "invalid-unknown-extension, false, false, false, false, false, false, false",
        "invalid-unlisted-service, false, false, false, false, false, false, false",
        "invalid-source-without-service-suffix, false, false, false, false, false, false, false",
        "valid-asset-reservation-changed, false, false, false, true, true, true, true",
        "valid-asset-wallet-credited, false, false, false, true, true, true, true",
        "valid-asset-source-under-1.3.0, false, false, false, true, true, true, true",
        "valid-asset-type-under-1.3.0, false, false, false, true, true, true, true",
        "invalid-unlisted-source, false, false, false, false, false, false, false",
        "invalid-unlisted-type, false, false, false, false, false, false, false",
        "valid-activity-record-created, false, false, false, false, true, true, true",
        "valid-activity-record-verified, false, false, false, false, true, true, true",
        "valid-activity-record-corrected, false, false, false, false, true, true, true",
        "valid-activity-source-under-1.4.0, false, false, false, false, true, true, true",
        "valid-activity-type-under-1.4.0, false, false, false, false, true, true, true",
        "invalid-activity-typo-source, false, false, false, false, false, false, false",
        "valid-title-award-granted, false, false, false, false, false, true, true",
        "valid-title-award-revoked, false, false, false, false, false, true, true",
        "invalid-title-service-source, false, false, false, false, false, false, false",
        "invalid-ai-source-under-1.5.0, false, false, false, false, false, false, true",
        "invalid-ai-type-under-1.5.0, false, false, false, false, false, false, true",
        "valid-badge-award-revoked, true, true, true, true, true, true, true",
        "valid-ai-agent-created, false, false, false, false, false, false, true",
        "valid-ai-agent-offline, false, false, false, false, false, false, true",
        "invalid-ai-gateway-source, false, false, false, false, false, false, false",
        "invalid-ai-agent-type-domain, false, false, false, false, false, false, false",
        "invalid-schedule-source-under-1.6.0, false, false, false, false, false, false, false",
    })
    void validatesCloudEventEnvelopeVersions(
            String example,
            boolean validInV100,
            boolean validInV110,
            boolean validInV120,
            boolean validInV130,
            boolean validInV140,
            boolean validInV150,
            boolean validInV160)
            throws IOException {
        validatesExample("cloudevent-envelope", "cloudevent-envelope", example, validInV100);
        validatesExample("cloudevent-envelope-1.1.0", "cloudevent-envelope", example, validInV110);
        validatesExample("cloudevent-envelope-1.2.0", "cloudevent-envelope", example, validInV120);
        validatesExample("cloudevent-envelope-1.3.0", "cloudevent-envelope", example, validInV130);
        validatesExample("cloudevent-envelope-1.4.0", "cloudevent-envelope", example, validInV140);
        validatesExample("cloudevent-envelope-1.5.0", "cloudevent-envelope", example, validInV150);
        validatesExample("cloudevent-envelope-1.6.0", "cloudevent-envelope", example, validInV160);
    }

    @ParameterizedTest(name = "resource-publication/{0}")
    @CsvSource({
        "valid-q04-public-maps-to-public-global, true",
        "valid-q04-followers-maps-to-restricted-followers, true",
        "valid-q04-private-maps-to-private-self, true",
        "valid-channel-data-public-in-channel, true",
        "valid-crew-via-group-alias, true",
        "valid-legacy-social-group-ref, true",
        "valid-restricted-custom-in-channel, true",
        "invalid-channel-audience-without-spaceref, false",
        "invalid-global-audience-with-spaceref, false",
        "invalid-missing-policy-version, false",
        "invalid-private-with-global-audience, false",
        "invalid-public-with-followers, false",
        "invalid-q04-value-used-as-visibility, false",
        "invalid-self-audience-but-public, false",
        "invalid-social-namespace-space-type, false",
        "invalid-space-ref-non-uuid7, false",
    })
    void validatesResourcePublication(String example, boolean valid) throws IOException {
        var references = Map.of(
                "urn:team-jegl:contracts:platform-common:schema:principal-ref:1.0.0",
                readResource("/schemas/principal-ref.schema.json"),
                "urn:team-jegl:contracts:platform-common:schema:resource-ref:1.0.0",
                readResource("/schemas/resource-ref.schema.json"));
        var registry = SchemaRegistry.withDefaultDialect(
                SpecificationVersion.DRAFT_2020_12, builder -> builder.schemas(references));
        validatesExample(registry, "resource-publication-1.0.0", "resource-publication", example, valid);
    }

    @ParameterizedTest(name = "title.award.revoked.v1/{0}")
    @CsvSource({
        "valid-operator-revoked, true",
        "valid-policy-violation, true",
        "valid-definition-deactivated-with-causation, true",
        "invalid-free-text-reason, false",
        "invalid-unlisted-reason-code, false",
        "invalid-version-1, false",
        "invalid-missing-revocation-id, false",
        "invalid-missing-award-id, false",
        "invalid-revoked-at-not-utc, false",
        "invalid-title-service-source, false",
        "invalid-granted-type, false",
        "invalid-causationid, false",
    })
    void validatesTitleAwardRevoked(String example, boolean valid) throws IOException {
        var references = Map.of(
                "urn:team-jegl:contracts:platform-common:schema:cloudevent-envelope:1.5.0",
                readResource("/schemas/cloudevent-envelope-1.5.0.schema.json"));
        var registry = SchemaRegistry.withDefaultDialect(
                SpecificationVersion.DRAFT_2020_12, builder -> builder.schemas(references));
        var schema = registry.getSchema(readResource("/schemas/events/title.award.revoked.v1.schema.json"));
        var json = readResource("/examples/title.award.revoked.v1/" + example + ".json");
        var errors = schema.validate(json, InputFormat.JSON, context ->
                context.executionConfig(config -> config.formatAssertionsEnabled(true)));

        assertEquals(valid, errors.isEmpty(), errors::toString);
    }

    @Test
    void titleAwardRevokedIdMatchesDataschema() throws IOException {
        var id = "urn:team-jegl:contracts:reward-service:event:title.award.revoked.v1";
        var schema = readResource("/schemas/events/title.award.revoked.v1.schema.json");

        assertTrue(schema.contains("\"$id\": \"" + id + "\""), "schema $id");
        assertTrue(schema.contains("\"const\": \"" + id + "\""), "dataschema const");
        assertTrue(readResource("/examples/cloudevent-envelope/valid-title-award-revoked.json")
                .contains("\"dataschema\": \"" + id + "\""), "envelope example dataschema");
    }

    @ParameterizedTest(name = "badge.award.revoked.v1/{0}")
    @CsvSource({
        "valid-operator-revoked, true",
        "valid-policy-violation, true",
        "valid-definition-deactivated-with-causation, true",
        "invalid-free-text-reason, false",
        "invalid-unlisted-reason-code, false",
        "invalid-version-1, false",
        "invalid-missing-revocation-id, false",
        "invalid-missing-award-id, false",
        "invalid-revoked-at-not-utc, false",
        "invalid-reward-service-source, false",
        "invalid-badge-award-subject, false",
        "invalid-granted-type, false",
        "invalid-causationid, false",
    })
    void validatesBadgeAwardRevoked(String example, boolean valid) throws IOException {
        var references = Map.of(
                "urn:team-jegl:contracts:platform-common:schema:cloudevent-envelope:1.6.0",
                readResource("/schemas/cloudevent-envelope-1.6.0.schema.json"));
        var registry = SchemaRegistry.withDefaultDialect(
                SpecificationVersion.DRAFT_2020_12, builder -> builder.schemas(references));
        var schema = registry.getSchema(readResource("/schemas/events/badge.award.revoked.v1.schema.json"));
        var json = readResource("/examples/badge.award.revoked.v1/" + example + ".json");
        var errors = schema.validate(json, InputFormat.JSON, context ->
                context.executionConfig(config -> config.formatAssertionsEnabled(true)));

        assertEquals(valid, errors.isEmpty(), errors::toString);
    }

    @Test
    void badgeAwardRevokedIdMatchesDataschema() throws IOException {
        var id = "urn:team-jegl:contracts:badge-service:event:badge.award.revoked.v1";
        var schema = readResource("/schemas/events/badge.award.revoked.v1.schema.json");

        assertTrue(schema.contains("\"$id\": \"" + id + "\""), "schema $id");
        assertTrue(schema.contains("\"const\": \"" + id + "\""), "dataschema const");
        assertTrue(readResource("/examples/cloudevent-envelope/valid-badge-award-revoked.json")
                .contains("\"dataschema\": \"" + id + "\""), "envelope example dataschema");
    }

    private static void validatesExample(String schemaName, String exampleDirectory, String example, boolean valid)
            throws IOException {
        validatesExample(REGISTRY, schemaName, exampleDirectory, example, valid);
    }

    private static void validatesExample(
            SchemaRegistry registry, String schemaName, String exampleDirectory, String example, boolean valid)
            throws IOException {
        var schema = registry.getSchema(readResource("/schemas/" + schemaName + ".schema.json"));
        var json = readResource("/examples/" + exampleDirectory + "/" + example + ".json");
        var errors = schema.validate(json, InputFormat.JSON, context ->
                context.executionConfig(config -> config.formatAssertionsEnabled(true)));

        assertEquals(valid, errors.isEmpty(), errors::toString);
    }

    private static String readResource(String path) throws IOException {
        try (var stream = ContractSchemaTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
