package app.pitto.work

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Planuje jedno przypomnienie (następne wystąpienie wybranej godziny).
 * Worker po wykonaniu planuje kolejne – jeden łańcuch, jeden wpis w WorkManagerze.
 */
object ReminderScheduler {

    const val WORK_NAME = "pitto_reminder_daily"

    fun scheduleNext(context: Context, minuteOfDay: Int) {
        val sanitized = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(sanitized / 60, sanitized % 60)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val delayMillis = Duration.between(now, target).toMillis().coerceAtLeast(0L)

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
