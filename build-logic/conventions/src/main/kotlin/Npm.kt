import org.gradle.api.provider.ProviderFactory
import java.io.File
import java.nio.file.Path

/*
 * Which npm the build runs, shared by the branchly.angular and branchly.angular-dev-server plugins.
 *
 * The `branchly.npm` Gradle property names it when set. Set it in ~/.gradle/gradle.properties (it's per
 * machine), e.g. to nvm's npm under WSL, so a Gradle daemon started without nvm on its PATH (say, by
 * IntelliJ) can't pick up Windows npm instead. Without it, the npm on the PATH is used.
 */

/**
 * Gives the npm command to run.
 *
 * @param providers the project's providers, for reading the `branchly.npm` property
 * @return the configured npm, or `npm` from the PATH (`npm.cmd` on Windows, where npm is a batch file
 *         that a process can't start as plain "npm")
 */
fun npmCommand(providers: ProviderFactory): String {
    val configured = providers.gradleProperty("branchly.npm").orNull
    if (configured != null) {
        return configured
    }

    return if (System.getProperty("os.name").lowercase().contains("windows")) "npm.cmd" else "npm"
}

/**
 * Gives the PATH for npm and the tools it starts. npm, ng and Vitest start `node` by name, so the
 * configured npm's folder, which holds the matching node, goes first.
 *
 * @param providers the project's providers, for reading the `branchly.npm` property and the PATH
 * @return the PATH to use, or `null` to leave the PATH alone when no npm is configured
 */
fun npmPath(providers: ProviderFactory): String? {
    val binDir = providers.gradleProperty("branchly.npm")
        .orNull?.let { Path.of(it).parent } ?: return null

    // ":" on Linux and macOS, ";" on Windows.
    return listOfNotNull(binDir.toString(), providers.environmentVariable("PATH").orNull)
        .joinToString(File.pathSeparator)
}