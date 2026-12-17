package vn.edu.lumagallery.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Định dạng ngày tiếng Việt cố định, không phụ thuộc locale của máy (để ảnh chụp màn hình nhất quán). */
object Dates {
    private val DAY_NAMES = arrayOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

    fun dayName(date: LocalDate): String = DAY_NAMES[date.dayOfWeek.value % 7]

    fun toLocalDate(ms: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    /** "Thứ Bảy, 14 thg 12" (thêm năm nếu khác [today].year). */
    fun dayLabel(date: LocalDate, today: LocalDate): String {
        val base = "${dayName(date)}, ${date.dayOfMonth} thg ${date.monthValue}"
        return if (date.year == today.year) base else "$base, ${date.year}"
    }

    fun monthLabel(year: Int, month: Int) = "Tháng $month, $year"

    /** "14 thg 12, 2026". */
    fun shortDate(date: LocalDate) = "${date.dayOfMonth} thg ${date.monthValue}, ${date.year}"

    fun time(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
        return "%02d:%02d".format(t.hour, t.minute)
    }

    fun duration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
