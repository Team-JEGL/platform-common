plugins {
    base
    alias(libs.plugins.ktlint)
}

val platformVersion: String by project

allprojects {
    group = "com.github.teamjegl"
    version = platformVersion
}

ktlint {
    version.set(libs.versions.ktlint)
}

val detektCli = configurations.create("detektCli") {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    detektCli(variantOf(libs.detekt.cli) { classifier("all") })
}

val detekt by tasks.registering(JavaExec::class) {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Analyzes Kotlin sources with detekt's standalone parser."
    classpath = detektCli
    mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
    args("--input", "common-core/src,common-test/src", "--build-upon-default-config")
}

tasks.check {
    dependsOn(detekt)
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set(rootProject.libs.versions.ktlint)
    }

    plugins.withId("maven-publish") {
        configure<PublishingExtension> {
            publications {
                register<MavenPublication>("maven") {
                    val componentName = if (plugins.hasPlugin("java-platform")) "javaPlatform" else "java"
                    from(components[componentName])
                }
            }
        }
    }
}
