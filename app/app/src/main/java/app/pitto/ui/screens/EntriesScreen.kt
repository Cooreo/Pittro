package app.pitto.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.pitto.data.ClassSnapshot
import app.pitto.data.Entry
import app.pitto.data.EntryType
import app.pitto.ui.PittoUiState
import app.pitto.ui.components.EmptyCard
import app.pitto.ui.components.EntryCard
import app.pitto.ui.components.ErrorState
import app.pitto.ui.components.LoadingState
import app.pitto.ui.components.SectionHeader
import app.pitto.ui.label
import app.pitto.util.Dates
import java.time.LocalDate

private const val FILTER_ALL = "all"

@Composable
fun EntriesScreen(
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
        else -> EntriesContent(state = state, snapshot = snapshot, modifier = modifier)
    }
}

@Composable
private fun EntriesContent(
    state: PittoUiState,
    snapshot: ClassSnapshot,
    modifier: Modifier = Modifier
) {
    val today: LocalDate = state.now.toLocalDate()
    var selectedFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var showPast by rememberSaveable { mutableStateOf(false) }

    val typesInData = snapshot.entries.map { it.type }.distinct()
    val filters = listOf(EntryType.ZADANIE, EntryType.KARTKOWKA, EntryType.SPRAWDZIAN, EntryType.POPRAWA,
        EntryType.ODPYTYWANIE, EntryType.WYDARZENIE, EntryType.ZMIANA, EntryType.INNE)
        .filter { type -> type != EntryType.INNE || typesInData.contains(EntryType.INNE) }

    val matching = snapshot.entries.filter { entry ->
        entry.date != null && (selectedFilter == FILTER_ALL || entry.type.storageKey == selectedFilter)
    }
    val upcoming = matching
        .filter { entry -> entry.date?.let { !it.isBefore(today) } == true }
        .sortedWith(compareBy<Entry> { it.date ?: LocalDate.MAX }.thenBy { it.lessonNumber ?: 0 })
    val archived = matching
        .filter { entry -> entry.date?.let { it.isBefore(today) } == true }
        .sortedWith(compareByDescending<Entry> { it.date })

    val pastCount = snapshot.entries.count { entry ->
        entry.date?.let { it.isBefore(today) } == true
    }
    val visibleCount = upcoming.size + if (showPast) archived.size else 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    text = "Wpisy",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildList {
                        add("${snapshot.entries.size} ${entriesCountLabel(snapshot.entries.size)} w danych")
                        if (pastCount > 0) add("$pastCount ${archivedCountLabel(pastCount)}")
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFilter == FILTER_ALL,
                        onClick = { selectedFilter = FILTER_ALL },
                        label = { Text("Wszystkie") },
                        colors = FilterChipDefaults.filterChipColors()
                    )
                }
                items(items = filters) { type ->
                    FilterChip(
                        selected = selectedFilter == type.storageKey,
                        onClick = { selectedFilter = type.storageKey },
                        label = { Text(type.label()) },
                        colors = FilterChipDefaults.filterChipColors()
                    )
                }
            }
        }

        if (pastCount > 0) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pokaż archiwalne",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = showPast, onCheckedChange = { showPast = it })
                }
            }
        }

        item {
            SectionHeader(
                text = if (selectedFilter == FILTER_ALL) {
                    "Nadchodzące wpisy"
                } else {
                    EntryType.fromRaw(selectedFilter).label()
                }
            )
        }

        if (visibleCount == 0) {
            item {
                EmptyCard(
                    title = "Brak wpisów",
                    subtitle = "Nie ma wpisów spełniających wybrane kryteria."
                )
            }
        }

        items(items = upcoming) { entry ->
            EntryCard(
                entry = entry,
                dateLabel = entry.date?.let { date -> Dates.relativeDayLabel(date, today) }
            )
        }

        if (showPast && archived.isNotEmpty()) {
            item { SectionHeader("Archiwalne") }
            items(items = archived) { entry ->
                EntryCard(
                    entry = entry,
                    dateLabel = entry.date?.let { date -> Dates.formatFull(date) }
                )
            }
        }
    }
}

private fun archivedCountLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        count == 1 -> "archiwalny"
        mod10 in 2..4 && mod100 !in 12..14 -> "archiwalne"
        else -> "archiwalnych"
    }
}

private fun entriesCountLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        count == 1 -> "wpis"
        mod10 in 2..4 && mod100 !in 12..14 -> "wpisy"
        else -> "wpisów"
    }
}
