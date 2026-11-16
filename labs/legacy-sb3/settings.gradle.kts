pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral() // o plugin OpenRewrite resolve o rewrite-bom a partir do Maven Central
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "legacy-sb3"
