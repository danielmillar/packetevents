import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    java
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    compileOnly(libs.paper)
    compileOnly(project(":api"))
    compileOnly(project(":paper"))

    testImplementation(libs.netty)
    testImplementation(libs.gson)
    testImplementation(testlibs.bundles.junit)
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.11.2")
    testImplementation("org.junit.jupiter:junit-jupiter-params:5.11.2")
}

tasks {
    // Keep default `./gradlew check` fast and offline; run live server tests explicitly via `integrationTest`.
    test {
        enabled = false
    }

    register<Test>("integrationTest") {
        description = "Runs live Paper server integration tests across supported Minecraft versions."
        group = "verification"
        testClassesDirs = sourceSets.test.get().output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath
        dependsOn(":paper:shadowJar", ":velocity:shadowJar", jar)

        useJUnitPlatform()
        testLogging {
            events(TestLogEvent.PASSED, TestLogEvent.FAILED, TestLogEvent.SKIPPED, TestLogEvent.STANDARD_OUT)
            exceptionFormat = TestExceptionFormat.FULL
        }

        systemProperty(
            "pe.paperJar",
            project(":paper").tasks.named("shadowJar").get().outputs.files.singleFile.absolutePath
        )
        systemProperty(
            "pe.velocityJar",
            project(":velocity").tasks.named("shadowJar").get().outputs.files.singleFile.absolutePath
        )
        systemProperty("pe.testPluginJar", jar.get().archiveFile.get().asFile.absolutePath)
        systemProperty("pe.cacheDir", rootProject.layout.projectDirectory.dir(".gradle/integration-cache").asFile.absolutePath)

        val mcVersions = providers.gradleProperty("mcVersions").orNull
        if (mcVersions != null) {
            systemProperty("pe.mcVersions", mcVersions)
        }
        val includeVia = providers.gradleProperty("includeVia").orNull
        if (includeVia != null) {
            systemProperty("pe.includeVia", includeVia)
        }
        val velocityVersion = providers.gradleProperty("velocityVersion").orNull
        if (velocityVersion != null) {
            systemProperty("pe.velocityVersion", velocityVersion)
        }
    }
}
