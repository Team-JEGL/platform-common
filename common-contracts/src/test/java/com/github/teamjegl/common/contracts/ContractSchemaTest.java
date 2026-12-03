package com.github.teamjegl.common.contracts;

import com.networknt.schema.InputFormat;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

    @ParameterizedTest(name = "CloudEvent envelope 1.1.0/{0}")
    @CsvSource({
        "valid-challenge-completed, true, true",
        "valid-badge-awarded, true, true",
        "valid-social-group-created, false, true",
        "valid-content-item-registered, false, true",
        "invalid-event-id-uuid-v4, false, false",
        "invalid-specversion-0.3, false, false",
        "invalid-type-without-version, false, false",
        "invalid-unknown-extension, false, false",
        "invalid-unlisted-service, false, false",
        "invalid-source-without-service-suffix, false, false",
    })
    void validatesCloudEventEnvelopeVersions(String example, boolean validInV100, boolean validInV110)
            throws IOException {
        validatesExample("cloudevent-envelope", "cloudevent-envelope", example, validInV100);
        validatesExample("cloudevent-envelope-1.1.0", "cloudevent-envelope", example, validInV110);
    }

    private static void validatesExample(String schemaName, String exampleDirectory, String example, boolean valid)
            throws IOException {
        var schema = REGISTRY.getSchema(readResource("/schemas/" + schemaName + ".schema.json"));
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
