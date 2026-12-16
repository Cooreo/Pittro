package app.pitto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

            // Powrót do aplikacji z tła = sprawdzenie, czy dane nie są przestarzałe.
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, viewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshIfStale()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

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
