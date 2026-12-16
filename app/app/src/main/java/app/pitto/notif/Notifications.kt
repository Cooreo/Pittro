package app.pitto.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.pitto.MainActivity
import app.pitto.R
import app.pitto.data.Entry
import app.pitto.util.Dates
import java.time.LocalDate

object Notifications {

    const val CHANNEL_ID = "pitto_przypomnienia"
    private const val REMINDER_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Przypomnienia wieczorne",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Podsumowanie zadań i sprawdzianów na następny dzień."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showReminder(context: Context, items: List<Entry>, tomorrow: LocalDate) {
        if (items.isEmpty()) return
        if (!hasPermission(context)) return
        ensureChannel(context)

        val lines = items.take(6).joinToString("\n") { entry ->
            val description = entry.description?.let { ": $it" } ?: ""
            "• ${entry.subject}$description"
        }
        val title = "Jutro (${Dates.formatShort(tomorrow)}): ${items.size} ${reminderNoun(items.size)}"

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pitto)
            .setContentTitle(title)
            .setContentText(lines)
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(REMINDER_ID, notification)
        } catch (_: SecurityException) {
            // Brak zgody na powiadomienia – nic się nie dzieje.
        }
    }

    private fun reminderNoun(count: Int): String {
        val mod10 = count % 10
        val mod100 = count % 100
        return when {
            count == 1 -> "wpis"
            mod10 in 2..4 && mod100 !in 12..14 -> "wpisy"
            else -> "wpisów"
        }
    }
}
