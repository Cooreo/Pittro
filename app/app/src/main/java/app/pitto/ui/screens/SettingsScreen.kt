package app.pitto.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pitto.BuildConfig
import app.pitto.data.ClassItem
import app.pitto.notif.Notifications
import app.pitto.ui.AccentOption
import app.pitto.ui.PittoUiState
import app.pitto.ui.components.InfoBanner
import app.pitto.ui.components.PittoCard
import app.pitto.ui.components.SectionHeader
import app.pitto.util.Dates
import java.time.LocalTime

@Composable
fun SettingsScreen(
    state: PittoUiState,
    onAccentSelected: (AccentOption) -> Unit,
    onClassSelected: (String) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onReminderTimeChanged: (Int) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNotificationsChanged(true)
        }
    }

    val classes: List<ClassItem> = state.classes.ifEmpty {
        listOf(ClassItem(id = state.settings.classId, name = state.settings.classId.uppercase(), file = "${state.settings.classId}.json"))
    }
    val reminderTime = LocalTime.of(
        state.settings.reminderMinuteOfDay / 60,
        state.settings.reminderMinuteOfDay % 60
    )
    val hasNotificationPermission = Notifications.hasPermission(context)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Ustawienia",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        item { SectionHeader("Klasa") }
        item {
            PittoCard {
                classes.forEach { item ->
                    ClassRow(
                        name = item.name,
                        subtitle = item.file,
                        selected = item.id.equals(state.settings.classId, ignoreCase = true),
                        onClick = { onClassSelected(item.id) }
                    )
                }
            }
        }

        item { SectionHeader("Kolor akcentu") }
        item {
            PittoCard {
                Text(
                    text = "Dynamiczny pobiera kolory z tapety (Android 12+). " +
                        "Możesz też wybrać własny kolor – zmiana działa od razu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items = AccentOption.selectable) { option ->
                    AccentSwatch(
                        option = option,
                        selected = option.id.equals(state.settings.accent, ignoreCase = true),
                        onClick = { onAccentSelected(option) }
                    )
                }
            }
        }

        item { SectionHeader("Powiadomienia") }
        item {
            PittoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wieczorne przypomnienie",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Zadania i sprawdziany na następny dzień",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !Notifications.hasPermission(context)) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onNotificationsChanged(enabled)
                            }
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    onReminderTimeChanged(hourOfDay * 60 + minute)
                                },
                                reminderTime.hour,
                                reminderTime.minute,
                                true
                            ).show()
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Godzina przypomnienia",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Domyślnie 19:00",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Dates.formatTime(reminderTime),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!hasNotificationPermission) {
                    InfoBanner(
                        text = "Zgoda na powiadomienia jest wyłączona w systemie. " +
                            "Włącz powiadomienia dla Pitto w ustawieniach Androida.",
                        icon = Icons.Filled.Info,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { SectionHeader("Dane") }
        item {
            PittoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ostatnia aktualizacja danych",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = state.lastUpdateMillis?.let { Dates.formatDateTime(it) } ?: "Nigdy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onRefresh,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Odśwież")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Źródło danych",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = state.dataUrl.ifBlank { BuildConfig.DATA_BASE_URL },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(
                    label = "Ostatnia próba pobrania",
                    value = state.lastAttemptMillis?.let { Dates.formatDateTime(it) } ?: "—"
                )
                when (state.lastAttemptOk) {
                    true -> Text(
                        text = "Pobrano poprawnie, pamięć offline zaktualizowana.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    false -> Text(
                        text = state.errorMessage ?: "Pobranie nie powiodło się.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    null -> Text(
                        text = "Aplikacja nie próbowała jeszcze pobrać danych.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                InfoRow(
                    label = "Data w pliku danych",
                    value = state.snapshot?.updated?.let { Dates.formatFull(it) } ?: "—"
                )
                if (state.snapshot == null) {
                    Text(
                        text = "Brak pobranych danych offline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Dane offline są zapisane i dostępne bez internetu.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { SectionHeader("O aplikacji") }
        item {
            PittoCard {
                InfoRow(label = "Aplikacja", value = "Pitto")
                InfoRow(
                    label = "Wersja",
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
                InfoRow(label = "Pakiet", value = BuildConfig.APPLICATION_ID)
                Text(
                    text = "Dane są publiczne (GitHub Pages). Nie zawierają ocen ani nazwisk uczniów.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ClassRow(
    name: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AccentSwatch(
    option: AccentOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = option.color ?: MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(74.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (option.isDynamic) MaterialTheme.colorScheme.surfaceContainerHighest else color,
            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null,
            modifier = Modifier.size(46.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    option.isDynamic -> Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    selected -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (color.luminance() > 0.55f) Color.Black else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = option.label.substringBefore(" ("),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
