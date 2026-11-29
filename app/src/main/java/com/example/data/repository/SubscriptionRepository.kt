package com.example.data.repository

import com.example.data.db.SubscriptionDao
import com.example.data.model.PlanEntity
import com.example.data.model.PlanWithServices
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaDetail
import com.example.data.model.QuotaEntity
import com.example.data.model.QuotaType
import com.example.data.model.ServiceEntity
import com.example.data.model.ServiceWithQuotas
import com.example.data.model.VisibilityState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class SubscriptionRepository(private val dao: SubscriptionDao) {

    val allProviders: Flow<List<ProviderEntity>> = dao.getAllProviders()
    val allPlans: Flow<List<PlanEntity>> = dao.getAllPlans()
    val allServices: Flow<List<ServiceEntity>> = dao.getAllServices()
    val allQuotas: Flow<List<QuotaEntity>> = dao.getAllQuotas()

    fun getFullHierarchyStream(currentTimeMs: Long): Flow<List<ProviderWithPlans>> {
        return combine(
            allProviders,
            allPlans,
            allServices,
            allQuotas
        ) { providers, plans, services, quotas ->
            val quotaMap = quotas.groupBy { it.serviceId }
            val serviceMap = services.groupBy { it.planId }
            val planMap = plans.groupBy { it.providerId }

            providers.map { provider ->
                val providerPlans = planMap[provider.id].orEmpty().map { plan ->
                    val planServices = serviceMap[plan.id].orEmpty().map { service ->
                        val serviceQuotas = quotaMap[service.id].orEmpty().map { quota ->
                            computeQuotaDetail(quota, currentTimeMs)
                        }
                        ServiceWithQuotas(
                            service = service,
                            quotas = serviceQuotas
                        )
                    }
                    PlanWithServices(
                        plan = plan,
                        provider = provider,
                        services = planServices
                    )
                }
                ProviderWithPlans(
                    provider = provider,
                    plans = providerPlans
                )
            }
        }
    }

    private fun computeQuotaDetail(quota: QuotaEntity, currentTimeMs: Long): QuotaDetail {
        val isCyclical = quota.cycleDurationHours > 0

        val (effectiveStartMs, effectiveEndMs) = if (isCyclical && currentTimeMs >= quota.expectedEndEpochMs) {
            val durationMs = (quota.cycleDurationHours * 3600 * 1000).toLong().coerceAtLeast(60_000L)
            val elapsedSinceEnd = currentTimeMs - quota.expectedEndEpochMs
            val cyclesPassed = (elapsedSinceEnd / durationMs) + 1
            val liveEnd = quota.expectedEndEpochMs + (cyclesPassed * durationMs)
            val liveStart = liveEnd - durationMs
            Pair(liveStart, liveEnd)
        } else {
            Pair(quota.referenceStartEpochMs, quota.expectedEndEpochMs)
        }

        val effectiveMarkedUsed = if (isCyclical && currentTimeMs >= quota.expectedEndEpochMs) false else quota.isMarkedUsed
        val totalDurationMillis = (effectiveEndMs - effectiveStartMs).coerceAtLeast(1000L)
        val millisRemaining = (effectiveEndMs - currentTimeMs).coerceAtLeast(0L)
        val timeProgressPct = (millisRemaining.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)

        return QuotaDetail(
            quota = quota,
            millisRemaining = millisRemaining,
            timeProgressPct = timeProgressPct,
            isMarkedUsed = effectiveMarkedUsed
        )
    }

    suspend fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState) {
        dao.updateServiceVisibility(serviceId, visibility)
    }

    suspend fun updateQuota(quota: QuotaEntity) {
        dao.updateQuota(quota)
    }

    suspend fun toggleQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean) {
        dao.updateQuotaMarkedUsed(quotaId, isMarkedUsed)
    }

    suspend fun updateQuotaReminderEnabled(quotaId: Long, enabled: Boolean) {
        dao.updateQuotaReminderEnabled(quotaId, enabled)
    }

    suspend fun updateQuotaReminderLeadMinutes(quotaId: Long, leadMinutes: Int) {
        dao.updateQuotaReminderLeadMinutes(quotaId, leadMinutes)
    }

    suspend fun updateQuotaUserNote(quotaId: Long, userNote: String) {
        dao.updateQuotaUserNote(quotaId, userNote)
    }

    suspend fun updateQuotaReminderTriggered(quotaId: Long, cycleEndMs: Long) {
        dao.updateQuotaReminderTriggered(quotaId, cycleEndMs)
    }

    suspend fun autoResetExpiredQuotas(currentTimeMs: Long = System.currentTimeMillis()) {
        val quotas = dao.getAllQuotasList()

        quotas.forEach { quota ->
            if (quota.cycleDurationHours > 0 && currentTimeMs >= quota.expectedEndEpochMs) {
                val durationMs = (quota.cycleDurationHours * 3600 * 1000).toLong().coerceAtLeast(60_000L)
                val elapsedSinceEnd = currentTimeMs - quota.expectedEndEpochMs
                val cyclesCompleted = (elapsedSinceEnd / durationMs) + 1
                val newExpectedEnd = quota.expectedEndEpochMs + (cyclesCompleted * durationMs)
                val newReferenceStart = newExpectedEnd - durationMs

                val updatedQuota = quota.copy(
                    isMarkedUsed = false,
                    referenceStartEpochMs = newReferenceStart,
                    expectedEndEpochMs = newExpectedEnd,
                    reminderTriggeredForCycleEndMs = 0L
                )
                dao.updateQuota(updatedQuota)
            }
        }
    }

    suspend fun seedInitialDataIfEmpty() {
        val now = System.currentTimeMillis()
        val fiveHoursMs = 5 * 3600 * 1000L
        val weeklyMs = 7 * 24 * 3600 * 1000L

        // 1. Google Provider -> Google AI Pro Plan
        val googleId = dao.insertProvider(ProviderEntity(name = "Google"))
        val googleAiProPlanId = dao.insertPlan(
            PlanEntity(
                providerId = googleId,
                name = "Google AI Pro"
            )
        )

        // Gemini Service (OFF by default until user enables it)
        val geminiId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Gemini",
                category = "AI & LLM",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 0
            )
        )
        val geminiFiveHourEnd = now + (2 * 3600 * 1000L) + (14 * 60 * 1000L)
        dao.insertQuota(
            QuotaEntity(
                serviceId = geminiId,
                name = "5-hour quota",
                quotaType = QuotaType.ROLLING_WINDOW,
                cycleDurationHours = 5.0,
                referenceStartEpochMs = geminiFiveHourEnd - fiveHoursMs,
                expectedEndEpochMs = geminiFiveHourEnd
            )
        )
        val geminiWeeklyEnd = now + (3 * 24 * 3600 * 1000L)
        dao.insertQuota(
            QuotaEntity(
                serviceId = geminiId,
                name = "Weekly quota",
                quotaType = QuotaType.WEEKLY,
                cycleDurationHours = 168.0,
                referenceStartEpochMs = geminiWeeklyEnd - weeklyMs,
                expectedEndEpochMs = geminiWeeklyEnd
            )
        )

        // Antigravity Service (OFF by default until user enables it)
        val antigravityId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Antigravity",
                category = "AI & Agent",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 1
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = antigravityId,
                name = "5-hour quota",
                quotaType = QuotaType.ROLLING_WINDOW,
                cycleDurationHours = 5.0,
                referenceStartEpochMs = now - (1 * 3600 * 1000L),
                expectedEndEpochMs = now + (4 * 3600 * 1000L)
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = antigravityId,
                name = "Weekly quota",
                quotaType = QuotaType.WEEKLY,
                cycleDurationHours = 168.0,
                referenceStartEpochMs = now - (4 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (3 * 24 * 3600 * 1000L)
            )
        )

        // NotebookLM Service (OFF by default until user enables it)
        val notebookLmId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "NotebookLM",
                category = "Research & Notes",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 2
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = notebookLmId,
                name = "Daily limits",
                quotaType = QuotaType.DAILY,
                cycleDurationHours = 24.0,
                referenceStartEpochMs = now - (6 * 3600 * 1000L),
                expectedEndEpochMs = now + (18 * 3600 * 1000L)
            )
        )

        // Google Flow Service: 50 credits/day and 1000 credits/month (OFF by default)
        val flowId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Google Flow",
                category = "Creative AI",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 3
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = flowId,
                name = "50 Daily credits",
                quotaType = QuotaType.DAILY,
                cycleDurationHours = 24.0,
                referenceStartEpochMs = now - (5 * 3600 * 1000L),
                expectedEndEpochMs = now + (19 * 3600 * 1000L)
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = flowId,
                name = "1000 Monthly credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (12 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (18 * 24 * 3600 * 1000L)
            )
        )

        // Google Flow Music Service: 30 daily credits and 10000 monthly credits (OFF by default)
        val flowMusicId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Google Flow Music",
                category = "Creative Audio",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 4
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = flowMusicId,
                name = "30 Daily credits",
                quotaType = QuotaType.DAILY,
                cycleDurationHours = 24.0,
                referenceStartEpochMs = now - (5 * 3600 * 1000L),
                expectedEndEpochMs = now + (19 * 3600 * 1000L)
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = flowMusicId,
                name = "10000 Monthly credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (10 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (20 * 24 * 3600 * 1000L)
            )
        )

        // Google Colab Service: 200 monthly compute credits (OFF by default)
        val colabId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Google Colab",
                category = "Cloud Compute",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 5
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = colabId,
                name = "200 Monthly compute credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (8 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (22 * 24 * 3600 * 1000L)
            )
        )

        // 2. Claude Provider -> Claude Max Plan ($100/month)
        val claudeProviderId = dao.insertProvider(ProviderEntity(name = "Claude"))
        val claudeMaxPlanId = dao.insertPlan(
            PlanEntity(
                providerId = claudeProviderId,
                name = "Claude Max"
            )
        )

        // Claude Service (OFF by default)
        val claudeServiceId = dao.insertService(
            ServiceEntity(
                planId = claudeMaxPlanId,
                name = "Claude",
                category = "AI & LLM",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 6
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = claudeServiceId,
                name = "5-hour quota",
                quotaType = QuotaType.ROLLING_WINDOW,
                cycleDurationHours = 5.0,
                referenceStartEpochMs = now - (1 * 3600 * 1000L),
                expectedEndEpochMs = now + (4 * 3600 * 1000L)
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = claudeServiceId,
                name = "Weekly quota",
                quotaType = QuotaType.WEEKLY,
                cycleDurationHours = 168.0,
                referenceStartEpochMs = now - (2 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (5 * 24 * 3600 * 1000L)
            )
        )

        // Claude Platform API Service: $100 a month in API credits (OFF by default)
        val claudePlatformId = dao.insertService(
            ServiceEntity(
                planId = claudeMaxPlanId,
                name = "Claude Platform API",
                category = "Developer API",
                visibility = VisibilityState.HIDDEN,
                displayOrder = 7
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = claudePlatformId,
                name = "$100 Monthly API credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (5 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (25 * 24 * 3600 * 1000L)
            )
        )
    }
}
