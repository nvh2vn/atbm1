package vn.edu.lumagallery.feature

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.lumagallery.feature.search.SearchChip
import vn.edu.lumagallery.feature.search.SearchQuery
import java.time.LocalDate
import java.time.ZoneOffset

class SearchQueryTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun parsesMonthAndYearWithDiacritics() {
        val p = SearchQuery.parse("Tháng 3 2025 đà lạt")
        assertEquals(3, p.month)
        assertEquals(2025, p.year)
        assertEquals("da lat", p.text)
    }

    @Test
    fun parsesAbbreviationAndPlainText() {
        assertEquals(12, SearchQuery.parse("thg 12").month)
        // Số bên trong tên tệp (IMG_2024…) không bị coi là năm.
        val p = SearchQuery.parse("IMG_2024")
        assertNull(p.month)
        assertNull(p.year)
        assertEquals("img_2024", p.text)
    }

    @Test
    fun ignoresInvalidMonth() {
        assertNull(SearchQuery.parse("tháng 13").month)
    }

    @Test
    fun monthWithoutYearCoversEveryYear() {
        val f = SearchQuery.buildFilter(SearchQuery.parse("tháng 3"), emptySet(), today, ZoneOffset.UTC)
        assertEquals(2026 - 2000 + 1, f.dateRangesMs!!.size)
    }

    @Test
    fun monthAndYearGivesOneRange() {
        val f = SearchQuery.buildFilter(SearchQuery.parse("tháng 2 2024"), emptySet(), today, ZoneOffset.UTC)
        val (a, b) = f.dateRangesMs!!.single()
        assertEquals(LocalDate.of(2024, 2, 1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), a)
        assertEquals(LocalDate.of(2024, 3, 1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), b)
    }

    @Test
    fun chipsMapToFilterFlags() {
        val f = SearchQuery.buildFilter(SearchQuery.parse(""), setOf(SearchChip.VIDEO, SearchChip.FAVORITE, SearchChip.THIS_YEAR), today, ZoneOffset.UTC)
        assertTrue(f.videosOnly && f.favoritesOnly && !f.screenshotsOnly)
        assertEquals(1, f.dateRangesMs!!.size)
    }

    @Test
    fun lastMonthChipUsesPreviousMonth() {
        val f = SearchQuery.buildFilter(SearchQuery.parse(""), setOf(SearchChip.LAST_MONTH), today, ZoneOffset.UTC)
        val (a, _) = f.dateRangesMs!!.single()
        assertEquals(LocalDate.of(2026, 11, 1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), a)
    }
}
