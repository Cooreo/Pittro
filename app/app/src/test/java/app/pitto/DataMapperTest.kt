package app.pitto

import app.pitto.data.DataMapper
import app.pitto.data.EntryType
import app.pitto.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class DataMapperTest {

    private val classesJson = """
        {
          "klasy": [
            { "id": "1te", "nazwa": "1TE", "plik": "1te.json" },
            { "id": "2ti", "nazwa": "2TI" }
          ]
        }
    """.trimIndent()

    private val classJson = """
        {
          "klasa": "1TE",
          "zaktualizowano": "2026-12-16",
          "plan": {
            "obowiazuje_od": "2026-09-01",
            "obowiazuje_do": "2027-01-31",
            "tygodnie": "staly",
            "godziny": [
              { "nr": 1, "od": "08:00", "do": "08:45" },
              { "nr": 2, "od": "08:55", "do": "09:40" }
            ],
            "lekcje": [
              { "dzien": "sr", "nr": 1, "przedmiot": "Matematyka", "sala": "12",
                "nauczyciel": null, "grupa": null, "tydzien": null },
              { "dzien": "sr", "nr": 2, "przedmiot": "Fizyka", "sala": "9",
                "nauczyciel": null, "grupa": null, "tydzien": null },
              { "dzien": "pon", "nr": 1, "przedmiot": "Język polski", "sala": "24",
                "nauczyciel": null, "grupa": null, "tydzien": null }
            ]
          },
          "wpisy": [
            { "id": "a", "typ": "kartkowka", "przedmiot": "Fizyka", "opis": "Dynamika",
              "data": "2026-12-18", "lekcja_nr": 2, "wazne": false },
            { "id": "b", "typ": "zadanie", "przedmiot": "Matematyka", "opis": "Zadania",
              "data": "2026-12-15", "lekcja_nr": null, "wazne": false },
            { "id": "c", "typ": "nieznany_typ", "przedmiot": "Historia", "opis": null,
              "data": "2026-12-17", "lekcja_nr": null, "wazne": true },
            { "id": "d", "typ": "sprawdzian", "przedmiot": "Fizyka", "opis": "Kinematyka",
              "data": "2026-12-30", "lekcja_nr": 1, "wazne": true }
          ]
        }
    """.trimIndent()

    private val weekAbJson = """
        {
          "klasa": "1TE",
          "plan": {
            "tygodnie": "AB",
            "godziny": [ { "nr": 1, "od": "08:00", "do": "08:45" } ],
            "lekcje": [
              { "dzien": "sr", "nr": 1, "przedmiot": "Tydzień A", "sala": "1", "tydzien": "A" },
              { "dzien": "sr", "nr": 1, "przedmiot": "Tydzień B", "sala": "2", "tydzien": "B" },
              { "dzien": "sr", "nr": 2, "przedmiot": "Zawsze", "sala": "3", "tydzien": null }
            ]
          },
          "wpisy": []
        }
    """.trimIndent()

    @Test
    fun parsesClassList() {
        val classes = DataMapper.parseClasses(classesJson)
        assertEquals(2, classes.size)
        assertEquals("1te", classes[0].id)
        assertEquals("1TE", classes[0].name)
        assertEquals("1te.json", classes[0].file)
        // brak pola "plik" → nazwa pliku z id
        assertEquals("2ti.json", classes[1].file)
    }

    @Test
    fun parsesClassData() {
        val snapshot = DataMapper.parseClassData(classJson)
        assertEquals("1TE", snapshot.className)
        assertEquals(LocalDate.of(2026, 12, 16), snapshot.updated)
        assertEquals(2, snapshot.plan.hours.size)
        assertEquals(3, snapshot.plan.lessons.size)
        assertEquals(4, snapshot.entries.size)
        assertFalse(snapshot.plan.isExpired(LocalDate.of(2026, 12, 16)))
        assertTrue(snapshot.plan.isExpired(LocalDate.of(2027, 2, 1)))
    }

    @Test
    fun lessonsForWednesdayAreSortedByNumber() {
        val snapshot = DataMapper.parseClassData(classJson)
        val lessons = snapshot.plan.lessonsFor(LocalDate.of(2026, 12, 16)) // środa
        assertEquals(2, lessons.size)
        assertEquals("Matematyka", lessons[0].subject)
        assertEquals("Fizyka", lessons[1].subject)
        assertEquals(1, lessons[0].number)
        assertEquals("08:00", Dates.formatTime(snapshot.plan.hourFor(1)?.start!!))
        assertEquals("08:45", Dates.formatTime(snapshot.plan.hourFor(1)?.end!!))
    }

    @Test
    fun lessonsForMonday() {
        val snapshot = DataMapper.parseClassData(classJson)
        val lessons = snapshot.plan.lessonsFor(LocalDate.of(2026, 12, 21)) // poniedziałek
        assertEquals(1, lessons.size)
        assertEquals(DayOfWeek.MONDAY, lessons[0].day)
        assertEquals("Język polski", lessons[0].subject)
    }

    @Test
    fun entriesAreMappedAndFiltered() {
        val snapshot = DataMapper.parseClassData(classJson)
        val today = LocalDate.of(2026, 12, 16)

        val todayEntries = snapshot.entriesOn(today)
        assertTrue(todayEntries.isEmpty())

        val tomorrow = snapshot.entriesOn(today.plusDays(1))
        assertEquals(1, tomorrow.size)
        assertEquals(EntryType.INNE, tomorrow[0].type) // nieznany typ nie wywala aplikacji
        assertTrue(tomorrow[0].important)

        val overdue = snapshot.overdueTasks(today)
        assertEquals(1, overdue.size)
        assertEquals(EntryType.ZADANIE, overdue[0].type)

        val upcoming = snapshot.upcomingTests(today, 7)
        assertEquals(1, upcoming.size)
        assertEquals(EntryType.KARTKOWKA, upcoming[0].type)
        assertEquals(LocalDate.of(2026, 12, 18), upcoming[0].date)
    }

    @Test
    fun weekTypesAreResolved() {
        val snapshot = DataMapper.parseClassData(weekAbJson)
        assertEquals("A", snapshot.plan.weekTypeFor(LocalDate.of(2026, 12, 16))) // tydzień 51
        assertEquals("B", snapshot.plan.weekTypeFor(LocalDate.of(2026, 12, 23))) // tydzień 52

        val weekA = snapshot.plan.lessonsFor(LocalDate.of(2026, 12, 16))
        assertEquals(2, weekA.size)
        assertEquals("Tydzień A", weekA[0].subject)
        assertEquals("Zawsze", weekA[1].subject)

        val weekB = snapshot.plan.lessonsFor(LocalDate.of(2026, 12, 23))
        assertEquals(2, weekB.size)
        assertEquals("Tydzień B", weekB[0].subject)
    }

    @Test
    fun weekTypeIsNullForFixedPlan() {
        val snapshot = DataMapper.parseClassData(classJson)
        assertNull(snapshot.plan.weekTypeFor(LocalDate.of(2026, 12, 16)))
    }

    @Test
    fun handlesMissingAndUnknownFields() {
        val minimal = """
            {
              "klasa": "1TE",
              "nowe_pole": "ignorowane",
              "plan": { "lekcje": [ { "dzien": "wt", "nr": 3, "przedmiot": "Chemia" } ] },
              "wpisy": [ null, { "typ": "zadanie", "przedmiot": "Chemia", "data": "2026-12-19", "extra": 1 } ]
            }
        """.trimIndent()
        val snapshot = DataMapper.parseClassData(minimal)
        assertEquals("1TE", snapshot.className)
        assertNull(snapshot.updated)
        assertEquals(1, snapshot.plan.lessons.size)
        assertEquals(1, snapshot.entries.size)
        assertEquals(EntryType.ZADANIE, snapshot.entries[0].type)
        assertTrue(snapshot.plan.hours.isEmpty())
        assertFalse(snapshot.plan.isExpired(LocalDate.of(2030, 1, 1)))
    }

    @Test
    fun emptyDocumentDoesNotCrash() {
        val snapshot = DataMapper.parseClassData("{}")
        assertEquals("", snapshot.className)
        assertTrue(snapshot.entries.isEmpty())
        assertTrue(snapshot.plan.lessons.isEmpty())
        assertTrue(snapshot.plan.lessonsFor(LocalDate.of(2026, 12, 16)).isEmpty())
    }

    @Test
    fun entryTypeNormalization() {
        assertEquals(EntryType.KARTKOWKA, EntryType.fromRaw("kartkowka"))
        assertEquals(EntryType.KARTKOWKA, EntryType.fromRaw("Kartkówka"))
        assertEquals(EntryType.SPRAWDZIAN, EntryType.fromRaw(" sprawdzian "))
        assertEquals(EntryType.INNE, EntryType.fromRaw("cokolwiek"))
        assertEquals(EntryType.INNE, EntryType.fromRaw(null))
    }

    @Test
    fun dateParsingIsForgiving() {
        assertEquals(LocalDate.of(2026, 12, 16), Dates.parseDate("2026-12-16"))
        assertEquals(LocalDate.of(2026, 12, 16), Dates.parseDate("2026-12-16T08:00:00"))
        assertNull(Dates.parseDate(null))
        assertNull(Dates.parseDate(""))
        assertNull(Dates.parseDate("nie-data"))
    }
}
