pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

plugins {
    // Baixa automaticamente o JDK 25 caso a máquina não o tenha (Windows e Linux).
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "streamflix"

include(
    "platform-starter",
    "ratings-api",
    "ratings-grpc",
    "catalog-dgs",
    "reviews-dgs",
    "startup-advisor",
    "runtime-lab",
    "web-dashboard",
)
