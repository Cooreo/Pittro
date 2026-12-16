package app.pitto.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.WeekFields

/** Lista klas dostępna w pliku klasy.json. */
data class ClassItem(
    val id: String,
    val name: String,
    val file: String
)

/** Typ wpisu. Nieznany typ z JSON-a trafia do [INNE] i nigdy nie wysypuje aplikacji. */
enum class EntryType(val storageKey: String) {
    ZADANIE("zadanie"),
    KARTKOWKA("kartkowka"),
    SPRAWDZIAN("sprawdzian"),
    POPRAWA("poprawa"),
    ODPYTYWANIE("odpytywanie"),
    WYDARZENIE("wydarzenie"),
    ZMIANA("zmiana"),
    INNE("inne");

    companion object {
        fun fromRaw(raw: String?): EntryType {
            val key = normalize(raw) ?: return INNE
            values().firstOrNull { it.storageKey == key }?.let { return it }
            return when (key) {
                "kartkowka", "kartkoweczka" -> KARTKOWKA
                "sprawdzian", "test" -> SPRAWDZIAN
                "zadanie", "praca domowa", "praca_domowa", "zadanie domowe" -> ZADANIE
                "poprawa", "poprawka" -> POPRAWA
                "odpytywanie", "odpytanie", "moze odpytywac", "moze_odpytac" -> ODPYTYWANIE
                "wydarzenie", "event", "wycieczka" -> WYDARZENIE
                "zmiana", "zmiana planu", "zastępstwo", "zastepstwo" -> ZMIANA
                else -> INNE
            }
        }

        private fun normalize(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            return raw.trim()
                .lowercase()
                .replace('ó', 'o')
                .replace('ł', 'l')
                .replace('ą', 'a')
                .replace('ę', 'e')
                .replace('ś', 's')
                .replace('ź', 'z')
                .replace('ż', 'z')
                .replace('ć', 'c')
                .replace('ń', 'n')
        }
    }
}

/** Godzina dzwonka (numer lekcji + godzina rozpoczęcia i zakończenia). */
data class LessonHour(
    val number: Int,
    val start: LocalTime?,
    val end: LocalTime?
)

/** Pojedyncza lekcja w planie. */
data class LessonSlot(
    val day: DayOfWeek?,
    val rawDay: String?,
    val number: Int,
    val subject: String,
    val room: String?,
    val teacher: String?,
    val group: String?,
    val week: String?
)

/** Plan lekcji całej klasy. */
data class SchoolPlan(
    val validFrom: LocalDate?,
    val validUntil: LocalDate?,
    val weeks: String?,
    val hours: List<LessonHour>,
    val lessons: List<LessonSlot>
) {
    fun hourFor(number: Int): LessonHour? = hours.firstOrNull { it.number == number }

    /** "A" albo "B" jeśli plan ma tygodnie A/B, inaczej null. */
    fun weekTypeFor(date: LocalDate): String? {
        val mode = weeks?.trim()?.lowercase() ?: return null
        val usesWeeks = mode.contains("ab") || mode.contains("a/b") || mode == "a" || mode == "b"
        if (!usesWeeks) return null
        val weekNumber = date.get(WeekFields.ISO.weekOfWeekBasedYear())
        return if (weekNumber % 2 == 0) "B" else "A"
    }

    fun lessonsFor(date: LocalDate): List<LessonSlot> {
        val weekType = weekTypeFor(date)
        return lessons
            .filter { slot ->
                slot.day == date.dayOfWeek &&
                    (slot.week.isNullOrBlank() || weekType == null || slot.week.equals(weekType, ignoreCase = true))
            }
            .sortedBy { it.number }
    }

    fun isExpired(today: LocalDate): Boolean {
        val until = validUntil ?: return false
        return today.isAfter(until)
    }

    fun hasLessons(): Boolean = lessons.isNotEmpty()
}

/** Wpis w dzienniku (zadanie, kartkówka, sprawdzian itd.). */
data class Entry(
    val id: String,
    val type: EntryType,
    val rawType: String?,
    val subject: String,
    val description: String?,
    val date: LocalDate?,
    val lessonNumber: Int?,
    val important: Boolean
)

/** Spójny zestaw danych jednej klasy. */
data class ClassSnapshot(
    val className: String,
    val updated: LocalDate?,
    val plan: SchoolPlan,
    val entries: List<Entry>
) {
    fun entriesOn(date: LocalDate): List<Entry> =
        entries.filter { it.date == date }.sortedBy { it.lessonNumber ?: Int.MAX_VALUE }

    fun entriesBetween(from: LocalDate, to: LocalDate): List<Entry> =
        entries.filter { entry -> entry.date?.let { !it.isBefore(from) && !it.isAfter(to) } == true }
            .sortedBy { it.date }

    fun upcomingTests(from: LocalDate, days: Long): List<Entry> {
        val to = from.plusDays(days)
        return entries.filter { entry ->
            val date = entry.date
            entry.type in TEST_TYPES && date != null && !date.isBefore(from) && !date.isAfter(to)
        }.sortedBy { it.date }
    }

    fun overdueTasks(today: LocalDate): List<Entry> = entries
        .filter { entry -> entry.type == EntryType.ZADANIE && entry.date?.let { it.isBefore(today) } == true }
        .sortedBy { it.date }

    companion object {
        val TEST_TYPES = setOf(EntryType.SPRAWDZIAN, EntryType.KARTKOWKA, EntryType.POPRAWA)
    }
}

/** Wynik pobrania danych klasy (dane + moment zapisania). */
data class ClassPayload(
    val snapshot: ClassSnapshot,
    val savedAtMillis: Long,
    val file: String
)
