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
                            val evaluatedVariant = flagsmithManager.getExperimentFlag(
                                FlagsmithExperimentManager.FLAG_REMINDER_TYPE
                            )
                            ReminderNotificationHelper.showCycleReminderNotification(
                                context = app,
                                serviceName = serviceWithQuotas.service.name,
                                quota = q,
                                variant = evaluatedVariant
                            )
                            return
                        }
                    }
                }
            }
        }
    }

    /**
     * Evaluates the Flagsmith experiment flag (recording $flag_exposure) and posts a real
     * Android system notification in the top status bar / notification shade.
     */
    fun triggerTestReminder(serviceName: String, quota: QuotaEntity) {
        viewModelScope.launch {
            val evaluatedVariant = flagsmithManager.getExperimentFlag(
                FlagsmithExperimentManager.FLAG_REMINDER_TYPE
            )
            ReminderNotificationHelper.showCycleReminderNotification(
                context = getApplication(),
                serviceName = serviceName,
                quota = quota,
                variant = evaluatedVariant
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
