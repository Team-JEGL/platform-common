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
    api(libs.spring.boot.starter.webmvc)
    implementation(kotlin("reflect"))
    testImplementation(project(":common-test"))
    testImplementation(libs.jackson.databind)
    testImplementation(libs.spring.boot.test)
    testImplementation(libs.spring.test)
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
