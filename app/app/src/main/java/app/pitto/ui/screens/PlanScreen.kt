package app.pitto.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pitto.data.ClassSnapshot
import app.pitto.data.SchoolPlan
import app.pitto.ui.PittoUiState
import app.pitto.ui.components.EmptyCard
import app.pitto.ui.components.ErrorState
import app.pitto.ui.components.InfoBanner
import app.pitto.ui.components.LessonRow
import app.pitto.ui.components.LoadingState
import app.pitto.ui.components.SectionHeader
import app.pitto.util.Dates
import app.pitto.util.TimedLesson
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun PlanScreen(
    state: PittoUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    when {
        snapshot == null && state.loading -> LoadingState(modifier = modifier)
        snapshot == null -> ErrorState(
            message = state.errorMessage ?: "Brak danych do wyświetlenia.",
            onRetry = onRetry,
            modifier = modifier
        )
        else -> PlanContent(state = state, snapshot = snapshot, modifier = modifier)
    }
}

@Composable
private fun PlanContent(
    state: PittoUiState,
    snapshot: ClassSnapshot,
    modifier: Modifier = Modifier
) {
    val today: LocalDate = state.now.toLocalDate()
    val days: List<DayOfWeek> = remember(snapshot) { planDays(snapshot.plan) }
    var selectedDayValue by rememberSaveable { mutableStateOf(today.dayOfWeek.value) }

    val selectedDay = days.firstOrNull { it.value == selectedDayValue } ?: days.firstOrNull() ?: today.dayOfWeek
    val lessons = snapshot.plan.lessonsFor(selectedDate(today, days, selectedDay))
    val weekType = snapshot.plan.weekTypeFor(selectedDate(today, days, selectedDay))

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = "Plan lekcji",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = buildList {
                    if (snapshot.className.isNotEmpty()) add("Klasa ${snapshot.className}")
                    weekType?.let { add("tydzień $it") }
                }.joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (snapshot.plan.isExpired(today)) {
            item {
                InfoBanner(
                    text = "Plan wygasł ${snapshot.plan.validUntil?.let { Dates.formatFull(it) } ?: ""}. "
                        + "Poproś o aktualny plan.",
                    icon = Icons.Filled.Warning,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        if (days.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEach { day ->
                        DayPill(
                            day = day,
                            isSelected = day == selectedDay,
                            isToday = day == today.dayOfWeek,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedDayValue = day.value }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                text = if (lessons.isEmpty()) {
                    Dates.dayName(selectedDay)
                } else {
                    "${Dates.dayName(selectedDay)} · ${lessons.size} " + lessonsCountLabel(lessons.size)
                }
            )
        }

        if (!snapshot.plan.hasLessons()) {
            item {
                EmptyCard(
                    title = "Brak planu",
                    subtitle = "W pliku danych nie ma jeszcze lekcji dla tej klasy.",
                    icon = Icons.Filled.DateRange
                )
            }
        } else if (lessons.isEmpty()) {
            item {
                EmptyCard(
                    title = "Brak lekcji",
                    subtitle = "W tym dniu nie ma zaplanowanych zajęć."
                )
            }
        } else {
            items(items = lessons) { slot ->
                val lesson = TimedLesson(slot = slot, hour = snapshot.plan.hourFor(slot.number))
                val isToday = selectedDay == today.dayOfWeek
                LessonRow(
                    lesson = lesson,
                    isCurrent = isToday && lesson.isCurrent(state.now.toLocalTime()),
                    isNext = isToday && lesson.start?.let { it.isAfter(state.now.toLocalTime()) } == true,
                    isPast = isToday && lesson.isFinished(state.now.toLocalTime()) &&
                        !lesson.isCurrent(state.now.toLocalTime())
                )
            }
        }

        item {
            val validity = buildList {
                snapshot.plan.validFrom?.let { add("od ${Dates.formatFull(it)}") }
                snapshot.plan.validUntil?.let { add("do ${Dates.formatFull(it)}") }
            }.joinToString(" ")
            if (validity.isNotEmpty()) {
                Text(
                    text = "Plan obowiązuje $validity",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}

private fun planDays(plan: SchoolPlan): List<DayOfWeek> {
    val present = plan.lessons.mapNotNull { it.day }.distinct().sortedBy { it.value }
    if (present.isEmpty()) {
        return listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )
    }
    return present
}

/** Data odpowiadająca wybranemu dniowi tygodnia w bieżącym tygodniu. */
private fun selectedDate(today: LocalDate, days: List<DayOfWeek>, day: DayOfWeek): LocalDate {
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return monday.plusDays((day.value - 1).toLong())
}

private fun lessonsCountLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        count == 1 -> "lekcja"
        mod10 in 2..4 && mod100 !in 12..14 -> "lekcje"
        else -> "lekcji"
    }
}

@Composable
private fun DayPill(
    day: DayOfWeek,
    isSelected: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else if (isToday) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val content = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary
    } else if (isToday) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = container,
        contentColor = content,
        border = if (isToday && !isSelected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = Dates.dayShort(day).take(3),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = content
            )
            if (isToday) {
                Text(
                    text = "dziś",
                    style = MaterialTheme.typography.labelSmall,
                    color = content.copy(alpha = 0.8f)
                )
            }
        }
    }
}
