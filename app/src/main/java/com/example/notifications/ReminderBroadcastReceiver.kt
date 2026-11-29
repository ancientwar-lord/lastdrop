package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.data.db.AppDatabase
import com.example.data.flagsmith.FlagsmithExperimentManager
import com.example.data.model.VisibilityState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderBroadcastReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ReminderReceiver"

        const val ACTION_TRIGGER_SCHEDULED_REMINDER = "com.example.action.TRIGGER_SCHEDULED_REMINDER"
        const val ACTION_MARK_TASK_DONE = "com.example.action.MARK_TASK_DONE"
        const val ACTION_DISMISS_REMINDER = "com.example.action.DISMISS_REMINDER"

        const val EXTRA_QUOTA_ID = "extra_quota_id"
        const val EXTRA_SERVICE_NAME = "extra_service_name"
        const val EXTRA_QUOTA_NAME = "extra_quota_name"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_IS_EXPERIMENT_ELIGIBLE = "extra_is_experiment_eligible"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val dao = db.subscriptionDao()
                val flagsmithManager = FlagsmithExperimentManager(context)

                when (action) {
                    ACTION_TRIGGER_SCHEDULED_REMINDER -> {
                        val quotaId = intent.getLongExtra(EXTRA_QUOTA_ID, -1L)
                        val serviceName = intent.getStringExtra(EXTRA_SERVICE_NAME) ?: "Service"
                        val quota = dao.getAllQuotasList().firstOrNull { it.id == quotaId }

                        if (quota != null && quota.reminderEnabled && !quota.isMarkedUsed) {
                            if (quota.reminderTriggeredForCycleEndMs != quota.expectedEndEpochMs) {
                                dao.updateQuotaReminderTriggered(quota.id, quota.expectedEndEpochMs)
                                val variant = flagsmithManager.fetchFlag(
                                    FlagsmithExperimentManager.FLAG_REMINDER_TYPE
                                )
                                val isEligible = ReminderNotificationHelper.isReminderExperimentEligible(
                                    variant = variant,
                                    quota = quota
                                )
                                if (isEligible) {
                                    flagsmithManager.recordExposure(FlagsmithExperimentManager.FLAG_REMINDER_TYPE)
                                } else {
                                    Log.i(
                                        TAG,
                                        "Scheduled reminder triggered for $serviceName (${quota.name}), " +
                                            "but NOT experiment-eligible (variant=$variant, noteBlank=${quota.userNote.isBlank()}). " +
                                            "Showing notification without recording \$flag_exposure."
                                    )
                                }
                                ReminderNotificationHelper.showCycleReminderNotification(
                                    context = context,
                                    serviceName = serviceName,
                                    quota = quota,
                                    variant = variant,
                                    isExperimentEligible = isEligible
                                )
                            }
                        }
                    }

                    ACTION_MARK_TASK_DONE -> {
                        val quotaId = intent.getLongExtra(EXTRA_QUOTA_ID, -1L)
                        val serviceName = intent.getStringExtra(EXTRA_SERVICE_NAME) ?: "Service"
                        val quotaName = intent.getStringExtra(EXTRA_QUOTA_NAME) ?: "Quota"
                        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
                        val isEligible = intent.getBooleanExtra(EXTRA_IS_EXPERIMENT_ELIGIBLE, false)

                        if (notificationId != -1) {
                            NotificationManagerCompat.from(context).cancel(notificationId)
                        }
                        if (quotaId != -1L) {
                            dao.updateQuotaMarkedUsed(quotaId, true)
                        }

                        if (isEligible) {
                            flagsmithManager.trackEvent(
                                eventName = FlagsmithExperimentManager.EVENT_TASK_COMPLETED,
                                properties = mapOf(
                                    "service" to serviceName,
                                    "quota" to quotaName
                                )
                            )
                            flagsmithManager.flushEvents()
                            Log.d(TAG, "Eligible 'Mark Task Done' tracked cycle_task_completed for $serviceName ($quotaName)")
                        } else {
                            Log.i(
                                TAG,
                                "'Mark Task Done' clicked for non-eligible reminder ($serviceName • $quotaName); " +
                                    "marked done locally without sending cycle_task_completed."
                            )
                        }
                    }

                    ACTION_DISMISS_REMINDER -> {
                        val serviceName = intent.getStringExtra(EXTRA_SERVICE_NAME) ?: "Service"
                        val quotaName = intent.getStringExtra(EXTRA_QUOTA_NAME) ?: "Quota"
                        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
                        val isEligible = intent.getBooleanExtra(EXTRA_IS_EXPERIMENT_ELIGIBLE, false)

                        if (notificationId != -1) {
                            NotificationManagerCompat.from(context).cancel(notificationId)
                        }

                        if (isEligible) {
                            flagsmithManager.trackEvent(
                                eventName = FlagsmithExperimentManager.EVENT_REMINDER_DISMISSED,
                                properties = mapOf(
                                    "service" to serviceName,
                                    "quota" to quotaName
                                )
                            )
                            flagsmithManager.flushEvents()
                            Log.d(TAG, "Eligible 'Dismiss' tracked reminder_dismissed for $serviceName ($quotaName)")
                        } else {
                            Log.i(
                                TAG,
                                "'Dismiss' clicked for non-eligible reminder ($serviceName • $quotaName); " +
                                    "dismissed locally without sending reminder_dismissed."
                            )
                        }
                    }

                    Intent.ACTION_BOOT_COMPLETED -> {
                        val services = dao.getAllServices().first().associateBy { it.id }
                        val quotas = dao.getAllQuotasList()
                        quotas.forEach { q ->
                            val svc = services[q.serviceId]
                            if (svc != null) {
                                ReminderNotificationHelper.scheduleOrCancelQuotaAlarm(
                                    context = context,
                                    serviceName = svc.name,
                                    quota = q,
                                    isServiceVisible = svc.visibility == VisibilityState.SHOW
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in ReminderBroadcastReceiver ($action)", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
