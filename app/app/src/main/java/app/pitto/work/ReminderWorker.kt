package app.pitto.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.pitto.PittoApplication
import app.pitto.data.EntryType
import app.pitto.notif.Notifications
import java.time.LocalDate

/**
 * Wieczorne przypomnienie o zadaniach i sprawdzianach na jutro.
 * Czyta dane z pamięci podręcznej (bez sieci), potem planuje kolejne wystąpienie.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val application = applicationContext as? PittoApplication ?: return Result.success()
        val container = application.container
        val settings = container.settingsRepository.current()

        if (!settings.notificationsEnabled) {
            ReminderScheduler.cancel(applicationContext)
            return Result.success()
        }

        val tomorrow = LocalDate.now().plusDays(1)
        val payload = runCatching { container.repository.cachedSnapshot() }.getOrNull()
        val entries = payload?.snapshot?.entriesOn(tomorrow)
            .orEmpty()
            .filter { it.type in REMINDER_TYPES }

        if (entries.isNotEmpty() && Notifications.hasPermission(applicationContext)) {
            Notifications.showReminder(applicationContext, entries, tomorrow)
        }

        ReminderScheduler.scheduleNext(applicationContext, settings.reminderMinuteOfDay)
        return Result.success()
    }

    companion object {
        private val REMINDER_TYPES = setOf(
            EntryType.ZADANIE,
            EntryType.SPRAWDZIAN,
            EntryType.KARTKOWKA,
            EntryType.POPRAWA,
            EntryType.WYDARZENIE
        )
    }
}
