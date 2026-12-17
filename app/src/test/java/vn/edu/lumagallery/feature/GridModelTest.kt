package vn.edu.lumagallery.feature

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.lumagallery.data.media.LibraryIndex
import vn.edu.lumagallery.feature.library.GridModel
import vn.edu.lumagallery.feature.library.GroupBy
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class GridModelTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 17)

    private fun ms(y: Int, m: Int, d: Int, h: Int = 12) =
        LocalDate.of(y, m, d).atTime(h, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun index(vararg dates: Long) = LibraryIndex(LongArray(dates.size) { (100 + it).toLong() }, dates)

    @Test
    fun emptyIndexGivesEmptyModel() {
        val m = GridModel.build(LibraryIndex.EMPTY, GroupBy.DAY, today, zone)
        assertEquals(0, m.entryCount)
        assertEquals(-1, m.sectionIndexOfPosition(0))
    }

    @Test
    fun groupsByDayWithHeaders() {
        // 3 ảnh ngày 15, 1 ảnh ngày 14, 2 ảnh ngày 2/12/2025
        val idx = index(ms(2026, 12, 15, 20), ms(2026, 12, 15, 10), ms(2026, 12, 15, 9), ms(2026, 12, 14), ms(2025, 12, 2, 8), ms(2025, 12, 2, 7))
        val m = GridModel.build(idx, GroupBy.DAY, today, zone)
        assertEquals(3, m.sections.size)
        assertEquals(listOf(3, 1, 2), m.sections.map { it.count })
        assertEquals(listOf(0, 3, 4), m.sections.map { it.start })
        // header, 0,1,2, header, 3, header, 4,5
        assertEquals(listOf(-1, 0, 1, 2, -2, 3, -3, 4, 5), m.entries.toList())
        assertTrue(m.sections[0].label.endsWith("15 thg 12"))
        assertTrue(m.sections[2].label.endsWith("2 thg 12, 2025"))
    }

    @Test
    fun headerEntryIndexAndPositionMappingAreConsistent() {
        val idx = index(ms(2026, 12, 15), ms(2026, 12, 15), ms(2026, 12, 14), ms(2026, 12, 13), ms(2026, 12, 13))
        val m = GridModel.build(idx, GroupBy.DAY, today, zone)
        for (s in m.sections.indices) {
            assertTrue(m.isHeader(m.headerEntryIndex(s)))
            assertEquals(s, m.sectionOfHeader(m.headerEntryIndex(s)))
        }
        for (p in 0 until idx.size) {
            val e = m.entryIndexOfPosition(p)
            assertEquals(p, m.positionOf(e))
        }
    }

    @Test
    fun monthAndYearGrouping() {
        val idx = index(ms(2026, 12, 15), ms(2026, 12, 1), ms(2026, 11, 30), ms(2025, 3, 3))
        val months = GridModel.build(idx, GroupBy.MONTH, today, zone)
        assertEquals(listOf("Tháng 12, 2026", "Tháng 11, 2026", "Tháng 3, 2025"), months.sections.map { it.label })
        val years = GridModel.build(idx, GroupBy.YEAR, today, zone)
        assertEquals(listOf("2026", "2025"), years.sections.map { it.label })
        assertEquals(listOf(3, 1), years.sections.map { it.count })
    }

    @Test
    fun sectionIndexOfPositionBinarySearch() {
        val dates = LongArray(1000) { ms(2026, 12, 1) - it * 86_400_000L / 2 }
        val m = GridModel.build(LibraryIndex(LongArray(1000) { it.toLong() }, dates), GroupBy.DAY, today, zone)
        for (p in listOf(0, 1, 2, 499, 999)) {
            val s = m.sectionIndexOfPosition(p)
            val sec = m.sections[s]
            assertTrue(p >= sec.start && p < sec.start + sec.count)
        }
    }
}
