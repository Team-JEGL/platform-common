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
    api(libs.spring.boot.starter.webmvc)
    implementation(kotlin("reflect"))
    testImplementation(project(":common-test"))
    testImplementation(libs.jackson.databind)
    testImplementation(libs.spring.test)
}

tasks.test {
    useJUnitPlatform()
}
