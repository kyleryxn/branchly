// Runs an Angular workspace's npm scripts from Gradle, so `./gradlew test` and `./gradlew check`
// cover the frontend as well as the Java modules.
//
// Uses the npm named by the `branchly.npm` Gradle property when it's set, otherwise the npm on the
// PATH. Set it in ~/.gradle/gradle.properties (it's per machine), e.g. to nvm's npm under WSL, so a
// Gradle daemon started without nvm on its PATH (say, by IntelliJ) can't pick up Windows npm instead.

plugins {
    base
}

val npm = npmCommand(providers)
val npmPath = npmPath(providers)

val npmInstall = tasks.register<Exec>("npmInstall") {
    group = "frontend"
    description = "Installs the frontend's npm packages exactly as package-lock.json pins them."

    workingDir = layout.projectDirectory.asFile
    commandLine(npm, "ci", "--no-audit", "--no-fund")
    npmPath?.let { environment("PATH", it) }

    /*
     * Re-run only when the declared or locked dependencies change. npm writes
     * node_modules/.package-lock.json on every install, so it stands in for the whole folder,
     * which is far too big for Gradle to fingerprint.
     */
    inputs.files("package.json", "package-lock.json").withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file("node_modules/.package-lock.json")
}

val angularTest = tasks.register<Exec>("angularTest") {
    group = "verification"
    description = "Runs the Angular unit tests once with Vitest and writes a JUnit XML report."
    dependsOn(npmInstall)

    val report = layout.buildDirectory.file("test-results/angularTest/junit.xml")
    workingDir = layout.projectDirectory.asFile
    commandLine(
        npm, "run", "test", "--",
        "--watch=false",
        "--reporters=default",
        "--reporters=junit",
        "--output-file=${report.get().asFile.absolutePath}",
    )
    npmPath?.let { environment("PATH", it) }

    // Everything that can change a test result. With inputs and an output declared, Gradle skips
    // the task (UP-TO-DATE) when none of these changed since the last successful run.
    inputs.dir("src").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files("angular.json", "package-lock.json", "tsconfig.json", "tsconfig.spec.json")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(report)
}

// The Java modules' `test` comes from the java plugin. Registering one here makes
// `./gradlew test` at the root run the frontend tests too.
tasks.register("test") {
    group = "verification"
    description = "Runs the frontend's unit tests."
    dependsOn(angularTest)
}

tasks.named("check") {
    dependsOn(angularTest)
}