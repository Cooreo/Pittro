package app.pitto.util

import app.pitto.data.LessonHour
import app.pitto.data.LessonSlot
import java.time.LocalTime

/** Lekcja w planie razem z godzinami dzwonków. */
data class TimedLesson(
    val slot: LessonSlot,
    val hour: LessonHour?
) {
    val start: LocalTime? get() = hour?.start
    val end: LocalTime? get() = hour?.end

    fun isCurrent(now: LocalTime): Boolean {
        val startTime = start ?: return false
        val endTime = end ?: return false
        return !now.isBefore(startTime) && now.isBefore(endTime)
    }

    fun isFinished(now: LocalTime): Boolean {
        val endTime = end ?: return false
        return !now.isBefore(endTime)
    }

    fun detailsLine(): String = listOfNotNull(
        slot.room?.let { "sala $it" },
        slot.group?.let { "gr. $it" },
        slot.teacher
    ).joinToString(" · ")
}
