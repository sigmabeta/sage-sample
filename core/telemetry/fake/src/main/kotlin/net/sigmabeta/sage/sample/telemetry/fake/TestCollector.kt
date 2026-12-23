package net.sigmabeta.sage.sample.telemetry.fake

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import net.sigmabeta.sage.sample.telemetry.SampleTelemetryLaunch
import net.sigmabeta.sage.sample.telemetry.startTelemetry
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** A Telemetry collector on this machine that keeps the body of every request. */
class TestCollector : AutoCloseable {
    private val received = CopyOnWriteArrayList<String>()

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/v1/logs") { exchange ->
            received += exchange.requestBody.use { it.readBytes().decodeToString() }
            exchange.sendResponseHeaders(OK, NO_BODY)
            exchange.close()
        }
        start()
    }

    val endpoint = TelemetryEndpoint("http://127.0.0.1:${server.address.port}/v1/logs", "test-token")

    /** Every body received so far. */
    val bodies: List<String> get() = received.toList()

    /**
     * Starts [first], lets [use] record Events in it, ends it once [queue] holds all of [expected], then starts
     * [next] over the same files, as the user's next launch would. Returns every body once the collector has all
     * of [expected].
     */
    fun <G : SampleTelemetryLaunch> bodiesOfTwoLaunches(
        first: G,
        next: () -> G,
        queue: File,
        expected: List<String>,
        use: G.() -> Unit,
    ): String {
        first.launched {
            await("app_open") { bodies.joinToString() }
            use()
            expected.forEach { text -> await(text) { bodies.joinToString() + queue.readTextOrEmpty() } }
        }
        return next().launched {
            expected.forEach { text -> await(text) { bodies.joinToString() } }
            bodies.joinToString("\n")
        }
    }

    /** Starts [launch], lets [use] record Events in it and gives it time to send them. Returns what arrived. */
    fun <G : SampleTelemetryLaunch> bodiesOfOneLaunch(launch: G, use: G.() -> Unit): List<String> = launch.launched {
        use()
        runBlocking { delay(SILENCE) }
        bodies
    }

    override fun close() = server.stop(0)

    private fun <G : SampleTelemetryLaunch, R> G.launched(block: G.() -> R): R {
        val handler = Thread.getDefaultUncaughtExceptionHandler()
        startTelemetry()
        try {
            return block()
        } finally {
            appScope.cancel()
            Thread.setDefaultUncaughtExceptionHandler(handler)
        }
    }

    private fun await(text: String, source: () -> String) = runBlocking {
        withTimeoutOrNull(TIMEOUT) { while (text !in source()) delay(POLL) }
            ?: error("No \"$text\" after $TIMEOUT in: ${source()}")
    }

    private fun File.readTextOrEmpty(): String = if (exists()) readText() else ""

    private companion object {
        const val OK = 200
        const val NO_BODY = -1L
        val TIMEOUT = 30.seconds
        val POLL = 20.milliseconds
        val SILENCE = 1.seconds
    }
}
