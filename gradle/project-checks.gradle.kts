val agentCheckPath = System.getenv("PATH")
    ?.split(java.io.File.pathSeparator)
    ?.map { java.io.File(it, "agent-check") }
    ?.firstOrNull { it.isFile && it.canExecute() }

val commentTargets = listOf(
    "api/src",
    "netty-common/src",
    "paper/src",
    "velocity/src",
    "buildSrc/src",
    "build.gradle.kts",
    "settings.gradle.kts",
    "api/build.gradle.kts",
    "paper/build.gradle.kts",
    "velocity/build.gradle.kts",
    "netty-common/build.gradle.kts",
).filter { rootProject.file(it).exists() }

tasks.register<Exec>("commentCheck") {
    group = "verification"
    description = "Run local agent-check comments when installed."
    onlyIf { agentCheckPath != null && commentTargets.isNotEmpty() }
    commandLine(
        listOf(agentCheckPath?.absolutePath ?: "agent-check", "comments", "--all-banners") + commentTargets,
    )
}

if (tasks.findByName("check") == null) {
    tasks.register("check") {
        group = "verification"
        description = "Runs all checks."
        dependsOn("commentCheck")
    }
} else {
    tasks.matching { it.name == "check" }.configureEach {
        dependsOn("commentCheck")
    }
}
