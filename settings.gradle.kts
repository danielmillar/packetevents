dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("libs.versions.toml"))
        }

        create("testlibs") {
            from(files("testlibs.versions.toml"))
        }
    }
}

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "packetevents"
include("api")
include("netty-common")
// Platform modules
include("paper")
include("velocity")
// Patch modules
include(":patch:adventure-text-serializer-gson")
include(":patch:adventure-text-serializer-legacy")
// Live server integration tests (opt-in via :integration-tests:integrationTest)
include("integration-tests")
