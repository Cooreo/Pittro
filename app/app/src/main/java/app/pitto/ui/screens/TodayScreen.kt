package app.pitto.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.pitto.data.ClassSnapshot
import app.pitto.ui.PittoUiState
import app.pitto.ui.components.EmptyCard
import app.pitto.ui.components.EntryCard
import app.pitto.ui.components.ErrorState
import app.pitto.ui.components.InfoBanner
import app.pitto.ui.components.LessonRow
import app.pitto.ui.components.LoadingState
import app.pitto.ui.components.SectionHeader
import app.pitto.util.Dates
import app.pitto.util.TimedLesson
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TodayScreen(
    state: PittoUiState,
    onRefresh: () -> Unit,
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
        else -> TodayContent(
            state = state,
            snapshot = snapshot,
            onRefresh = onRefresh,
            onRetry = onRetry,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodayContent(
    state: PittoUiState,
    snapshot: ClassSnapshot,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today: LocalDate = state.now.toLocalDate()
    val nowTime: LocalTime = state.now.toLocalTime()
    val tomorrow: LocalDate = today.plusDays(1)

    val timedLessons: List<TimedLesson> = snapshot.plan.lessonsFor(today)
        .map { slot -> TimedLesson(slot = slot, hour = snapshot.plan.hourFor(slot.number)) }
    val currentLesson = timedLessons.firstOrNull { it.isCurrent(nowTime) }
    val nextLesson = timedLessons.firstOrNull { lesson ->
        lesson.start?.let { start -> start.isAfter(nowTime) } == true
    }

    val todayEntries = snapshot.entriesOn(today)
    val tomorrowEntries = snapshot.entriesOn(tomorrow)
    val overdueTasks = snapshot.overdueTasks(today)
    val upcoming = snapshot.upcomingTests(today, 7)

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Dates.dayName(today.dayOfWeek),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = Dates.formatFull(today),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (snapshot.className.isNotEmpty()) {
                            Text(
                                text = "Klasa ${snapshot.className}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Odśwież dane",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (state.errorMessage != null) {
                item {
                    PittoErrorBanner(message = state.errorMessage, onRetry = onRetry)
                }
            }

            if (snapshot.plan.isExpired(today)) {
                item {
                    InfoBanner(
                        text = "Plan wygasł ${snapshot.plan.validUntil?.let { Dates.formatFull(it) } ?: ""}. "
                            + "Dane mogą być nieaktualne.",
                        icon = Icons.Filled.Warning,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            item { SectionHeader("Lekcje na dziś") }

            if (timedLessons.isEmpty()) {
                item {
                    EmptyCard(
                        title = "Brak lekcji",
                        subtitle = "Dziś nie ma zajęć w planie.",
                        icon = Icons.Filled.DateRange
                    )
                }
            } else {
                items(items = timedLessons) { lesson ->
                    LessonRow(
                        lesson = lesson,
                        isCurrent = currentLesson != null && currentLesson.slot == lesson.slot,
                        isNext = nextLesson != null && nextLesson.slot == lesson.slot,
                        isPast = lesson.isFinished(nowTime) && !lesson.isCurrent(nowTime)
                    )
                }
            }

            item { SectionHeader("Dziś") }
            if (todayEntries.isEmpty()) {
                item { EmptyCard(title = "Nic na dziś", subtitle = "Brak wpisów z datą dzisiejszą.") }
            } else {
                items(items = todayEntries) { entry ->
                    EntryCard(entry = entry)
                }
            }

            item { SectionHeader("Jutro") }
            if (tomorrowEntries.isEmpty()) {
                item { EmptyCard(title = "Nic na jutro", subtitle = "Na razie brak wpisów na jutro.") }
            } else {
                items(items = tomorrowEntries) { entry ->
                    EntryCard(entry = entry)
                }
            }

            if (overdueTasks.isNotEmpty()) {
                item { SectionHeader("Zaległe zadania") }
                items(items = overdueTasks) { entry ->
                    EntryCard(
                        entry = entry,
                        highlighted = true,
                        dateLabel = entry.date?.let { Dates.formatFull(it) }
                    )
                }
            }

            item { SectionHeader("Najbliższe 7 dni") }
            if (upcoming.isEmpty()) {
                item {
                    EmptyCard(
                        title = "Spokojny tydzień",
                        subtitle = "Brak sprawdzianów, kartkówek i poprawek w najbliższym tygodniu."
                    )
                }
            } else {
                items(items = upcoming) { entry ->
                    EntryCard(
                        entry = entry,
                        dateLabel = entry.date?.let { Dates.relativeDayLabel(it, today) }
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    snapshot.updated?.let { updatedAt ->
                        Text(
                            text = "Dane klasy zaktualizowano ${Dates.formatFull(updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Pobrano: " + (
                            state.lastUpdateMillis?.let { Dates.formatDateTime(it) } ?: "brak udanego pobrania"
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.lastAttemptOk == false) {
                        Text(
                            text = "Ostatnia próba pobrania nie powiodła się – pokazuję dane z pamięci.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PittoErrorBanner(message: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        InfoBanner(
            text = message,
            icon = Icons.Filled.Warning,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
        TextButton(
            onClick = onRetry,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Spróbuj ponownie")
        }
    }
}
