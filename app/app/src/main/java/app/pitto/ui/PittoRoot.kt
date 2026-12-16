package app.pitto.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import app.pitto.ui.screens.EntriesScreen
import app.pitto.ui.screens.PlanScreen
import app.pitto.ui.screens.SettingsScreen
import app.pitto.ui.screens.TodayScreen

enum class PittoTab(val label: String, val icon: ImageVector) {
    TODAY("Dzisiaj", Icons.Filled.Home),
    PLAN("Plan", Icons.Filled.DateRange),
    ENTRIES("Wpisy", Icons.Filled.List),
    SETTINGS("Ustawienia", Icons.Filled.Settings)
}

@Composable
fun PittoRoot(
    state: PittoUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onAccentSelected: (AccentOption) -> Unit,
    onClassSelected: (String) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onReminderTimeChanged: (Int) -> Unit
) {
    var selectedTabName by rememberSaveable { mutableStateOf(PittoTab.TODAY.name) }
    val selectedTab = PittoTab.values().firstOrNull { it.name == selectedTabName } ?: PittoTab.TODAY

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                PittoTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = tab == selectedTab,
                        onClick = { selectedTabName = tab.name },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
            label = "tab",
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) { tab ->
            when (tab) {
                PittoTab.TODAY -> TodayScreen(
                    state = state,
                    onRefresh = onRefresh,
                    onRetry = onRetry
                )
                PittoTab.PLAN -> PlanScreen(state = state, onRetry = onRetry)
                PittoTab.ENTRIES -> EntriesScreen(state = state, onRetry = onRetry)
                PittoTab.SETTINGS -> SettingsScreen(
                    state = state,
                    onAccentSelected = onAccentSelected,
                    onClassSelected = onClassSelected,
                    onNotificationsChanged = onNotificationsChanged,
                    onReminderTimeChanged = onReminderTimeChanged,
                    onRefresh = onRefresh
                )
            }
        }
    }
}
