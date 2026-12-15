pluginManagement {
    repositories {
        google()
        maven { url = uri("https://nexus-external.vkteam.ru/repository/maven-tracer-public-exposed/") }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://nexus-external.vkteam.ru/repository/maven-tracer-public-exposed/") }
        mavenCentral()
    }
}
rootProject.name = "BanyaTimer"
include(":app", ":diagnostics")
