package net.sigmabeta.sage.sample.server

import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.sigmabeta.sage.server.metrics.MetricsConfig
import net.sigmabeta.sage.server.metrics.SageMetrics
import net.sigmabeta.sage.server.metrics.metricsRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The server's metrics surface through `metricsRoute`, the route [SageMetrics.start] mounts on its
 * own listener. The [SageMetrics] instance is listener-less so the tests read the exposition inside
 * `testApplication`.
 */
class ServerMetricsTest {
    private val test = TestIdentity()

    private fun metrics() = SageMetrics("sage-sample", MetricsConfig(port = null))

    private fun metricsTest(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        val metrics = metrics()
        application {
            configureSampleServer(test.identity, metrics = metrics)
            metricsRoute(metrics)
        }
        block()
    }

    @Test
    fun `a parameterised request is recorded by route template and the exposition carries JVM series`() =
        metricsTest {
            val cookie = client.signedInCookie()
            val favorite = client.put("/api/me/favorites/list-items:7") {
                withSession(cookie)
                contentType(ContentType.Application.Json)
            }
            assertEquals(HttpStatusCode.NoContent, favorite.status)

            val response = client.get("/metrics")
            assertEquals(HttpStatusCode.OK, response.status)
            val text = response.bodyAsText()
            assertTrue(text, text.contains("http_server_requests_seconds_bucket"))
            assertTrue(text, text.contains("""route="/api/me/favorites/{contentId}""""))
            assertFalse(text, text.contains("/api/me/favorites/list-items:7"))
            assertFalse(text, text.contains("""route="list-items:7""""))
            assertTrue(text, text.contains("""app="sage-sample""""))
            for (family in listOf(
                "jvm_memory_used_bytes",
                "jvm_classes_loaded_classes",
                "jvm_threads_live_threads",
                "process_uptime_seconds",
            )) {
                assertTrue("no $family in:\n$text", text.contains(family))
            }
        }

    @Test
    fun `the app's own routes do not serve metrics`() = testApplication {
        application { configureSampleServer(test.identity, metrics = metrics()) }

        val response = client.get("/metrics")
        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertTrue(ContentType.Application.Json.match(response.contentType()!!))
        val text = response.bodyAsText()
        val error = Json.parseToJsonElement(text).jsonObject["error"]!!.jsonPrimitive.content
        assertEquals(
            "The web bundle is not bundled into this server. Run `./gradlew :apps:server:run -Psage.js=true`.",
            error,
        )
        assertFalse(text.contains("http_server_requests_seconds"))
        assertFalse(text.contains("jvm_memory_used_bytes"))
    }
}
