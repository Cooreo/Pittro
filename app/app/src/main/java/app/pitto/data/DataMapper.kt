package app.pitto.data

import app.pitto.util.Dates

/** Zamiana JSON-a na modele domenowe. Odporne na braki i nieznane wartości. */
object DataMapper {

    val json: kotlinx.serialization.json.Json = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun parseClasses(raw: String): List<ClassItem> {
        val dto = json.decodeFromString(ClassListDto.serializer(), raw)
        val result = mutableListOf<ClassItem>()
        dto.klasy.filterNotNull().forEach { item ->
            val id = item.id?.trim().orEmpty()
            if (id.isEmpty()) return@forEach
            val name = item.nazwa?.trim().orEmpty().let { if (it.isEmpty()) id.uppercase() else it }
            val file = item.plik?.trim().orEmpty().let { if (it.isEmpty()) "$id.json" else it }
            result += ClassItem(id = id, name = name, file = file)
        }
        return result.distinctBy { it.id }
    }

    fun parseClassData(raw: String): ClassSnapshot {
        val dto = json.decodeFromString(ClassDataDto.serializer(), raw)
        val planDto = dto.plan

        val hours = planDto?.godziny.orEmpty().filterNotNull().mapNotNull { hour ->
            val number = hour.nr ?: return@mapNotNull null
            LessonHour(
                number = number,
                start = Dates.parseTime(hour.od),
                end = Dates.parseTime(hour.to)
            )
        }.distinctBy { it.number }.sortedBy { it.number }

        val lessons = planDto?.lekcje.orEmpty().filterNotNull().mapNotNull { lesson ->
            val number = lesson.nr ?: return@mapNotNull null
            val subject = lesson.przedmiot?.trim().orEmpty()
            LessonSlot(
                day = Dates.parseDay(lesson.dzien),
                rawDay = lesson.dzien,
                number = number,
                subject = if (subject.isEmpty()) "Lekcja" else subject,
                room = lesson.sala.cleanOrNull(),
                teacher = lesson.nauczyciel.cleanOrNull(),
                group = lesson.grupa.cleanOrNull(),
                week = normalizeWeek(lesson.tydzien)
            )
        }.sortedWith(compareBy({ it.day?.value ?: 8 }, { it.number }))

        val entries = dto.wpisy.filterNotNull().mapIndexedNotNull { index, entry ->
            val subject = entry.przedmiot?.trim().orEmpty()
            val description = entry.opis.cleanOrNull()
            if (subject.isEmpty() && description == null) return@mapIndexedNotNull null
            val date = Dates.parseDate(entry.data)
            val type = EntryType.fromRaw(entry.typ)
            val id = entry.id.cleanOrNull()
                ?: "${date ?: "brak-daty"}-${type.storageKey}-$index"
            Entry(
                id = id,
                type = type,
                rawType = entry.typ.cleanOrNull(),
                subject = if (subject.isEmpty()) "Wpis" else subject,
                description = description,
                date = date,
                lessonNumber = entry.lessonNr,
                important = entry.wazne ?: false
            )
        }.sortedWith(compareBy<Entry> { it.date ?: java.time.LocalDate.MAX }.thenBy { it.lessonNumber ?: 0 })

        val plan = SchoolPlan(
            validFrom = Dates.parseDate(planDto?.validFrom),
            validUntil = Dates.parseDate(planDto?.validUntil),
            weeks = planDto?.tygodnie,
            hours = hours,
            lessons = lessons
        )

        return ClassSnapshot(
            className = dto.klasa?.trim().orEmpty(),
            updated = Dates.parseDate(dto.zaktualizowano),
            plan = plan,
            entries = entries
        )
    }

    private fun normalizeWeek(value: String?): String? {
        val cleaned = value?.trim()?.uppercase() ?: return null
        return when (cleaned) {
            "A" -> "A"
            "B" -> "B"
            else -> null
        }
    }

    private fun String?.cleanOrNull(): String? {
        val cleaned = this?.trim() ?: return null
        return cleaned.ifEmpty { null }
    }
}
