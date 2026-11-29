plugins {
    java
}

group = "io.branchly"
version = "0.1.0-SNAPSHOT"

val libs = the<VersionCatalogsExtension>().named("libs")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.findVersion("java")
            .get()
            .requiredVersion
            .toInt())
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"

    // Spring binds @PathVariable / @RequestParam / @Param by parameter name.
    // The Boot plugin adds this only to branchly-app; the library modules need it too.
    options.compilerArgs.add("-parameters")
}

// Load Mockito as a Java agent. JDK 21+ warns when Mockito attaches itself at runtime,
// and a future JDK will block it.
val mockitoAgent = configurations.create("mockitoAgent")

dependencies {
    mockitoAgent(platform(libs.findLibrary("spring-boot-bom").get()))
    mockitoAgent(libs.findLibrary("mockito-core").get()) {
        isTransitive = false
    }
}

// Every module's tests get the shared helpers, except the helper module itself.
if (path != ":branchly-test-support") {
    dependencies {
        testImplementation(project(":branchly-test-support"))
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform {
        // Run only tagged tests: ./gradlew test -PincludeTags=123 (a tag expression, e.g. "smoke & !slow").
        // Without the property, every test runs.
        providers.gradleProperty("includeTags").orNull?.let {
            includeTags(it)
        }
    }

    testLogging {
        events("passed", "skipped", "failed")
    }

    val taskPath = path
    val taskLogger = logger

    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) = Unit
        override fun beforeTest(testDescriptor: TestDescriptor) = Unit
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) = Unit
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            if (suite.parent == null) {
                taskLogger.lifecycle(
                    "\n$taskPath: ${result.testCount} tests, " +
                    "${result.successfulTestCount} passed, " +
                    "${result.failedTestCount} failed, " +
                    "${result.skippedTestCount} skipped"
                )
            }
        }
    })

    // Capture a local file collection, not the script-level `mockitoAgent`: a lambda that
    // touches a script property captures the whole script, which the configuration cache rejects.
    val agentJar = files(mockitoAgent)
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-javaagent:${agentJar.singleFile}")
    })
}

pluginManager.withPlugin("java") {
    val junitPlatformProperties = rootProject.layout.projectDirectory
        .file("junit-platform.properties")

    tasks.named<ProcessResources>("processTestResources") {
        from(junitPlatformProperties)
    }
}
