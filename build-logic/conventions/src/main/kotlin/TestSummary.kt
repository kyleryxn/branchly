import org.gradle.api.file.Directory
import org.gradle.api.logging.Logging
import org.gradle.api.provider.MapProperty
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.tooling.events.FinishEvent
import org.gradle.tooling.events.OperationCompletionListener
import org.gradle.tooling.events.task.TaskFinishEvent
import org.gradle.tooling.events.task.TaskSkippedResult
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.extension
import kotlin.io.path.isDirectory

/**
 * Prints one line with the total tests passed, failed and skipped across every test task in the build,
 * once the build ends.
 *
 * Gradle tells the service about every task that finishes, including ones that are UP-TO-DATE or come
 * FROM-CACHE, whose tests don't run again but whose JUnit XML reports are still there. Any task with
 * reports in `build/test-results/<task name>` counts, so the Java modules' `test` and the frontend's
 * `angularTest` both do.
 */
abstract class TestSummary : BuildService<TestSummary.Parameters>, OperationCompletionListener, AutoCloseable {

    /** What the service needs to find each task's reports. */
    interface Parameters : BuildServiceParameters {

        /** Each project's build directory, by project path, such as `:branchly-domain`. */
        val buildDirs: MapProperty<String, Directory>
    }

    private val logger = Logging.getLogger(TestSummary::class.java)

    /** The report directories of the test tasks that finished in this build. */
    private val reportDirs = ConcurrentHashMap.newKeySet<Path>()

    /**
     * Notes the task's report directory, if it has one. Tasks that were skipped (NO-SOURCE, or by an
     * `onlyIf`) are left out, since any reports they have are from an earlier build.
     *
     * @param event the finished operation
     */
    override fun onFinish(event: FinishEvent) {
        if (event !is TaskFinishEvent || event.result is TaskSkippedResult) {
            return
        }

        val taskPath = event.descriptor.taskPath
        val projectPath = taskPath.substringBeforeLast(':').ifEmpty { ":" }
        val buildDir = parameters.buildDirs.get()[projectPath] ?: return
        val reportDir = buildDir.asFile.toPath().resolve("test-results").resolve(taskPath.substringAfterLast(':'))

        if (reportDir.isDirectory()) {
            reportDirs.add(reportDir)
        }
    }

    /** Adds up the reports and prints the totals, unless no test task finished. */
    override fun close() {
        if (reportDirs.isEmpty()) {
            return
        }

        val total = reportDirs.flatMap(::reportFiles).map(::count).fold(Counts(0, 0, 0), Counts::plus)
        val passed = total.tests - total.failed - total.skipped

        logger.lifecycle("\nAll tests: ${total.tests} total, $passed passed, ${total.failed} failed, ${total.skipped} skipped")
    }

    /**
     * Lists the XML reports in a directory and below it.
     *
     * @param dir the report directory
     * @return the XML files in it
     */
    private fun reportFiles(dir: Path): List<Path> {
        return Files.walk(dir).use { paths ->
            paths.filter { Files.isRegularFile(it) && it.extension == "xml" }.toList()
        }
    }

    /**
     * Counts the tests in one JUnit XML report. A Gradle report holds one `testsuite` per class, and a
     * Vitest report holds one per spec file inside a `testsuites` element, so every `testsuite` is summed.
     *
     * @param report the report file
     * @return its counts; errors count as failures
     */
    private fun count(report: Path): Counts {
        val suites = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(report.toFile())
            .getElementsByTagName("testsuite")

        return (0 until suites.length).map { suites.item(it).attributes }.fold(Counts(0, 0, 0)) { sum, suite ->
            fun attribute(name: String): Int = suite.getNamedItem(name)?.nodeValue?.toIntOrNull() ?: 0

            sum + Counts(attribute("tests"), attribute("failures") + attribute("errors"), attribute("skipped"))
        }
    }

    /**
     * Test counts.
     *
     * @property tests all tests, including failed and skipped ones
     * @property failed tests that failed or hit an error
     * @property skipped tests that were skipped or disabled
     */
    private data class Counts(val tests: Int, val failed: Int, val skipped: Int) {

        /**
         * Adds two sets of counts.
         *
         * @param other the counts to add
         * @return the sums
         */
        operator fun plus(other: Counts): Counts {
            return Counts(tests + other.tests, failed + other.failed, skipped + other.skipped)
        }
    }
}
