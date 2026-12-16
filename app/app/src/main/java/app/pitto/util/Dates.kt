package app.pitto.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Polskie daty, godziny i dni tygodnia. Wszystko w jednym miejscu. */
object Dates {

    val POLISH: Locale = Locale.forLanguageTag("pl-PL")

    private val fullDate = DateTimeFormatter.ofPattern("d MMMM yyyy", POLISH)
    private val shortDate = DateTimeFormatter.ofPattern("d MMM", POLISH)
    private val longDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", POLISH)
    private val dateTime = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", POLISH)
    private val hourMinute = DateTimeFormatter.ofPattern("HH:mm", POLISH)

    fun parseDate(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        val cleaned = value.trim().take(10)
        return try {
            LocalDate.parse(cleaned)
        } catch (_: Exception) {
            val parts = cleaned.split("-", "/", ".")
            if (parts.size == 3) {
                try {
                    LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }

    fun parseTime(value: String?): LocalTime? {
        if (value.isNullOrBlank()) return null
        val cleaned = value.trim().take(5)
        return try {
            LocalTime.parse(cleaned)
        } catch (_: Exception) {
            val parts = cleaned.split(":", ".")
            if (parts.size >= 2) {
                try {
                    LocalTime.of(parts[0].trim().toInt(), parts[1].trim().toInt())
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }

    fun parseDay(value: String?): DayOfWeek? {
        val key = value?.trim()?.lowercase()?.replace(".", "") ?: return null
        return when (key) {
            "pon", "pn", "poniedzialek", "poniedziałek", "monday", "1" -> DayOfWeek.MONDAY
            "wt", "wto", "wtorek", "tuesday", "2" -> DayOfWeek.TUESDAY
            "sr", "śr", "sro", "śro", "sroda", "środa", "wednesday", "3" -> DayOfWeek.WEDNESDAY
            "czw", "cz", "czwartek", "thursday", "4" -> DayOfWeek.THURSDAY
            "pt", "pia", "piatek", "piątek", "friday", "5" -> DayOfWeek.FRIDAY
            "sob", "so", "sobota", "saturday", "6" -> DayOfWeek.SATURDAY
            "nd", "ndz", "niedz", "niedziela", "sunday", "7" -> DayOfWeek.SUNDAY
            else -> null
        }
    }

    fun formatFull(date: LocalDate): String = date.format(fullDate)

    fun formatLong(date: LocalDate): String = capitalize(date.format(longDate))

    fun formatShort(date: LocalDate): String = date.format(shortDate)

    fun formatTime(time: LocalTime): String = time.format(hourMinute)

    fun formatDateTime(millis: Long): String {
        val local = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
        return local.format(dateTime)
    }

    fun dayName(day: DayOfWeek): String = capitalize(day.getDisplayName(TextStyle.FULL, POLISH))

    fun dayShort(day: DayOfWeek): String = capitalize(day.getDisplayName(TextStyle.SHORT, POLISH)).replace(".", "")

    fun capitalize(text: String): String =
        if (text.isEmpty()) text else text[0].uppercase(POLISH) + text.substring(1)

    /** "Dzisiaj", "Jutro" albo pełna data. */
    fun relativeDayLabel(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Dzisiaj"
        today.plusDays(1) -> "Jutro"
        today.plusDays(2) -> "Pojutrze"
        else -> formatFull(date)
    }

    /** Godzina jako "08:00" albo "--:--" gdy brak danych. */
    fun timeOrDash(time: LocalTime?): String = time?.let { formatTime(it) } ?: "--:--"
}
