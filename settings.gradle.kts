pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "wallet"

include(":app")

// Core modules
include(":core:common")
include(":core:designsystem")
include(":core:ui")
include(":core:database")
include(":core:datastore")
include(":core:network")
include(":core:security")
include(":core:testing")

// Domain & Data
include(":domain")
include(":data")

// Blockchain modules
include(":blockchain:core")
include(":blockchain:registry")
include(":blockchain:evm")
include(":blockchain:solana")
include(":blockchain:signing")

// Feature modules
include(":feature:onboarding")
include(":feature:wallet")
include(":feature:portfolio")
include(":feature:assets")
include(":feature:send")
include(":feature:receive")
include(":feature:scanner")
include(":feature:transactions")
include(":feature:nft")
include(":feature:settings")
include(":feature:dapp")
