package net.sigmabeta.sage.sample.feature.search

import net.sigmabeta.sage.appcomm.LCE
import net.sigmabeta.sage.sample.models.SearchResult
import net.sigmabeta.sage.search.SearchSubmission
import net.sigmabeta.sage.testing.FakeTelemetry
import org.junit.Assert.assertEquals
import org.junit.Test

/** When a submission counts as one `search_performed`, and with which number. */
class SearchTelemetryReporterTest {
    private val telemetry = FakeTelemetry()
    private val reporter = SearchTelemetryReporter(telemetry)

    @Test
    fun `two queries that both arrive settled are both recorded`() {
        reporter.onSubmission(settled("abc", list = 2, grid = 1))
        reporter.onSubmission(settled("def", list = 0, grid = 0))

        assertEquals(listOf(3, 0), counts())
    }

    @Test
    fun `the same submission emitted again is not recorded again`() {
        reporter.onSubmission(settled("abc", list = 1))
        reporter.onSubmission(settled("abc", list = 1))

        assertEquals(listOf(1), counts())
    }

    @Test
    fun `nothing is recorded until both sections have settled`() {
        val list = LCE.Content(results(2))
        reporter.onSubmission(SearchSubmission("abc", null))
        reporter.onSubmission(SearchSubmission("abc", SearchResults(list, LCE.Loading("grid"))))
        assertEquals(emptyList<Int>(), counts())

        reporter.onSubmission(SearchSubmission("abc", SearchResults(list, LCE.Error("grid", IllegalStateException()))))
        assertEquals(listOf(2), counts())
    }

    @Test
    fun `the same query is recorded again after the field was cleared`() {
        reporter.onSubmission(settled("abc", list = 1))
        reporter.onSubmission(null)
        reporter.onSubmission(settled("abc", list = 1))

        assertEquals(listOf(1, 1), counts())
    }

    private fun counts() = telemetry.calls.map { (it as FakeTelemetry.Call.Search).resultCount }

    private fun settled(query: String, list: Int = 0, grid: Int = 0) =
        SearchSubmission(query, SearchResults(LCE.Content(results(list)), LCE.Content(results(grid))))

    private fun results(count: Int): List<SearchResult> =
        List(count) { SearchResult(id = it.toLong(), name = "Name", caption = "Caption") }
}
