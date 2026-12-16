pluginManagement {
    repositories {
        google()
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

rootProject.name = "SnapErrBook"
include(":app")
include(":core:segmentation")
include(":core:domain")
include(":core:data")
include(":core:ocr")
include(":core:image")
include(":core:export")
