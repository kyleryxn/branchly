import org.gradle.api.file.DirectoryProperty
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

/**
 * The Angular dev server (`npm run start`, which is `ng serve`), run in the background for as long as
 * the build that started it.
 *
 * Gradle creates a build service the first time a task asks for it and closes it when the build ends,
 * however it ends: finished, failed, or stopped with Ctrl+C. So a server started by a long-running task
 * such as `bootRun` stops when that task does.
 */
abstract class AngularDevServer : BuildService<AngularDevServer.Parameters>, AutoCloseable {

    /** What the service needs to start the server. */
    interface Parameters : BuildServiceParameters {

        /** The Angular workspace, where `package.json` is. */
        val frontendDir: DirectoryProperty

        /** The npm command to run. */
        val npm: Property<String>

        /** The PATH for npm and node; unset to keep the build's own. */
        val path: Property<String>

        /** The port the server listens on. */
        val port: Property<Int>
    }

    private val logger = Logging.getLogger(AngularDevServer::class.java)
    private var process: Process? = null

    /**
     * Starts the server, unless this build already started it or something else is using its port,
     * such as an `ng serve` started by hand.
     */
    @Synchronized
    fun start() {
        val port = parameters.port.get()

        if (process?.isAlive == true) {
            return
        }

        if (isInUse(port)) {
            logger.lifecycle("Port $port is already in use, so the frontend isn't started again: http://localhost:$port")
            return
        }

        val builder = ProcessBuilder(parameters.npm.get(), "run", "start", "--", "--port", port.toString())
            .directory(parameters.frontendDir.get().asFile)
            .redirectErrorStream(true)
        parameters.path.orNull?.let { builder.environment()["PATH"] = it }

        val started = builder.start()
        forwardOutput(started)
        process = started
        logger.lifecycle("Starting the frontend on http://localhost:$port")
    }

    /** Stops the server and everything it started, such as the node process behind `npm run`. */
    @Synchronized
    override fun close() {
        val running = process ?: return
        val children = running.descendants().toList()

        running.destroy()
        children.forEach { it.destroy() }

        if (!running.waitFor(10, TimeUnit.SECONDS)) {
            running.destroyForcibly()
        }
        children.filter { it.isAlive }.forEach { it.destroyForcibly() }

        process = null
    }

    /**
     * Copies the server's output to the build's console, one line at a time, on a background thread.
     *
     * @param server the server's process
     */
    private fun forwardOutput(server: Process) {
        val reader = Thread({
            server.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { logger.lifecycle("[frontend] $it") }
            }
        }, "angular-dev-server-output")

        reader.isDaemon = true
        reader.start()
    }

    /**
     * Tells whether something on this machine is already listening on a port.
     *
     * @param port the port
     * @return whether a connection to it succeeds
     */
    private fun isInUse(port: Int): Boolean {
        return try {
            Socket().use { it.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 500) }
            true
        } catch (_: IOException) {
            false
        }
    }
}