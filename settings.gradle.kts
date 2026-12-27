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

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "WuxiaLife"

include(":app")
include(":baselineprofile")

include(":core:model")
include(":core:story")
include(":core:engine")
include(":core:database")
include(":core:datastore")
include(":core:data")
include(":core:designsystem")

include(":feature:life")
include(":feature:cultivation")
include(":feature:people")
include(":feature:activities")
include(":feature:profile")
include(":feature:settings")
