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

rootProject.name = "Tollywood Tycoon"
include(":app")
include(":engines:auction", ":engines:codewords", ":engines:trivia")
include(":engines:empire-finance", ":engines:empire-production", ":engines:empire-assets")

include(":engines:empire-distribution")
include(":engines:empire-talent")
include(":engines:empire-crafts")
include(":engines:empire-story")

include(":engines:empire-sourcing")

include(":engines:empire-market")

include(":engines:empire-studio")

include(":engines:empire-film")
