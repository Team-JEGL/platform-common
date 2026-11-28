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
    api(libs.junit.jupiter)
    api(libs.assertj)
    api(libs.mockk)
    runtimeOnly(libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
}
