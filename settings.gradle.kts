rootProject.name = "Trapdoor"

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

include(":trapdoor-core")
include(":trapdoor-ktor")
include(":trapdoor-okhttp")
include(":trapdoor-ui")
include(":trapdoor-no-op")
include(":sample:shared")
include(":sample:androidApp")
include(":sample:desktopApp")
