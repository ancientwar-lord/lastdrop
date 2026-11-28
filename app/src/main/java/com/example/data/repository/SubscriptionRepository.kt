package com.example.data.repository

import com.example.data.db.SubscriptionDao
import com.example.data.model.AppNotificationEntity
import com.example.data.model.CreditSource
import com.example.data.model.CreditTransactionEntity
import com.example.data.model.CycleEntity
import com.example.data.model.CycleStatus
import com.example.data.model.PlanEntity
import com.example.data.model.PlanWithServices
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
import com.example.data.templates.ProviderTemplates
import com.example.data.templates.TemplatePlan
import com.example.data.templates.TemplateProvider
import com.example.data.templates.TemplateQuota
import com.example.data.templates.TemplateService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar

class SubscriptionRepository(private val dao: SubscriptionDao) {

    val allProviders: Flow<List<ProviderEntity>> = dao.getAllProviders()
    val allPlans: Flow<List<PlanEntity>> = dao.getAllPlans()
    val allServices: Flow<List<ServiceEntity>> = dao.getAllServices()
    val allQuotas: Flow<List<QuotaEntity>> = dao.getAllQuotas()
    val allCycles: Flow<List<CycleEntity>> = dao.getAllCycles()
    val allCreditTransactions: Flow<List<CreditTransactionEntity>> = dao.getAllCreditTransactions()
    val allNotifications: Flow<List<AppNotificationEntity>> = dao.getAllNotifications()

    // Combined reactive state for Provider -> Plan -> Service -> Quotas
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
                            quotas = serviceQuotas,
                            providerName = provider.name,
                            planName = plan.name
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
        val isCyclical = quota.quotaType != QuotaType.ENTITLEMENT &&
                quota.quotaType != QuotaType.ONE_TIME_CREDITS &&
                quota.cycleDurationHours > 0

        val (effectiveStartMs, effectiveEndMs, effectiveUsedAmount) = if (isCyclical && currentTimeMs >= quota.expectedEndEpochMs) {
            val durationMs = (quota.cycleDurationHours * 3600 * 1000).toLong().coerceAtLeast(60_000L)
            val elapsedSinceEnd = currentTimeMs - quota.expectedEndEpochMs
            val cyclesPassed = (elapsedSinceEnd / durationMs) + 1
            val liveEnd = quota.expectedEndEpochMs + (cyclesPassed * durationMs)
            val liveStart = liveEnd - durationMs
            Triple(liveStart, liveEnd, 0.0)
        } else {
            Triple(quota.referenceStartEpochMs, quota.expectedEndEpochMs, quota.usedAmount)
        }

        val effectiveMarkedUsed = if (isCyclical && currentTimeMs >= quota.expectedEndEpochMs) false else quota.isMarkedUsed

        val totalDurationMillis = (effectiveEndMs - effectiveStartMs).coerceAtLeast(1000L)
        val elapsedMillis = (currentTimeMs - effectiveStartMs).coerceIn(0L, totalDurationMillis)
        val millisRemaining = (effectiveEndMs - currentTimeMs).coerceAtLeast(0L)
        val hoursRemaining = millisRemaining / (1000.0 * 3600.0)

        // Time progress: percentage of time remaining in this cycle
        val timeProgressPct = (millisRemaining.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)

        val totalLimit = if (quota.totalLimit <= 0.0) 1.0 else quota.totalLimit
        val remainingAmount = (totalLimit - effectiveUsedAmount).coerceAtLeast(0.0)
        val remainingPct = ((remainingAmount / totalLimit) * 100.0).coerceIn(0.0, 100.0)

        return QuotaDetail(
            quota = quota,
            millisRemaining = millisRemaining,
            hoursRemaining = hoursRemaining,
            totalDurationMillis = totalDurationMillis,
            elapsedMillis = elapsedMillis,
            timeProgressPct = timeProgressPct,
            isMarkedUsed = effectiveMarkedUsed,
            remainingAmount = remainingAmount,
            remainingPct = remainingPct,
            isCyclePastExpected = false,
            idealRatePerDay = 0.0,
            actualRatePerDay = 0.0,
            usageStatus = if (effectiveMarkedUsed) UsageStatus.WAITING_CONFIRMATION else UsageStatus.ON_TRACK,
            exhaustionWarning = null
        )
    }

    private fun calculateStatusAndWarning(
        quota: QuotaEntity,
        remainingPct: Double,
        hoursRemaining: Double,
        actualRatePerDay: Double,
        idealRatePerDay: Double,
        isCyclePastExpected: Boolean
    ): Pair<UsageStatus, String?> {
        if (remainingPct <= 0.0) {
            return Pair(UsageStatus.EXHAUSTED, "Quota has been completely exhausted.")
        }

        if (quota.quotaType == QuotaType.ENTITLEMENT) {
            return Pair(UsageStatus.ON_TRACK, null)
        }

        val daysRemaining = hoursRemaining / 24.0
        val projectedBurnDays = if (actualRatePerDay > 0.0) remainingPct / actualRatePerDay else 999.0

        if (projectedBurnDays < daysRemaining && actualRatePerDay > idealRatePerDay * 1.3) {
            return Pair(
                UsageStatus.AT_RISK,
                "⚠ High burn rate (${String.format("%.1f", actualRatePerDay)}%/day). You may exhaust this quota in ${String.format("%.1f", projectedBurnDays)} days before reset."
            )
        }

        if (actualRatePerDay < idealRatePerDay * 0.4 && daysRemaining < (quota.cycleDurationHours / 24.0) * 0.5) {
            return Pair(
                UsageStatus.UNDERUTILIZING,
                "You have ${String.format("%.0f", remainingPct)}% remaining with only ${String.format("%.1f", daysRemaining)} days left. Recommended usage: ${String.format("%.1f", idealRatePerDay)}%/day."
            )
        }

        if (actualRatePerDay >= idealRatePerDay * 1.15) {
            return Pair(UsageStatus.HIGH_USAGE, "Usage is slightly above ideal baseline.")
        }

        return Pair(UsageStatus.ON_TRACK, "✓ Usage is comfortably within normal limits.")
    }

    // CRUD & Status Operations
    suspend fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState) {
        dao.updateServiceVisibility(serviceId, visibility)
    }

    suspend fun updateServiceTracking(serviceId: Long, tracking: Boolean) {
        dao.updateServiceTracking(serviceId, tracking)
    }

    suspend fun updateServiceOrder(serviceId: Long, order: Int) {
        dao.updateServiceOrder(serviceId, order)
    }

    suspend fun updateQuota(quota: QuotaEntity) {
        dao.updateQuota(quota)
    }

    suspend fun deleteService(service: ServiceEntity) {
        dao.deleteService(service)
    }

    suspend fun deletePlan(plan: PlanEntity) {
        dao.deletePlan(plan)
    }

    // Automatic cycle rollover engine
    suspend fun autoResetExpiredQuotas(currentTimeMs: Long = System.currentTimeMillis()) {
        val quotas = dao.getAllQuotasList()
        val services = dao.getAllServices().firstOrNull() ?: emptyList()
        val serviceMap = services.associateBy { it.id }

        quotas.forEach { quota ->
            val isCyclical = quota.quotaType != QuotaType.ENTITLEMENT &&
                    quota.quotaType != QuotaType.ONE_TIME_CREDITS &&
                    quota.cycleDurationHours > 0

            if (isCyclical && currentTimeMs >= quota.expectedEndEpochMs) {
                val durationMs = (quota.cycleDurationHours * 3600 * 1000).toLong().coerceAtLeast(60_000L)
                val elapsedSinceEnd = currentTimeMs - quota.expectedEndEpochMs
                val cyclesCompleted = (elapsedSinceEnd / durationMs) + 1
                val newExpectedEnd = quota.expectedEndEpochMs + (cyclesCompleted * durationMs)
                val newReferenceStart = newExpectedEnd - durationMs

                val serviceName = serviceMap[quota.serviceId]?.name ?: "Service"

                // 1. Record completed cycle in history
                val cycleRecord = CycleEntity(
                    quotaId = quota.id,
                    serviceName = serviceName,
                    quotaName = quota.name,
                    cycleNumber = 1,
                    startEpochMs = quota.referenceStartEpochMs,
                    expectedEndEpochMs = quota.expectedEndEpochMs,
                    actualFinishedEpochMs = quota.expectedEndEpochMs,
                    usedAmount = quota.usedAmount,
                    totalLimit = quota.totalLimit,
                    status = CycleStatus.FINISHED,
                    notes = "Auto-reset on cycle completion (${String.format("%.0f", quota.cycleDurationHours)}h window)"
                )
                dao.insertCycle(cycleRecord)

                // 2. Advance to the new active cycle with reset used amount (full remaining quota)
                val updatedQuota = quota.copy(
                    usedAmount = 0.0,
                    isMarkedUsed = false,
                    referenceStartEpochMs = newReferenceStart,
                    expectedEndEpochMs = newExpectedEnd,
                    actualFinishedEpochMs = null,
                    status = CycleStatus.ACTIVE
                )
                dao.updateQuota(updatedQuota)
            }
        }
    }

    suspend fun toggleQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean) {
        dao.updateQuotaMarkedUsed(quotaId, isMarkedUsed)
    }

    // Cycle & Quota Confirmation Engine
    suspend fun confirmQuotaFinished(quota: QuotaEntity, serviceName: String, notes: String = "") {
        val now = System.currentTimeMillis()
        // 1. Record completed cycle
        val cycleRecord = CycleEntity(
            quotaId = quota.id,
            serviceName = serviceName,
            quotaName = quota.name,
            cycleNumber = 1,
            startEpochMs = quota.referenceStartEpochMs,
            expectedEndEpochMs = quota.expectedEndEpochMs,
            actualFinishedEpochMs = now,
            usedAmount = quota.usedAmount,
            totalLimit = quota.totalLimit,
            status = CycleStatus.FINISHED,
            notes = notes.ifBlank { "Manually marked quota as finished" }
        )
        dao.insertCycle(cycleRecord)

        // 2. Advance to the next cycle window based on cycleDurationHours
        val durationMillis = (quota.cycleDurationHours * 3600 * 1000).toLong()
        val nextStart = quota.expectedEndEpochMs
        val nextEnd = nextStart + durationMillis

        val updatedQuota = quota.copy(
            usedAmount = 0.0,
            referenceStartEpochMs = nextStart,
            expectedEndEpochMs = if (nextEnd <= now) now + durationMillis else nextEnd,
            actualFinishedEpochMs = null,
            status = CycleStatus.ACTIVE
        )
        dao.updateQuota(updatedQuota)
    }

    suspend fun continueTrackingCycle(quota: QuotaEntity) {
        val durationMillis = (quota.cycleDurationHours * 3600 * 1000).toLong()
        val now = System.currentTimeMillis()
        val updatedQuota = quota.copy(
            expectedEndEpochMs = now + durationMillis,
            status = CycleStatus.ACTIVE
        )
        dao.updateQuota(updatedQuota)
    }

    // Credit Deduction & Addition
    suspend fun logCreditTransaction(
        quota: QuotaEntity,
        serviceName: String,
        amount: Double, // Negative for usage, positive for top-up
        source: CreditSource,
        description: String
    ) {
        val newUsed = (quota.usedAmount - amount).coerceIn(0.0, quota.totalLimit)
        val balanceAfter = (quota.totalLimit - newUsed).coerceAtLeast(0.0)

        val transaction = CreditTransactionEntity(
            quotaId = quota.id,
            serviceName = serviceName,
            timestampEpochMs = System.currentTimeMillis(),
            amount = amount,
            source = source,
            balanceAfter = balanceAfter,
            description = description
        )
        dao.insertCreditTransaction(transaction)

        val updatedQuota = quota.copy(usedAmount = newUsed)
        dao.updateQuota(updatedQuota)
    }

    // Log generic usage amount
    suspend fun logUsage(quota: QuotaEntity, amount: Double) {
        val newUsed = (quota.usedAmount + amount).coerceIn(0.0, quota.totalLimit)
        val updatedQuota = quota.copy(usedAmount = newUsed)
        dao.updateQuota(updatedQuota)
    }

    // Add Subscription from Template with selected services & preset
    suspend fun addSubscriptionFromTemplate(
        templateProvider: TemplateProvider? = null,
        templatePlan: TemplatePlan,
        selectedServiceKeys: Set<String>,
        preset: UsagePreset,
        customProviderName: String = "",
        customPlanName: String = ""
    ) {
        val providerName = customProviderName.ifBlank { templateProvider?.name ?: "Custom Provider" }
        val providerLogo = templateProvider?.logoKey ?: "custom"

        // Insert or get Provider
        val providerId = dao.insertProvider(
            ProviderEntity(
                name = providerName,
                logoKey = providerLogo,
                description = templateProvider?.description ?: ""
            )
        )

        // Insert Plan
        val planName = customPlanName.ifBlank { templatePlan.name }
        val planId = dao.insertPlan(
            PlanEntity(
                providerId = providerId,
                name = planName,
                templateId = templatePlan.idKey,
                templateVersion = 1,
                description = templatePlan.description,
                isCustom = templatePlan.idKey == "custom"
            )
        )

        val now = System.currentTimeMillis()

        // Insert Selected Services
        var orderIndex = 0
        for (tService in templatePlan.services) {
            val isSelected = selectedServiceKeys.contains(tService.idKey)
            if (isSelected) {
                val visibility = ProviderTemplates.applyPreset(preset, templatePlan.idKey, tService.idKey)

                val serviceId = dao.insertService(
                    ServiceEntity(
                        planId = planId,
                        name = tService.name,
                        category = tService.category,
                        trackingEnabled = true,
                        visibility = visibility,
                        displayOrder = orderIndex++,
                        notificationsEnabled = true
                    )
                )

                // Insert Quotas for this Service
                for (tQuota in tService.quotas) {
                    val cycleDurationMs = (tQuota.cycleDurationHours * 3600 * 1000).toLong()
                    dao.insertQuota(
                        QuotaEntity(
                            serviceId = serviceId,
                            name = tQuota.name,
                            quotaType = tQuota.quotaType,
                            totalLimit = tQuota.totalLimit,
                            unit = tQuota.unit,
                            usedAmount = tQuota.usedAmount,
                            cycleDurationHours = tQuota.cycleDurationHours,
                            referenceStartEpochMs = now,
                            expectedEndEpochMs = now + cycleDurationMs,
                            status = CycleStatus.ACTIVE,
                            verificationStatus = tQuota.verificationStatus,
                            isTrackingEnabled = true
                        )
                    )
                }
            }
        }
    }

    // Seed Default Initial Templates if Database is empty
    suspend fun seedInitialDataIfEmpty() {
        val now = System.currentTimeMillis()

        // 1. Google Provider
        val googleId = dao.insertProvider(
            ProviderEntity(
                name = "Google",
                logoKey = "google",
                description = "Google AI Pro and Google Free subscription ecosystems"
            )
        )

        // Google AI Pro Plan
        val googleAiProPlanId = dao.insertPlan(
            PlanEntity(
                providerId = googleId,
                name = "Google AI Pro",
                templateId = "google_ai_pro",
                templateVersion = 1,
                description = "Full Google AI Pro subscription including Gemini, Antigravity, Flow, NotebookLM, & Cloud"
            )
        )

        // Gemini Service (SHOW)
        val geminiId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Gemini",
                category = "AI & LLM",
                trackingEnabled = true,
                visibility = VisibilityState.SHOW,
                displayOrder = 0,
                notificationsEnabled = true
            )
        )
        // 5-hour quota: anchor around 10:26 AM / 5h cycle, e.g. 2h 14m left
        val fiveHoursMs = 5 * 3600 * 1000L
        val fiveHourEnd = now + (2 * 3600 * 1000L) + (14 * 60 * 1000L)
        dao.insertQuota(
            QuotaEntity(
                serviceId = geminiId,
                name = "5-hour quota",
                quotaType = QuotaType.ROLLING_WINDOW,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 28.0, // 72% remaining
                cycleDurationHours = 5.0,
                referenceStartEpochMs = fiveHourEnd - fiveHoursMs,
                expectedEndEpochMs = fiveHourEnd,
                status = CycleStatus.ACTIVE
            )
        )
        // Weekly quota: anchor with 3 days remaining, 85% remaining (15% used)
        val weeklyMs = 7 * 24 * 3600 * 1000L
        val weeklyEnd = now + (3 * 24 * 3600 * 1000L)
        dao.insertQuota(
            QuotaEntity(
                serviceId = geminiId,
                name = "Weekly quota",
                quotaType = QuotaType.WEEKLY,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 15.0, // 85% remaining
                cycleDurationHours = 168.0,
                referenceStartEpochMs = weeklyEnd - weeklyMs,
                expectedEndEpochMs = weeklyEnd,
                status = CycleStatus.ACTIVE
            )
        )

        // Antigravity Service (SHOW)
        val antigravityId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Antigravity",
                category = "AI & Agent",
                trackingEnabled = true,
                visibility = VisibilityState.SHOW,
                displayOrder = 1,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = antigravityId,
                name = "5-hour quota",
                quotaType = QuotaType.ROLLING_WINDOW,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 32.0, // 68% remaining
                cycleDurationHours = 5.0,
                referenceStartEpochMs = now - (1 * 3600 * 1000L),
                expectedEndEpochMs = now + (4 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = antigravityId,
                name = "Weekly quota",
                quotaType = QuotaType.WEEKLY,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 58.0, // 42% remaining
                cycleDurationHours = 168.0,
                referenceStartEpochMs = now - (4 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (3 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = antigravityId,
                name = "AI credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                totalLimit = 1000.0,
                unit = "credits",
                usedAmount = 180.0, // 820 remaining
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (10 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (20 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // NotebookLM Service (SHOW)
        val notebookLmId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "NotebookLM",
                category = "Research & Notes",
                trackingEnabled = true,
                visibility = VisibilityState.SHOW,
                displayOrder = 2,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = notebookLmId,
                name = "Daily limits",
                quotaType = QuotaType.DAILY,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 20.0, // 80% remaining
                cycleDurationHours = 24.0,
                referenceStartEpochMs = now - (6 * 3600 * 1000L),
                expectedEndEpochMs = now + (18 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Flow Service (COLLAPSED)
        val flowId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Flow",
                category = "Creative AI",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 3,
                notificationsEnabled = true
            )
        )
        val flowQuotaId = dao.insertQuota(
            QuotaEntity(
                serviceId = flowId,
                name = "Monthly credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                totalLimit = 1000.0,
                unit = "credits",
                usedAmount = 320.0, // 680 remaining
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (16 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (14 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )
        dao.insertCreditTransaction(
            CreditTransactionEntity(
                quotaId = flowQuotaId,
                serviceName = "Flow",
                amount = -20.0,
                source = CreditSource.INCLUDED,
                balanceAfter = 680.0,
                description = "Video generation (1080p)"
            )
        )
        dao.insertCreditTransaction(
            CreditTransactionEntity(
                quotaId = flowQuotaId,
                serviceName = "Flow",
                amount = -40.0,
                source = CreditSource.INCLUDED,
                balanceAfter = 700.0,
                description = "Video editing & rendering"
            )
        )

        // Flow Music (COLLAPSED - Kept strictly separate from Flow!)
        val flowMusicId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Flow Music",
                category = "Creative Audio",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 4,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = flowMusicId,
                name = "Monthly music credits",
                quotaType = QuotaType.MONTHLY_CREDITS,
                totalLimit = 10000.0,
                unit = "credits",
                usedAmount = 1580.0, // 8,420 remaining
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (10 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (20 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // AI Studio (COLLAPSED)
        val aiStudioId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "AI Studio",
                category = "Developer API",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 5,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = aiStudioId,
                name = "Daily Model Quota",
                quotaType = QuotaType.DAILY,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 45.0,
                cycleDurationHours = 24.0,
                referenceStartEpochMs = now - (8 * 3600 * 1000L),
                expectedEndEpochMs = now + (16 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Jules (COLLAPSED)
        val julesId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Jules",
                category = "Coding Agent",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 6,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = julesId,
                name = "Coding agent tasks",
                quotaType = QuotaType.DAILY,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 15.0,
                cycleDurationHours = 24.0,
                referenceStartEpochMs = now - (4 * 3600 * 1000L),
                expectedEndEpochMs = now + (20 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Google Cloud (COLLAPSED)
        val gcpId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Google Cloud",
                category = "Cloud Infrastructure",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 7,
                notificationsEnabled = false
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = gcpId,
                name = "Developer cloud credits",
                quotaType = QuotaType.ONE_TIME_CREDITS,
                totalLimit = 300.0,
                unit = "USD",
                usedAmount = 48.50,
                cycleDurationHours = 2160.0,
                referenceStartEpochMs = now - (30 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (60 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Storage (COLLAPSED - Capacity)
        val storageId = dao.insertService(
            ServiceEntity(
                planId = googleAiProPlanId,
                name = "Storage",
                category = "Capacity",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 8,
                notificationsEnabled = false
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = storageId,
                name = "Google One Storage",
                quotaType = QuotaType.CAPACITY,
                totalLimit = 5.0,
                unit = "TB",
                usedAmount = 2.1, // 2.1 TB / 5 TB
                cycleDurationHours = 8760.0,
                referenceStartEpochMs = now - (60 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (305 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // 2. GitHub Provider
        val githubId = dao.insertProvider(
            ProviderEntity(
                name = "GitHub",
                logoKey = "github",
                description = "GitHub Student Developer Pack and GitHub Free tiers"
            )
        )

        // GitHub Student Developer Pack Plan
        val githubStudentPlanId = dao.insertPlan(
            PlanEntity(
                providerId = githubId,
                name = "GitHub Student Developer Pack",
                templateId = "github_student_pack",
                templateVersion = 1,
                description = "Student pack with GitHub Pro, Copilot, Codespaces, cloud credits & tool licenses"
            )
        )

        // Copilot (SHOW)
        val copilotId = dao.insertService(
            ServiceEntity(
                planId = githubStudentPlanId,
                name = "GitHub Copilot",
                category = "AI Coding",
                trackingEnabled = true,
                visibility = VisibilityState.SHOW,
                displayOrder = 9,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = copilotId,
                name = "AI Code Completions",
                quotaType = QuotaType.MONTHLY,
                totalLimit = 100.0,
                unit = "%",
                usedAmount = 42.0,
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (12 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (18 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Codespaces (SHOW)
        val codespacesId = dao.insertService(
            ServiceEntity(
                planId = githubStudentPlanId,
                name = "GitHub Codespaces",
                category = "Cloud Compute",
                trackingEnabled = true,
                visibility = VisibilityState.SHOW,
                displayOrder = 10,
                notificationsEnabled = true
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = codespacesId,
                name = "Core Hours",
                quotaType = QuotaType.MONTHLY,
                totalLimit = 60.0,
                unit = "hours",
                usedAmount = 18.5, // 41.5 hrs remaining
                cycleDurationHours = 720.0,
                referenceStartEpochMs = now - (12 * 24 * 3600 * 1000L),
                expectedEndEpochMs = now + (18 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Developer Tools (COLLAPSED)
        val devToolsId = dao.insertService(
            ServiceEntity(
                planId = githubStudentPlanId,
                name = "Developer Tools",
                category = "IDE & Licenses",
                trackingEnabled = true,
                visibility = VisibilityState.COLLAPSED,
                displayOrder = 11,
                notificationsEnabled = false
            )
        )
        dao.insertQuota(
            QuotaEntity(
                serviceId = devToolsId,
                name = "JetBrains / Termius / Canva Pro",
                quotaType = QuotaType.ENTITLEMENT,
                totalLimit = 1.0,
                unit = "Active",
                usedAmount = 0.0,
                cycleDurationHours = 8760.0,
                referenceStartEpochMs = now,
                expectedEndEpochMs = now + (365 * 24 * 3600 * 1000L),
                status = CycleStatus.ACTIVE
            )
        )

        // Seed Sample Notifications
        dao.insertNotification(
            AppNotificationEntity(
                serviceName = "Gemini",
                title = "5-Hour Cycle Approaching",
                message = "Your Gemini 5-hour cycle reset is in 2h 14m. 72% quota remaining.",
                timestampEpochMs = now - (30 * 60 * 1000L),
                isRead = false,
                isActionable = false
            )
        )
        dao.insertNotification(
            AppNotificationEntity(
                serviceName = "Flow",
                title = "Monthly Credit Summary",
                message = "You have 680 / 1,000 Flow credits remaining with 14 days left. Recommended: ~49 credits/day.",
                timestampEpochMs = now - (2 * 3600 * 1000L),
                isRead = false,
                isActionable = false
            )
        )
    }
}
