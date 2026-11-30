import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.process.ExecOperations
import java.nio.file.Files
import javax.inject.Inject
import kotlin.io.path.extension
import kotlin.io.path.nameWithoutExtension

/**
 * Sets up Git for this clone, so commit messages follow the templates in `docs/templates/git/commits`:
 *
 * - `commit.template` opens every `git commit` with the general template, `commit.txt`;
 * - one alias per type template, so `git feat` opens the editor with `feat: ` already typed;
 * - `core.hooksPath` points at the repository's hooks: `prepare-commit-msg` fills in the type and scope
 *   it can guess, `commit-msg` checks the subject line, and `post-commit`, `post-merge` and
 *   `post-rewrite` rebuild the changelog's Unreleased section.
 *
 * It only changes this clone's `.git/config`, so running it again is harmless.
 */
@UntrackedTask(because = "It changes this clone's Git settings, which Gradle can't track.")
abstract class SetupGit @Inject constructor(private val exec: ExecOperations) : DefaultTask() {

    /** The repository's top folder. */
    @get:Internal
    abstract val repoDir: DirectoryProperty

    /** The commit templates: `commit.txt` plus one `<type>.txt` per commit type. */
    @get:Internal
    abstract val templateDir: DirectoryProperty

    /** The hooks folder, relative to [repoDir]. */
    @get:Internal
    abstract val hooksPath: Property<String>

    /** Writes the settings. */
    @TaskAction
    fun configure() {
        val repo = repoDir.get().asFile.toPath()
        val templates = templateDir.get().asFile.toPath()
        val types = Files.list(templates).use { files ->
            files.filter { it.extension == "txt" && it.nameWithoutExtension != "commit" }
                .map { it.nameWithoutExtension }
                .sorted()
                .toList()
        }

        // Git reads commit.template relative to wherever `git commit` runs, so it needs the full path.
        gitConfig("commit.template", templates.resolve("commit.txt").toAbsolutePath().toString())

        // A `!` alias runs from the top of the repository, so the relative path works from any folder,
        // and Git adds any extra arguments, as in `git feat -a`.
        val relativeTemplates = repo.relativize(templates)
        types.forEach { type ->
            gitConfig("alias.$type", "!git commit -t $relativeTemplates/$type.txt")
        }

        gitConfig("core.hooksPath", hooksPath.get())

        logger.lifecycle("Git is set up for this clone:")
        logger.lifecycle("  git commit       opens ${repo.relativize(templates.resolve("commit.txt"))}")
        logger.lifecycle("  git <type>       opens that type's template: ${types.joinToString(", ")}")
        logger.lifecycle("  hooks            fill in the type and scope from the staged files and branch,")
        logger.lifecycle("                   then check the subject line (skip the check once with --no-verify)")
        logger.lifecycle("  changelog        CHANGELOG.md's [Unreleased] is rebuilt after each commit, pull and rebase")
    }

    /**
     * Sets one Git setting for this clone.
     *
     * @param key the setting, such as `core.hooksPath`
     * @param value its value
     */
    private fun gitConfig(key: String, value: String) {
        exec.exec {
            workingDir = repoDir.get().asFile
            commandLine("git", "config", "--local", key, value)
        }
    }
}
