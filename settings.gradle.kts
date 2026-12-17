plugins {
    // Downloads a JDK 21 automatically if the machine doesn't have one.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "dbmind-ai"

include(
    "libs:core",
    "libs:adapter-spi",
    "libs:adapter-postgres",
    "libs:adapter-mongodb",
    "apps:api",
    "apps:collector",
)

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories { mavenCentral() }
}
