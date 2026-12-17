package vn.edu.lumagallery.feature.search

import vn.edu.lumagallery.data.media.MediaFilter
import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId

/** Kết quả phân tích ô tìm kiếm: tháng/năm dạng chữ và phần còn lại là tên. */
data class ParsedQuery(val text: String, val month: Int?, val year: Int?)

enum class SearchChip { VIDEO, FAVORITE, SCREENSHOT, THIS_YEAR, LAST_MONTH }

object SearchQuery {
    private val MONTH_RE = Regex("""\b(?:thang|thg)\s*(\d{1,2})\b""")
    private val YEAR_RE = Regex("""\b(20\d\d|19\d\d)\b""")

    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace('đ', 'd')

    /** Hiểu "tháng 3", "thg 3", "thang 3 2025", "2025" và phần còn lại là tên tệp/album. */
    fun parse(input: String): ParsedQuery {
        var rest = normalize(input).trim()
        var month: Int? = null
        var year: Int? = null
        MONTH_RE.find(rest)?.let { m ->
            val v = m.groupValues[1].toInt()
            if (v in 1..12) { month = v; rest = rest.replace(m.value, " ") }
        }
        YEAR_RE.find(rest)?.let { m -> year = m.groupValues[1].toInt(); rest = rest.replace(m.value, " ") }
        return ParsedQuery(rest.trim().replace(Regex("\\s+"), " "), month, year)
    }

    fun buildFilter(
        parsed: ParsedQuery,
        chips: Set<SearchChip>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): MediaFilter {
        fun ms(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
        var month = parsed.month
        var year = parsed.year
        if (SearchChip.THIS_YEAR in chips && year == null) year = today.year
        if (SearchChip.LAST_MONTH in chips && month == null && year == null) {
            val lm = today.withDayOfMonth(1).minusMonths(1)
            month = lm.monthValue; year = lm.year
        }
        val ranges: List<Pair<Long, Long>>? = when {
            month != null && year != null -> LocalDate.of(year!!, month!!, 1).let { listOf(ms(it) to ms(it.plusMonths(1))) }
            year != null -> listOf(ms(LocalDate.of(year!!, 1, 1)) to ms(LocalDate.of(year!! + 1, 1, 1)))
            month != null -> (2000..today.year).map { y -> LocalDate.of(y, month!!, 1).let { ms(it) to ms(it.plusMonths(1)) } }
            else -> null
        }
        return MediaFilter(
            videosOnly = SearchChip.VIDEO in chips,
            favoritesOnly = SearchChip.FAVORITE in chips,
            screenshotsOnly = SearchChip.SCREENSHOT in chips,
            nameQuery = parsed.text.ifBlank { null },
            dateRangesMs = ranges,
        )
    }
}
