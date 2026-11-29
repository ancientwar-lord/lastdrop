package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.flagsmith.FlagsmithExperimentManager
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaEntity
import com.example.data.model.VisibilityState
import com.example.data.repository.SubscriptionRepository
import com.example.notifications.ReminderNotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = SubscriptionRepository(db.subscriptionDao())
    private val flagsmithManager = FlagsmithExperimentManager(application)

    private val _currentTimeMs = MutableStateFlow(System.currentTimeMillis())

    val experimentUserId: StateFlow<String> = flagsmithManager.userId
    val experimentVariant: StateFlow<String> = flagsmithManager.variant

    val providerHierarchy: StateFlow<List<ProviderWithPlans>> = combine(
        _currentTimeMs,
        repository.allProviders,
        repository.allPlans,
        repository.allServices,
        repository.allQuotas
    ) { now, _, _, _, _ ->
        repository.getFullHierarchyStream(now).first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        ReminderNotificationHelper.ensureChannelCreated(application)

        viewModelScope.launch {
            val existingProviders = repository.allProviders.first()
            if (existingProviders.isEmpty()) {
                repository.seedInitialDataIfEmpty()
            }
            repository.autoResetExpiredQuotas(System.currentTimeMillis())
            syncAllScheduledAlarms()
        }

        viewModelScope.launch {
            var counter = 0
            while (true) {
                val now = System.currentTimeMillis()
                _currentTimeMs.value = now
                counter++
                if (counter % 2 == 0) {
                    repository.autoResetExpiredQuotas(now)
                    checkDueCycleReminders()
                }
                if (counter % 10 == 0) {
                    syncAllScheduledAlarms()
                }
                delay(1000L)
            }
        }
    }

    private fun syncAllScheduledAlarms() {
        val app = getApplication<Application>()
        val currentHierarchy = providerHierarchy.value
        for (provider in currentHierarchy) {
            for (plan in provider.plans) {
                for (serviceWithQuotas in plan.services) {
                    val isVisible = serviceWithQuotas.service.visibility == VisibilityState.SHOW
                    for (quotaDetail in serviceWithQuotas.quotas) {
                        ReminderNotificationHelper.scheduleOrCancelQuotaAlarm(
                            context = app,
                            serviceName = serviceWithQuotas.service.name,
                            quota = quotaDetail.quota,
                            isServiceVisible = isVisible
                        )
                    }
                }
            }
        }
    }

    /**
     * Strict A/B experiment eligibility rule:
     * - For normal-reminder (Control): The 30-min reminder actually triggered (or "Test Alert" was clicked)
     *   while the task was not yet marked done (!quota.isMarkedUsed).
     * - For notes-reminder (Variant): The 30-min reminder actually triggered (or "Test Alert" was clicked)
     *   while !quota.isMarkedUsed AND quota.userNote.isNotBlank() (the user actually wrote a note).
     *   If the note is empty, the reminder is still shown, but NO $flag_exposure, cycle_task_completed,
     *   or reminder_dismissed events are recorded.
     */
    fun isReminderExperimentEligible(variant: String, quota: QuotaEntity): Boolean {
        return ReminderNotificationHelper.isReminderExperimentEligible(variant, quota)
    }

    private suspend fun checkDueCycleReminders() {
        val app = getApplication<Application>()
        val currentHierarchy = providerHierarchy.value

        for (provider in currentHierarchy) {
            for (plan in provider.plans) {
                for (serviceWithQuotas in plan.services) {
                    if (serviceWithQuotas.service.visibility != VisibilityState.SHOW) continue
                    for (quotaDetail in serviceWithQuotas.quotas) {
                        val q = quotaDetail.quota
                        val leadWindowMs = q.reminderLeadMinutes.coerceAtLeast(1) * 60 * 1000L
                        if (
                            q.reminderEnabled &&
                            !quotaDetail.isMarkedUsed &&
                            quotaDetail.millisRemaining in 1..leadWindowMs &&
                            q.reminderTriggeredForCycleEndMs != q.expectedEndEpochMs
                        ) {
                            repository.updateQuotaReminderTriggered(q.id, q.expectedEndEpochMs)
                            val evaluatedVariant = flagsmithManager.fetchFlag(
                                FlagsmithExperimentManager.FLAG_REMINDER_TYPE
                            )
                            val isEligible = isReminderExperimentEligible(evaluatedVariant, q)
                            if (isEligible) {
                                flagsmithManager.recordExposure(FlagsmithExperimentManager.FLAG_REMINDER_TYPE)
                            }
                            ReminderNotificationHelper.showCycleReminderNotification(
                                context = app,
                                serviceName = serviceWithQuotas.service.name,
                                quota = q,
                                variant = evaluatedVariant,
                                isExperimentEligible = isEligible
                            )
                            return
                        }
                    }
                }
            }
        }
    }

    /**
     * Evaluates the Flagsmith experiment flag, records $flag_exposure ONLY if the reminder is
     * experiment-eligible, and posts the Android system notification.
     */
    fun triggerTestReminder(serviceName: String, quota: QuotaEntity) {
        viewModelScope.launch {
            val evaluatedVariant = flagsmithManager.fetchFlag(
                FlagsmithExperimentManager.FLAG_REMINDER_TYPE
            )
            val isEligible = isReminderExperimentEligible(evaluatedVariant, quota)
            if (isEligible) {
                flagsmithManager.recordExposure(FlagsmithExperimentManager.FLAG_REMINDER_TYPE)
            }
            ReminderNotificationHelper.showCycleReminderNotification(
                context = getApplication(),
                serviceName = serviceName,
                quota = quota,
                variant = evaluatedVariant,
                isExperimentEligible = isEligible
            )
        }
    }

    /**
     * Handles "Mark Task Done" from a reminder (records cycle_task_completed ONLY if eligible).
     */
    fun onReminderMarkTaskDone(serviceName: String, quota: QuotaEntity, isEligible: Boolean) {
        viewModelScope.launch {
            repository.toggleQuotaMarkedUsed(quota.id, true)
            if (isEligible) {
                flagsmithManager.trackEvent(
                    eventName = FlagsmithExperimentManager.EVENT_TASK_COMPLETED,
                    properties = mapOf(
                        "service" to serviceName,
                        "quota" to quota.name
                    )
                )
            }
            delay(150L)
            syncAllScheduledAlarms()
        }
    }

    /**
     * Handles "Dismiss" from a reminder (records reminder_dismissed ONLY if eligible).
     */
    fun onReminderDismissed(serviceName: String, quota: QuotaEntity, isEligible: Boolean) {
        if (isEligible) {
            flagsmithManager.trackEvent(
                eventName = FlagsmithExperimentManager.EVENT_REMINDER_DISMISSED,
                properties = mapOf(
                    "service" to serviceName,
                    "quota" to quota.name
                )
            )
        }
    }

    fun simulateNewUser() {
        viewModelScope.launch {
            flagsmithManager.simulateNewUser()
        }
    }

    fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState) {
        viewModelScope.launch {
            repository.updateServiceVisibility(serviceId, visibility)
            delay(150L)
            syncAllScheduledAlarms()
        }
    }

    /**
     * Pre-reminder completion: Toggling "Done" directly on the quota card updates local state
     * and cancels the pending reminder alarm without sending any Flagsmith exposure or conversion events.
     */
    fun toggleQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean) {
        viewModelScope.launch {
            repository.toggleQuotaMarkedUsed(quotaId, isMarkedUsed)
            delay(150L)
            syncAllScheduledAlarms()
        }
    }

    fun toggleQuotaReminder(quotaId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateQuotaReminderEnabled(quotaId, enabled)
            delay(150L)
            syncAllScheduledAlarms()
        }
    }

    fun updateQuotaUserNote(quotaId: Long, userNote: String) {
        viewModelScope.launch {
            repository.updateQuotaUserNote(quotaId, userNote)
        }
    }

    fun updateQuota(quota: QuotaEntity) {
        viewModelScope.launch {
            repository.updateQuota(quota)
            delay(150L)
            syncAllScheduledAlarms()
        }
    }

    fun flushEvents() {
        viewModelScope.launch {
            flagsmithManager.flushEvents()
        }
    }

    override fun onCleared() {
        viewModelScope.launch {
            flagsmithManager.flushEvents()
        }
        super.onCleared()
    }
}
