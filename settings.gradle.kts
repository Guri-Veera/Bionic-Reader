pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Bionic Reader"
include(":app")
include(":core:bionic")
include(":core:content")
include(":core:pdf")
include(":core:ocr")
include(":core:tts")
include(":core:model")
include(":data")
include(":ui:theme")
include(":ui:components")
include(":feature:reader")
include(":feature:browser")
include(":feature:library")
include(":feature:settings")
include(":feature:onboarding")
include(":feature:overlay")
