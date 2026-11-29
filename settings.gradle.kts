pluginManagement {
    includeBuild("build-logic")

    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    // Optional: lets Gradle download JDK 25 if it isn't installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS

    repositories {
        mavenCentral()
    }
}

rootProject.name = "branchly"

include(
    "branchly-domain",
    "branchly-application",
    "branchly-api",
    "branchly-persistence",
    "branchly-geonames",
    "branchly-app",
    "branchly-test-support",
    "frontend"
)

include("branchly-test-support")