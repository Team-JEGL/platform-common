plugins {
    `java-platform`
    `maven-publish`
}

javaPlatform {
    allowDependencies()
}

dependencies {
    api(platform(libs.spring.boot.bom))
    constraints {
        api(project(":common-core"))
        api(project(":common-kafka"))
        api(project(":common-test"))
        api(project(":common-web"))
    }
}
