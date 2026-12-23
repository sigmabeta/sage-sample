package net.sigmabeta.sage.sample.telemetry.fake

import net.sigmabeta.sage.testing.TestCollector
import net.sigmabeta.sage.telemetry.TelemetryEndpoint
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Text a crash carries in its message, which only the local crash file may keep. */
const val CRASH_PRIVATE_TEXT = "Private text"

/** The `eventName` field of a crash Event, as the collector body spells it. */
val CRASH_EVENT = """"eventName":"crash" """.trimEnd()

/** The exception class a simulated crash sends; its message is never sent. */
const val CRASH_EXCEPTION_CLASS = "java.lang.IllegalStateException"

/** How long a launch that must send nothing gets to do it anyway. */
const val SILENCE_MS = 1_000L

/** How long a test waits for a stored marker, a queued text or a delivered crash. */
const val MARKER_TIMEOUT_MS = 10_000L

/** How often a waiting test checks again. */
const val POLL_MS = 20L

/** How long a crash Event gets to reach the collector or the queue file. */
val CRASH_TIMEOUT = 75.seconds

/** The thread name of a simulated crash. */
private const val CRASH_THREAD_NAME = "sage-sample-crash-test"

/** The tick a test sleeps while waiting for the clock to pass a marker. */
private const val CLOCK_TICK_MS = 1L

/** A crash whose message holds [CRASH_PRIVATE_TEXT]. */
fun crash(): IllegalStateException = IllegalStateException("Section $CRASH_PRIVATE_TEXT")

/**
 * Runs [block] with the default uncaught exception handler replaced by one that does nothing, so a
 * simulated crash never ends the test JVM, then restores the original handler.
 */
fun <T> withSilentCrashHandler(block: () -> T): T {
    val original = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { _, _ -> }
    try {
        return block()
    } finally {
        Thread.setDefaultUncaughtExceptionHandler(original)
    }
}

/** Fires [crash] through the handler the launch under test installed. */
fun simulateCrash() {
    checkNotNull(Thread.getDefaultUncaughtExceptionHandler())
        .uncaughtException(Thread(CRASH_THREAD_NAME), crash())
}

/**
 * Waits until the clock has passed [marker]. A crash in the marker's own millisecond is not sent, so
 * the simulated crash must happen strictly after the marker was saved.
 */
fun awaitAfter(marker: Long) {
    while (System.currentTimeMillis() <= marker) Thread.sleep(CLOCK_TICK_MS)
}

/** Every body the collector has received, joined by newlines. */
fun TestCollector.sent(): String = bodies.joinToString("\n")

/** How many crash Events [sent] contains. */
fun crashEvents(sent: String): Int = sent.split(CRASH_EVENT).size - 1

/** This file's text, or empty if it is absent or gone. */
fun File.textOrEmpty(): String = try {
    if (isFile) readText() else ""
} catch (_: IOException) {
    ""
}

/** Waits until [text] is in this queue file. */
fun File.awaitContains(text: String, timeout: Duration = CRASH_TIMEOUT) {
    val deadline = System.currentTimeMillis() + timeout.inWholeMilliseconds
    while (true) {
        val queued = textOrEmpty()
        if (text in queued) return
        check(System.currentTimeMillis() < deadline) {
            """
            No [$text] in $this within $timeout:
            $queued
            """.trimIndent()
        }
        Thread.sleep(POLL_MS)
    }
}

/**
 * Waits until a body received after the first [before] bodies holds [text] and [queue] no longer
 * does. The collector adds a body before it answers, and the reporter removes it from the queue only
 * after the answer; ending a launch as soon as the body appears could leave [text] queued, and the
 * next launch would send it again.
 */
fun TestCollector.awaitNewDelivered(before: Int, text: String, queue: File, timeout: Duration = CRASH_TIMEOUT) {
    val deadline = System.currentTimeMillis() + timeout.inWholeMilliseconds
    while (true) {
        val fresh = bodies.drop(before).joinToString("\n")
        val queued = queue.textOrEmpty()
        if (text in fresh && text !in queued) return
        check(System.currentTimeMillis() < deadline) {
            """
            No delivered [$text] after body $before within $timeout. Sent:
            $fresh
            Queued:
            $queued
            """.trimIndent()
        }
        Thread.sleep(POLL_MS)
    }
}

/** An endpoint on a loopback port nothing is listening on. */
fun unreachableEndpoint(): TelemetryEndpoint {
    val port = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
    return TelemetryEndpoint("http://127.0.0.1:$port/v1/logs", "test-token")
}
