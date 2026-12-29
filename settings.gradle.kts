pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "BLAY-SURVEYOR"
include(":app")
include(":core:cad")
include(":core:survey")
include(":core:terrain")
include(":core:gis")
include(":core:data")
project(":core:cad").projectDir = file("core/cad")
project(":core:survey").projectDir = file("core/survey")
project(":core:terrain").projectDir = file("core/terrain")
project(":core:gis").projectDir = file("core/gis")
project(":core:data").projectDir = file("core/data")
