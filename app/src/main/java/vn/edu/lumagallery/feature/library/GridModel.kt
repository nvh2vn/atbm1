package vn.edu.lumagallery.feature.library

import androidx.compose.runtime.Immutable
import vn.edu.lumagallery.core.util.Dates
import vn.edu.lumagallery.data.media.LibraryIndex
import java.time.LocalDate
import java.time.ZoneId

enum class GroupBy { DAY, MONTH, YEAR }

@Immutable
class GridSection(
    /** Khóa nhóm ổn định: yyyyMMdd (ngày), yyyyMM (tháng), yyyy (năm). */
    val key: Int,
    val label: String,
    /** Vị trí media đầu tiên của nhóm trong chỉ mục. */
    val start: Int,
    val count: Int,
    val year: Int,
    val month: Int,
)

/**
 * Mô hình lưới phẳng: `entries[i] >= 0` là vị trí media, `entries[i] < 0` là tiêu đề của nhóm `-(entries[i]) - 1`.
 * Dựng từ chỉ mục gọn nên rẻ với hàng chục nghìn ảnh.
 */
@Immutable
class GridModel(val sections: List<GridSection>, val entries: IntArray, val groupBy: GroupBy) {
    val entryCount: Int get() = entries.size

    fun isHeader(entryIndex: Int) = entries[entryIndex] < 0
    fun sectionOfHeader(entryIndex: Int) = -entries[entryIndex] - 1
    fun positionOf(entryIndex: Int) = entries[entryIndex]

    /** Chỉ số entry của tiêu đề nhóm [sectionIndex] (nhóm i có i tiêu đề trước nó + số ảnh của các nhóm trước). */
    fun headerEntryIndex(sectionIndex: Int): Int = sections[sectionIndex].start + sectionIndex

    /** Chỉ số nhóm chứa vị trí media [position]; -1 nếu rỗng. */
    fun sectionIndexOfPosition(position: Int): Int {
        if (sections.isEmpty()) return -1
        var lo = 0
        var hi = sections.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (sections[mid].start <= position) lo = mid else hi = mid - 1
        }
        return lo
    }

    fun entryIndexOfPosition(position: Int): Int = position + sectionIndexOfPosition(position) + 1

    companion object {
        val EMPTY = GridModel(emptyList(), IntArray(0), GroupBy.DAY)

        fun build(index: LibraryIndex, groupBy: GroupBy, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): GridModel {
            val n = index.size
            if (n == 0) return EMPTY
            val sections = ArrayList<GridSection>()
            // Số tiêu đề tối đa = n, nên cấp mảng tạm 2n rồi cắt.
            val buf = IntArray(n * 2)
            var bu = 0
            var curKey = Int.MIN_VALUE
            var secStart = 0
            var secY = 0
            var secM = 0
            var secLabel = ""
            fun closeSection(end: Int) {
                if (end > secStart) sections.add(GridSection(curKey, secLabel, secStart, end - secStart, secY, secM))
            }
            for (i in 0 until n) {
                val d = Dates.toLocalDate(index.datesMs[i], zone)
                val key = when (groupBy) {
                    GroupBy.DAY -> d.year * 10000 + d.monthValue * 100 + d.dayOfMonth
                    GroupBy.MONTH -> d.year * 100 + d.monthValue
                    GroupBy.YEAR -> d.year
                }
                if (key != curKey) {
                    closeSection(i)
                    curKey = key
                    secStart = i
                    secY = d.year
                    secM = d.monthValue
                    secLabel = when (groupBy) {
                        GroupBy.DAY -> Dates.dayLabel(d, today)
                        GroupBy.MONTH -> Dates.monthLabel(d.year, d.monthValue)
                        GroupBy.YEAR -> d.year.toString()
                    }
                    buf[bu++] = -(sections.size + 1)
                }
                buf[bu++] = i
            }
            closeSection(n)
            return GridModel(sections, buf.copyOf(bu), groupBy)
        }
    }
}
