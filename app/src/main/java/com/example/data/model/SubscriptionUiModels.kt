package com.example.data.model

data class QuotaDetail(
    val quota: QuotaEntity,
    val millisRemaining: Long,
    val timeProgressPct: Float,
    val isMarkedUsed: Boolean
)

data class ServiceWithQuotas(
    val service: ServiceEntity,
    val quotas: List<QuotaDetail>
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
