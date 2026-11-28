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
    testImplementation(project(":common-test"))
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
