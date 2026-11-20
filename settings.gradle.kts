// Repositories are declared once, here, and projects may not add their own. A module that could
// quietly add a repository could pull a dependency the licence gate never sees resolved from the
// declared sources.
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

rootProject.name = "earshot"

// Three modules and no more until one of the ADR 0011 triggers is met.
include(":core", ":cli", ":app")
