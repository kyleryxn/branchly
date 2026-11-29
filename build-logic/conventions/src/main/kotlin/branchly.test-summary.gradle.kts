// Prints the total tests passed, failed and skipped across the whole build when it ends.
// Apply it to the root project only: it listens to every task in the build, and a second
// registration would hear each task twice.

/** Gives the script Gradle's build-events registry, which a script can't inject directly. */
interface BuildEvents {

    /** Lets a build service hear about each task as it finishes. */
    @get:Inject
    val registry: BuildEventsListenerRegistry
}

// Projects are all created before the root is configured, so every build directory is known here.
val buildDirs = allprojects.associate { it.path to it.layout.buildDirectory.get() }

val summary = gradle.sharedServices.registerIfAbsent("testSummary", TestSummary::class) {
    parameters.buildDirs.putAll(buildDirs)
}

objects.newInstance<BuildEvents>().registry.onTaskCompletion(summary)
