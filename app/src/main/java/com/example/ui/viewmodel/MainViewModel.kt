package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.AppNotificationEntity
import com.example.data.model.CreditSource
import com.example.data.model.CreditTransactionEntity
import com.example.data.model.CycleEntity
import com.example.data.model.PlanEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaDetail
import com.example.data.model.QuotaEntity
import com.example.data.model.QuotaType
import com.example.data.model.ServiceEntity
import com.example.data.model.ServiceWithQuotas
import com.example.data.model.UsagePreset
import com.example.data.model.UsageStatus
import com.example.data.model.VisibilityState
import com.example.data.repository.SubscriptionRepository
import com.example.data.templates.ProviderTemplates
import com.example.data.templates.TemplatePlan
import com.example.data.templates.TemplateProvider
import com.example.data.templates.TemplateQuota
import com.example.data.templates.TemplateService
import com.example.notification.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DashboardFilter(val label: String) {
    ALL("All"),
    GOOGLE("Google"),
    GITHUB("GitHub"),
    WAITING_NEXT_CYCLE("Waiting Next Cycle"),
    READY("Ready"),
    CREDITS("Credits")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = SubscriptionRepository(db.subscriptionDao())
    private val notificationHelper = NotificationHelper(application)

    // Live Second Ticker
    private val _currentTimeMs = MutableStateFlow(System.currentTimeMillis())
    val currentTimeMs: StateFlow<Long> = _currentTimeMs.asStateFlow()

    // Dashboard Filter
    private val _dashboardFilter = MutableStateFlow(DashboardFilter.ALL)
    val dashboardFilter: StateFlow<DashboardFilter> = _dashboardFilter.asStateFlow()

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Active Provider Hierarchy Stream
    val providerHierarchy: StateFlow<List<ProviderWithPlans>> = combine(
        _currentTimeMs,
        repository.allProviders,
        repository.allPlans,
        repository.allServices,
        repository.allQuotas
    ) { now, _, _, _, _ ->
        repository.getFullHierarchyStream(now).first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All Cycles History
    val cyclesHistory: StateFlow<List<CycleEntity>> = repository.allCycles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All Credit Transactions
    val creditTransactions: StateFlow<List<CreditTransactionEntity>> = repository.allCreditTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notifications
    val notifications: StateFlow<List<AppNotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val existingProviders = repository.allProviders.first()
            if (existingProviders.isEmpty()) {
                repository.seedInitialDataIfEmpty()
            }
            repository.autoResetExpiredQuotas(System.currentTimeMillis())
        }

        // Ticker loop
        viewModelScope.launch {
            var counter = 0
            while (true) {
                val now = System.currentTimeMillis()
                _currentTimeMs.value = now
                counter++
                if (counter % 2 == 0) {
                    repository.autoResetExpiredQuotas(now)
                }
                delay(1000L)
            }
        }
    }

    fun setDashboardFilter(filter: DashboardFilter) {
        _dashboardFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState) {
        viewModelScope.launch {
            repository.updateServiceVisibility(serviceId, visibility)
        }
    }

    fun updateServiceTracking(serviceId: Long, tracking: Boolean) {
        viewModelScope.launch {
            repository.updateServiceTracking(serviceId, tracking)
        }
    }

    fun moveServiceOrder(serviceId: Long, newOrder: Int) {
        viewModelScope.launch {
            repository.updateServiceOrder(serviceId, newOrder)
        }
    }

    fun toggleQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean) {
        viewModelScope.launch {
            repository.toggleQuotaMarkedUsed(quotaId, isMarkedUsed)
        }
    }

    fun confirmQuotaFinished(quota: QuotaEntity, serviceName: String, notes: String = "") {
        viewModelScope.launch {
            repository.confirmQuotaFinished(quota, serviceName, notes)
        }
    }

    fun continueTrackingCycle(quota: QuotaEntity) {
        viewModelScope.launch {
            repository.continueTrackingCycle(quota)
        }
    }

    fun logCreditTransaction(
        quota: QuotaEntity,
        serviceName: String,
        amount: Double,
        source: CreditSource,
        description: String
    ) {
        viewModelScope.launch {
            repository.logCreditTransaction(quota, serviceName, amount, source, description)
        }
    }

    fun logUsage(quota: QuotaEntity, amount: Double) {
        viewModelScope.launch {
            repository.logUsage(quota, amount)
        }
    }

    fun updateQuota(quota: QuotaEntity) {
        viewModelScope.launch {
            repository.updateQuota(quota)
        }
    }

    fun deleteService(service: ServiceEntity) {
        viewModelScope.launch {
            repository.deleteService(service)
        }
    }

    fun deletePlan(plan: PlanEntity) {
        viewModelScope.launch {
            repository.deletePlan(plan)
        }
    }

    fun addSubscriptionFromTemplate(
        templateProvider: TemplateProvider?,
        templatePlan: TemplatePlan,
        selectedServiceKeys: Set<String>,
        preset: UsagePreset,
        customProviderName: String = "",
        customPlanName: String = ""
    ) {
        viewModelScope.launch {
            repository.addSubscriptionFromTemplate(
                templateProvider = templateProvider,
                templatePlan = templatePlan,
                selectedServiceKeys = selectedServiceKeys,
                preset = preset,
                customProviderName = customProviderName,
                customPlanName = customPlanName
            )
        }
    }

    fun addCustomSubscription(
        providerName: String,
        planName: String,
        serviceName: String,
        category: String,
        quotaName: String,
        quotaType: QuotaType,
        totalLimit: Double,
        unit: String,
        cycleDurationHours: Double,
        usedAmount: Double = 0.0
    ) {
        viewModelScope.launch {
            val customPlan = TemplatePlan(
                idKey = "custom",
                name = planName.ifBlank { "Custom Plan" },
                description = "User configured custom plan",
                services = listOf(
                    TemplateService(
                        idKey = serviceName.lowercase().replace(" ", "_"),
                        name = serviceName.ifBlank { "Custom Service" },
                        category = category.ifBlank { "Custom" },
                        defaultVisibility = VisibilityState.SHOW,
                        quotas = listOf(
                            TemplateQuota(
                                name = quotaName.ifBlank { "Quota" },
                                quotaType = quotaType,
                                totalLimit = totalLimit,
                                unit = unit,
                                usedAmount = usedAmount,
                                cycleDurationHours = cycleDurationHours
                            )
                        )
                    )
                )
            )

            repository.addSubscriptionFromTemplate(
                templateProvider = null,
                templatePlan = customPlan,
                selectedServiceKeys = setOf(customPlan.services.first().idKey),
                preset = UsagePreset.EVERYTHING,
                customProviderName = providerName.ifBlank { "Custom Provider" },
                customPlanName = planName.ifBlank { "Custom Plan" }
            )
        }
    }
}
