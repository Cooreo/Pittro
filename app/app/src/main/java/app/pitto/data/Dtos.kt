package app.pitto.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Modele JSON (DTO). Wszystkie pola są opcjonalne, żeby aplikacja była odporna
 * na brakujące lub nowe pola w plikach danych.
 */

@Serializable
data class ClassListDto(
    val klasy: List<ClassItemDto?> = emptyList()
)

@Serializable
data class ClassItemDto(
    val id: String? = null,
    val nazwa: String? = null,
    val plik: String? = null
)

@Serializable
data class ClassDataDto(
    val klasa: String? = null,
    val zaktualizowano: String? = null,
    val plan: PlanDto? = null,
    val wpisy: List<EntryDto?> = emptyList()
)

@Serializable
data class PlanDto(
    @SerialName("obowiazuje_od") val validFrom: String? = null,
    @SerialName("obowiazuje_do") val validUntil: String? = null,
    val tygodnie: String? = null,
    val godziny: List<LessonHourDto?> = emptyList(),
    val lekcje: List<LessonDto?> = emptyList()
)

@Serializable
data class LessonHourDto(
    val nr: Int? = null,
    val od: String? = null,
    @SerialName("do") val to: String? = null
)

@Serializable
data class LessonDto(
    val dzien: String? = null,
    val nr: Int? = null,
    val przedmiot: String? = null,
    val sala: String? = null,
    val nauczyciel: String? = null,
    val grupa: String? = null,
    val tydzien: String? = null
)

@Serializable
data class EntryDto(
    val id: String? = null,
    val typ: String? = null,
    val przedmiot: String? = null,
    val opis: String? = null,
    val data: String? = null,
    @SerialName("lekcja_nr") val lessonNr: Int? = null,
    val wazne: Boolean? = null
)
