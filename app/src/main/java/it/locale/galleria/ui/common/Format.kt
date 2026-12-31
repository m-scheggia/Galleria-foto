package it.locale.galleria.ui.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Format {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val locale: Locale get() = Locale.getDefault()

    private val dayFmt by lazy { DateTimeFormatter.ofPattern("EEE d MMM", locale) }
    private val dayYearFmt by lazy { DateTimeFormatter.ofPattern("EEE d MMM yyyy", locale) }
    private val monthFmt by lazy { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    private val monthShortFmt by lazy { DateTimeFormatter.ofPattern("MMM yyyy", locale) }
    private val fullFmt by lazy { DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale) }
    private val timeFmt by lazy { DateTimeFormatter.ofPattern("HH:mm", locale) }

    fun localDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun dayHeader(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Oggi"
        today.minusDays(1) -> "Ieri"
        else -> (if (date.year == today.year) dayFmt else dayYearFmt).format(date).cap()
    }

    fun monthHeader(date: LocalDate): String = monthFmt.format(date).cap()

    fun monthShort(millis: Long): String = monthShortFmt.format(localDate(millis)).cap()

    fun fullDate(millis: Long): String = fullFmt.format(localDate(millis)).cap()

    fun time(millis: Long): String =
        timeFmt.format(Instant.ofEpochMilli(millis).atZone(zone))

    fun duration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    fun size(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var v = bytes / 1024.0
        var i = 0
        while (v >= 1024 && i < units.lastIndex) {
            v /= 1024
            i++
        }
        return String.format(locale, if (v >= 100) "%.0f %s" else "%.1f %s", v, units[i])
    }

    fun count(n: Int, one: String, many: String): String =
        "%,d".format(locale, n) + " " + if (n == 1) one else many

    private fun String.cap() = replaceFirstChar { it.titlecase(locale) }
}
