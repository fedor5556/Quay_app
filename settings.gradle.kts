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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Quay"

include(":app")
include(":core-model")
include(":core-ssh")
include(":core-terminal")
include(":core-vault")
include(":feature-hosts")
include(":feature-terminal")
include(":feature-sftp")
include(":feature-keys")
include(":feature-settings")
