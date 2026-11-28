package com.example.data.model

data class QuotaDetail(
    val quota: QuotaEntity,
    val millisRemaining: Long,
    val hoursRemaining: Double,
    val totalDurationMillis: Long,
    val elapsedMillis: Long,
    val timeProgressPct: Float,
    val isMarkedUsed: Boolean,
    val remainingAmount: Double = 0.0,
    val remainingPct: Double = 0.0,
    val isCyclePastExpected: Boolean = false,
    val idealRatePerDay: Double = 0.0,
    val actualRatePerDay: Double = 0.0,
    val usageStatus: UsageStatus = UsageStatus.ON_TRACK,
    val exhaustionWarning: String? = null
)

data class ServiceWithQuotas(
    val service: ServiceEntity,
    val quotas: List<QuotaDetail>,
    val providerName: String,
    val planName: String
)

data class PlanWithServices(
    val plan: PlanEntity,
    val provider: ProviderEntity,
    val services: List<ServiceWithQuotas>
)

data class ProviderWithPlans(
    val provider: ProviderEntity,
    val plans: List<PlanWithServices>
)

data class DashboardUiState(
    val providersWithPlans: List<ProviderWithPlans>,
    val visibleServices: List<ServiceWithQuotas>,
    val collapsedServices: List<ServiceWithQuotas>,
    val hiddenServicesCount: Int,
    val pendingConfirmationQuotas: List<QuotaDetail>,
    val underutilizedCount: Int,
    val atRiskCount: Int,
    val totalActiveSubscriptions: Int
)
