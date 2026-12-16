package app.pitto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.pitto.ui.AccentOption
import app.pitto.ui.PittoRoot
import app.pitto.ui.PittoTheme
import app.pitto.ui.PittoViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PittoViewModel = viewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()

            PittoTheme(accent = AccentOption.fromId(state.settings.accent)) {
                PittoRoot(
                    state = state,
                    onRefresh = viewModel::refresh,
                    onRetry = viewModel::retry,
                    onAccentSelected = viewModel::setAccent,
                    onClassSelected = viewModel::setClassId,
                    onNotificationsChanged = viewModel::setNotificationsEnabled,
                    onReminderTimeChanged = viewModel::setReminderMinuteOfDay
                )
            }
        }
    }
}
