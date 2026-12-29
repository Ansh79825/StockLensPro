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

rootProject.name = "StockLensPro"

include(":app")
include(":core:model")
include(":core:common")
include(":core:designsystem")
include(":core:database")
include(":core:datastore")
include(":core:network")
include(":core:data")
include(":core:charts")
include(":feature:dashboard")
include(":feature:markets")
include(":feature:search")
include(":feature:screener")
include(":feature:stockdetails")
include(":feature:watchlist")
include(":feature:portfolio")
include(":feature:analytics")
include(":feature:settings")
