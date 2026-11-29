package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.flagsmith.FlagsmithExperimentManager
import com.example.data.model.QuotaEntity

object ReminderNotificationHelper {

    private const val TAG = "ReminderNotifHelper"
    const val CHANNEL_ID = "lastdrop_cycle_reminders_high"
    private const val CHANNEL_NAME = "Service Cycle Expiry Reminders"
    private const val CHANNEL_DESC = "High-priority alerts before your AI service quota cycles reset"

    fun ensureChannelCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Strict A/B experiment eligibility rule:
     * - For normal-reminder (Control): Reminder triggered (or Test Alert clicked) while !quota.isMarkedUsed.
     * - For notes-reminder (Variant): Reminder triggered (or Test Alert clicked) while !quota.isMarkedUsed
     *   AND quota.userNote.isNotBlank() (user actually wrote a note).
     */
    fun isReminderExperimentEligible(variant: String, quota: QuotaEntity): Boolean {
        if (quota.isMarkedUsed) return false
        return if (variant == FlagsmithExperimentManager.VARIANT_NOTES) {
            quota.userNote.isNotBlank()
        } else {
            true
        }
    }

    /**
     * Posts a high-priority system notification to the Android status bar / notification shade
     * with "Mark Task Done" and "Dismiss" action buttons.
     */
    fun showCycleReminderNotification(
        context: Context,
        serviceName: String,
        quota: QuotaEntity,
        variant: String,
        isExperimentEligible: Boolean = isReminderExperimentEligible(variant, quota)
    ) {
        ensureChannelCreated(context)
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted; cannot post notification.")
            return
        }

        val notificationId = (2000 + quota.id.toInt())
        val isNotesVariant = variant == FlagsmithExperimentManager.VARIANT_NOTES
        val leadMins = quota.reminderLeadMinutes.coerceAtLeast(1)
        val userNote = quota.userNote.trim()

        val messageText = if (isNotesVariant) {
            "⏰ ${leadMins}m left on $serviceName (${quota.name}). Wrap up: \"${userNote.ifBlank { "your planned task" }}\""
        } else {
            "⏰ ${leadMins}m left on $serviceName (${quota.name}). Use it before it resets!"
        }

        // Tap on notification opens MainActivity
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 1: "Mark Task Done" -> records cycle_task_completed ONLY if isExperimentEligible & marks cycle done
        val markDoneIntent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_MARK_TASK_DONE
            putExtra(ReminderBroadcastReceiver.EXTRA_QUOTA_ID, quota.id)
            putExtra(ReminderBroadcastReceiver.EXTRA_SERVICE_NAME, serviceName)
            putExtra(ReminderBroadcastReceiver.EXTRA_QUOTA_NAME, quota.name)
            putExtra(ReminderBroadcastReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(ReminderBroadcastReceiver.EXTRA_IS_EXPERIMENT_ELIGIBLE, isExperimentEligible)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 2: "Dismiss" -> records reminder_dismissed ONLY if isExperimentEligible & cancels notification
        val dismissIntent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_DISMISS_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_QUOTA_ID, quota.id)
            putExtra(ReminderBroadcastReceiver.EXTRA_SERVICE_NAME, serviceName)
            putExtra(ReminderBroadcastReceiver.EXTRA_QUOTA_NAME, quota.name)
            putExtra(ReminderBroadcastReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(ReminderBroadcastReceiver.EXTRA_IS_EXPERIMENT_ELIGIBLE, isExperimentEligible)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Swipe-to-dismiss also records reminder_dismissed ONLY if isExperimentEligible
        val swipeDeletePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 3,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hourglass)
            .setContentTitle("$serviceName • ${quota.name}")
            .setContentText(messageText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messageText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .setDeleteIntent(swipeDeletePendingIntent)
            .addAction(
                R.drawable.ic_stat_hourglass,
                "Mark Task Done",
                markDonePendingIntent
            )
            .addAction(
                0,
                "Dismiss",
                dismissPendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            Log.d(
                TAG,
                "Posted system notification (id=$notificationId, variant=$variant, eligible=$isExperimentEligible): $messageText"
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException posting notification", e)
        }
    }

    /**
     * Schedules or cancels a background AlarmManager alarm for this quota so the notification
     * fires even when the app is completely closed.
     */
    fun scheduleOrCancelQuotaAlarm(
        context: Context,
        serviceName: String,
        quota: QuotaEntity,
        isServiceVisible: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_TRIGGER_SCHEDULED_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_QUOTA_ID, quota.id)
            putExtra(ReminderBroadcastReceiver.EXTRA_SERVICE_NAME, serviceName)
        }
        val requestCode = (5000 + quota.id.toInt())
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!isServiceVisible || !quota.reminderEnabled || quota.isMarkedUsed || quota.cycleDurationHours <= 0) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val leadWindowMs = quota.reminderLeadMinutes.coerceAtLeast(1) * 60_000L
        val triggerAtMs = quota.expectedEndEpochMs - leadWindowMs
        val now = System.currentTimeMillis()

        // Only schedule if the cycle hasn't ended yet and hasn't already triggered for this cycle
        if (quota.expectedEndEpochMs > now && quota.reminderTriggeredForCycleEndMs != quota.expectedEndEpochMs) {
            val effectiveTriggerMs = triggerAtMs.coerceAtLeast(now + 1500L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    effectiveTriggerMs,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    effectiveTriggerMs,
                    pendingIntent
                )
            }
            Log.d(
                TAG,
                "Scheduled background reminder alarm for $serviceName (${quota.name}) in ${(effectiveTriggerMs - now) / 1000}s"
            )
        } else {
            alarmManager.cancel(pendingIntent)
        }
    }
}
