plugins {
    `java-library`
    `maven-publish`
}

version = "1.5.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

sourceSets {
    test {
        // Draft event contracts are validated by tests but are not packaged into the JAR.
        resources.srcDir("drafts")
    }
}

dependencies {
    testImplementation(platform(libs.spring.boot.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.json.schema.validator)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
}
