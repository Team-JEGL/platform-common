plugins {
    alias(libs.plugins.kotlin.jvm)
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
    testImplementation(libs.spring.boot.test)
}

tasks.test {
    useJUnitPlatform()
}
