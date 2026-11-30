dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "platform-common"
include("common-bom", "common-core", "common-kafka", "common-test", "common-web")
include("common-contracts")
