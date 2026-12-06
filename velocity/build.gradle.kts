import xyz.jpenilla.runvelocity.task.RunVelocity

plugins {
    packetevents.`shadow-conventions`
    packetevents.`library-conventions`
    packetevents.`publish-conventions`
    xyz.jpenilla.`run-velocity`
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly(libs.netty)
    compileOnly(libs.velocity)
    annotationProcessor(libs.velocity)
    shadow(project(":api", "shadow"))
    shadow(project(":netty-common"))
    compileShadowOnly(libs.bstats.velocity)
    // Velocity already bundles with adventure

    testImplementation(libs.netty)
    testImplementation(libs.velocity)
    testImplementation(libs.gson)
    testImplementation(testlibs.bundles.adventure)
    testImplementation(testlibs.bundles.adventure.serializers)
    testImplementation(project(":api"))
    testImplementation(project(":netty-common"))
    testImplementation(testlibs.bundles.junit)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

configure<JavaPluginExtension> {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks {
    named<RunVelocity>("runVelocity") {
        velocityVersion("4.3.1")
        runDirectory = rootDir.resolve("run/velocity/")

        javaLauncher = project.javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}
