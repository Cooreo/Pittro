package app.pitto.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.pitto.PittoApplication
import app.pitto.data.ClassItem
import app.pitto.data.ClassSnapshot
import app.pitto.data.PittoRepository
import app.pitto.data.PittoSettings
import app.pitto.data.SettingsRepository
import app.pitto.work.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class PittoUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val errorMessage: String? = null,
    val settings: PittoSettings = PittoSettings(),
    val classes: List<ClassItem> = emptyList(),
    val snapshot: ClassSnapshot? = null,
    val lastUpdateMillis: Long? = null,
    val lastAttemptMillis: Long? = null,
    val lastAttemptOk: Boolean? = null,
    val dataUrl: String = "",
    val now: LocalDateTime = LocalDateTime.now()
)

class PittoViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as PittoApplication).container
    private val repository: PittoRepository = container.repository
    private val settingsRepository: SettingsRepository = container.settingsRepository

    private val _state = MutableStateFlow(PittoUiState())
    val state: StateFlow<PittoUiState> = _state.asStateFlow()

    init {
        settingsRepository.settings
            .onEach { updated -> _state.update { it.copy(settings = updated) } }
            .launchIn(viewModelScope)

        settingsRepository.settings
            .map { it.classId }
            .distinctUntilChanged()
            .onEach { classId -> loadClass(classId) }
            .launchIn(viewModelScope)

        settingsRepository.settings
            .map { it.notificationsEnabled to it.reminderMinuteOfDay }
            .distinctUntilChanged()
            .onEach { (enabled, minute) ->
                if (enabled) {
                    ReminderScheduler.scheduleNext(getApplication(), minute)
                } else {
                    ReminderScheduler.cancel(getApplication())
                }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch { loadClasses() }

        viewModelScope.launch {
            while (isActive) {
                _state.update { it.copy(now = LocalDateTime.now()) }
                delay(30_000L)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { fetchClass(_state.value.settings.classId, manual = true) }
    }

    fun retry() {
        viewModelScope.launch {
            if (_state.value.classes.isEmpty()) {
                viewModelScope.launch { loadClasses() }
            }
            fetchClass(_state.value.settings.classId, manual = true)
        }
    }

    fun setClassId(classId: String) {
        viewModelScope.launch { settingsRepository.setClassId(classId) }
    }

    fun setAccent(option: AccentOption) {
        viewModelScope.launch { settingsRepository.setAccent(option.id) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun setReminderMinuteOfDay(minuteOfDay: Int) {
        viewModelScope.launch { settingsRepository.setReminderMinuteOfDay(minuteOfDay) }
    }

    private suspend fun loadClasses() {
        val cached = runCatching { repository.cachedClasses() }.getOrDefault(emptyList())
        if (cached.isNotEmpty()) {
            _state.update { it.copy(classes = cached) }
        }
        repository.fetchClasses()
            .onSuccess { classes -> _state.update { it.copy(classes = classes) } }
    }

    private suspend fun loadClass(classId: String) {
        val expectedFile = expectedFileFor(classId)
        val cached = runCatching { repository.cachedClass() }.getOrNull()
        if (cached != null && cached.file == expectedFile) {
            _state.update {
                it.copy(
                    snapshot = cached.snapshot,
                    lastUpdateMillis = cached.savedAtMillis,
                    loading = false,
                    errorMessage = null
                )
            }
        } else {
            _state.update { it.copy(snapshot = null, loading = true, errorMessage = null) }
        }
        fetchClass(classId, manual = false)
    }

    private suspend fun fetchClass(classId: String, manual: Boolean) {
        _state.update {
            it.copy(
                loading = it.snapshot == null,
                refreshing = manual && it.snapshot != null,
                dataUrl = repository.classUrl(classId, it.classes)
            )
        }
        repository.fetchClass(classId, _state.value.classes)
            .onSuccess { payload ->
                _state.update {
                    it.copy(
                        snapshot = payload.snapshot,
                        lastUpdateMillis = payload.savedAtMillis,
                        lastAttemptMillis = System.currentTimeMillis(),
                        lastAttemptOk = true,
                        loading = false,
                        refreshing = false,
                        errorMessage = null
                    )
                }
            }
            .onFailure { throwable ->
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        lastAttemptMillis = System.currentTimeMillis(),
                        lastAttemptOk = false,
                        errorMessage = PittoRepository.friendlyError(throwable)
                    )
                }
            }
    }

    /**
     * Odświeżenie przy powrocie do aplikacji – tylko gdy dane są starsze niż [maxAgeMillis],
     * żeby nie odpytywać serwera przy każdym przełączeniu okna.
     */
    fun refreshIfStale(maxAgeMillis: Long = 5 * 60 * 1000L) {
        val current = _state.value
        if (current.loading || current.refreshing) return
        val last = current.lastUpdateMillis ?: 0L
        if (System.currentTimeMillis() - last < maxAgeMillis) return
        viewModelScope.launch { fetchClass(current.settings.classId, manual = false) }
    }

    private fun expectedFileFor(classId: String): String =
        _state.value.classes.firstOrNull { it.id.equals(classId, ignoreCase = true) }?.file
            ?: "${classId.lowercase()}.json"
}
