plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
    `java-library`
    `maven-publish`
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    api(platform(libs.spring.boot.bom))
    api(libs.spring.boot.starter.kafka)
    api(libs.jackson.databind)
    implementation(kotlin("reflect"))
    testImplementation(project(":common-test"))
    testImplementation(project(":common-contracts"))
    testImplementation(libs.json.schema.validator)
    testImplementation(libs.spring.boot.test)
}

sourceSets {
    test {
        // Draft event contracts from common-contracts; they are not part of its published JAR.
        resources.srcDir(rootProject.file("common-contracts/drafts"))
    }
}

tasks.test {
    useJUnitPlatform()
}

kover {
    useJacoco(libs.versions.jacoco.get())
    reports {
        verify {
            rule {
                minBound(80)
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.koverVerify)
}
