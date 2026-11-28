package com.example.data.templates

import com.example.data.model.QuotaType
import com.example.data.model.UsagePreset
import com.example.data.model.VerificationStatus
import com.example.data.model.VisibilityState

data class TemplateQuota(
    val name: String,
    val quotaType: QuotaType,
    val totalLimit: Double,
    val unit: String,
    val usedAmount: Double = 0.0,
    val cycleDurationHours: Double = 5.0,
    val verificationStatus: VerificationStatus = VerificationStatus.VERIFIED
)

data class TemplateService(
    val idKey: String,
    val name: String,
    val category: String,
    val defaultVisibility: VisibilityState = VisibilityState.SHOW,
    val defaultTracking: Boolean = true,
    val quotas: List<TemplateQuota>
)

data class TemplatePlan(
    val idKey: String,
    val name: String,
    val description: String,
    val services: List<TemplateService>
)

data class TemplateProvider(
    val idKey: String,
    val name: String,
    val logoKey: String,
    val description: String,
    val plans: List<TemplatePlan>
)

object ProviderTemplates {

    val GOOGLE_AI_PRO = TemplatePlan(
        idKey = "google_ai_pro",
        name = "Google AI Pro",
        description = "Full Google AI Pro subscription including Gemini, Antigravity, Flow, NotebookLM, & Cloud benefits",
        services = listOf(
            TemplateService(
                idKey = "gemini",
                name = "Gemini",
                category = "AI & Models",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "5-hour quota",
                        quotaType = QuotaType.ROLLING_WINDOW,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 28.0,
                        cycleDurationHours = 5.0
                    ),
                    TemplateQuota(
                        name = "Weekly quota",
                        quotaType = QuotaType.WEEKLY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 15.0,
                        cycleDurationHours = 168.0
                    ),
                    TemplateQuota(
                        name = "Deep Research",
                        quotaType = QuotaType.ROLLING_WINDOW,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 10.0,
                        cycleDurationHours = 24.0
                    )
                )
            ),
            TemplateService(
                idKey = "antigravity",
                name = "Antigravity",
                category = "AI & Agent",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "5-hour quota",
                        quotaType = QuotaType.ROLLING_WINDOW,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 32.0,
                        cycleDurationHours = 5.0
                    ),
                    TemplateQuota(
                        name = "Weekly quota",
                        quotaType = QuotaType.WEEKLY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 58.0,
                        cycleDurationHours = 168.0
                    ),
                    TemplateQuota(
                        name = "AI credits",
                        quotaType = QuotaType.MONTHLY_CREDITS,
                        totalLimit = 1000.0,
                        unit = "credits",
                        usedAmount = 180.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "flow",
                name = "Flow",
                category = "Creative AI",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Monthly credits",
                        quotaType = QuotaType.MONTHLY_CREDITS,
                        totalLimit = 1000.0,
                        unit = "credits",
                        usedAmount = 320.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "flow_music",
                name = "Flow Music",
                category = "Creative Audio",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Monthly music credits",
                        quotaType = QuotaType.MONTHLY_CREDITS,
                        totalLimit = 10000.0,
                        unit = "credits",
                        usedAmount = 1580.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "notebooklm",
                name = "NotebookLM",
                category = "Research & Notes",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Daily limits",
                        quotaType = QuotaType.DAILY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 20.0,
                        cycleDurationHours = 24.0
                    ),
                    TemplateQuota(
                        name = "Audio Overviews",
                        quotaType = QuotaType.DAILY,
                        totalLimit = 50.0,
                        unit = "generations",
                        usedAmount = 8.0,
                        cycleDurationHours = 24.0
                    )
                )
            ),
            TemplateService(
                idKey = "ai_studio",
                name = "AI Studio",
                category = "Developer API",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Daily model RPM/TPM",
                        quotaType = QuotaType.DAILY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 45.0,
                        cycleDurationHours = 24.0
                    )
                )
            ),
            TemplateService(
                idKey = "jules",
                name = "Jules",
                category = "Coding Agent",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Coding tasks",
                        quotaType = QuotaType.DAILY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 15.0,
                        cycleDurationHours = 24.0
                    )
                )
            ),
            TemplateService(
                idKey = "gemini_code_assist",
                name = "Gemini Code Assist",
                category = "IDE Tooling",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "IDE suggestions",
                        quotaType = QuotaType.MONTHLY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 10.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "android_studio",
                name = "Android Studio",
                category = "IDE Tooling",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Studio bot queries",
                        quotaType = QuotaType.DAILY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 5.0,
                        cycleDurationHours = 24.0
                    )
                )
            ),
            TemplateService(
                idKey = "google_cloud",
                name = "Google Cloud",
                category = "Cloud Infrastructure",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Developer cloud credits",
                        quotaType = QuotaType.ONE_TIME_CREDITS,
                        totalLimit = 300.0,
                        unit = "USD",
                        usedAmount = 48.50,
                        cycleDurationHours = 2160.0
                    )
                )
            ),
            TemplateService(
                idKey = "storage",
                name = "Storage",
                category = "Capacity",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Google One Storage",
                        quotaType = QuotaType.CAPACITY,
                        totalLimit = 5.0,
                        unit = "TB",
                        usedAmount = 2.1,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "other_benefits",
                name = "Other Benefits",
                category = "Perks",
                defaultVisibility = VisibilityState.HIDDEN,
                quotas = listOf(
                    TemplateQuota(
                        name = "Partner Entitlements",
                        quotaType = QuotaType.ENTITLEMENT,
                        totalLimit = 1.0,
                        unit = "Active",
                        usedAmount = 0.0,
                        cycleDurationHours = 8760.0
                    )
                )
            )
        )
    )

    val GOOGLE_FREE = TemplatePlan(
        idKey = "google_free",
        name = "Google Free",
        description = "Standard Google account with baseline cloud services and standard Gemini limits",
        services = listOf(
            TemplateService(
                idKey = "gemini_free",
                name = "Gemini",
                category = "AI & Models",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Standard rate limit",
                        quotaType = QuotaType.ROLLING_WINDOW,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 30.0,
                        cycleDurationHours = 3.0
                    )
                )
            ),
            TemplateService(
                idKey = "google_drive",
                name = "Google Drive",
                category = "Cloud Storage",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Drive Storage",
                        quotaType = QuotaType.CAPACITY,
                        totalLimit = 15.0,
                        unit = "GB",
                        usedAmount = 8.4,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "google_photos",
                name = "Google Photos",
                category = "Cloud Storage",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Photo storage pool",
                        quotaType = QuotaType.CAPACITY,
                        totalLimit = 15.0,
                        unit = "GB",
                        usedAmount = 3.2,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "gmail",
                name = "Gmail",
                category = "Productivity",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Mailbox storage pool",
                        quotaType = QuotaType.CAPACITY,
                        totalLimit = 15.0,
                        unit = "GB",
                        usedAmount = 2.1,
                        cycleDurationHours = 8760.0
                    )
                )
            )
        )
    )

    val GITHUB_STUDENT = TemplatePlan(
        idKey = "github_student_pack",
        name = "GitHub Student Developer Pack",
        description = "Student pack with GitHub Pro, Copilot, Codespaces, cloud credits & developer tool licenses",
        services = listOf(
            TemplateService(
                idKey = "github_pro",
                name = "GitHub",
                category = "Developer Account",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Student Pro Status",
                        quotaType = QuotaType.ENTITLEMENT,
                        totalLimit = 1.0,
                        unit = "Active",
                        usedAmount = 0.0,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "copilot",
                name = "GitHub Copilot",
                category = "AI Coding",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "AI Code Completions",
                        quotaType = QuotaType.MONTHLY,
                        totalLimit = 100.0,
                        unit = "%",
                        usedAmount = 42.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "codespaces",
                name = "GitHub Codespaces",
                category = "Cloud Compute",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Core Hours",
                        quotaType = QuotaType.MONTHLY,
                        totalLimit = 60.0,
                        unit = "hours",
                        usedAmount = 18.5,
                        cycleDurationHours = 720.0
                    ),
                    TemplateQuota(
                        name = "Storage Limit",
                        quotaType = QuotaType.CAPACITY,
                        totalLimit = 15.0,
                        unit = "GB",
                        usedAmount = 4.2,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "cloud_credits",
                name = "Cloud Providers",
                category = "Cloud Credits",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "DigitalOcean / Azure credits",
                        quotaType = QuotaType.ONE_TIME_CREDITS,
                        totalLimit = 200.0,
                        unit = "USD",
                        usedAmount = 65.0,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "developer_tools",
                name = "Developer Tools",
                category = "IDE & Licenses",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "JetBrains / Termius / Canva Pro",
                        quotaType = QuotaType.ENTITLEMENT,
                        totalLimit = 1.0,
                        unit = "Active",
                        usedAmount = 0.0,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "learning_platforms",
                name = "Learning Platforms",
                category = "Education",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Frontend Masters & DataCamp",
                        quotaType = QuotaType.ENTITLEMENT,
                        totalLimit = 1.0,
                        unit = "Active",
                        usedAmount = 0.0,
                        cycleDurationHours = 4380.0
                    )
                )
            ),
            TemplateService(
                idKey = "partner_benefits",
                name = "Partner Benefits",
                category = "Perks",
                defaultVisibility = VisibilityState.HIDDEN,
                quotas = listOf(
                    TemplateQuota(
                        name = "Domain & Partner Perks",
                        quotaType = QuotaType.ENTITLEMENT,
                        totalLimit = 1.0,
                        unit = "Active",
                        usedAmount = 0.0,
                        cycleDurationHours = 8760.0
                    )
                )
            )
        )
    )

    val GITHUB_FREE = TemplatePlan(
        idKey = "github_free",
        name = "GitHub Free",
        description = "Standard GitHub account for open source and private repository hosting",
        services = listOf(
            TemplateService(
                idKey = "github_free_core",
                name = "GitHub",
                category = "Developer Account",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Repositories & Issues",
                        quotaType = QuotaType.ENTITLEMENT,
                        totalLimit = 1.0,
                        unit = "Unlimited",
                        usedAmount = 0.0,
                        cycleDurationHours = 8760.0
                    )
                )
            ),
            TemplateService(
                idKey = "github_actions",
                name = "GitHub Actions",
                category = "CI/CD",
                defaultVisibility = VisibilityState.SHOW,
                quotas = listOf(
                    TemplateQuota(
                        name = "Monthly build minutes",
                        quotaType = QuotaType.MONTHLY,
                        totalLimit = 2000.0,
                        unit = "mins",
                        usedAmount = 450.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "github_free_codespaces",
                name = "Codespaces",
                category = "Cloud Compute",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Monthly core-hours",
                        quotaType = QuotaType.MONTHLY,
                        totalLimit = 120.0,
                        unit = "hours",
                        usedAmount = 22.0,
                        cycleDurationHours = 720.0
                    )
                )
            ),
            TemplateService(
                idKey = "github_free_storage",
                name = "Packages & Storage",
                category = "Cloud Storage",
                defaultVisibility = VisibilityState.COLLAPSED,
                quotas = listOf(
                    TemplateQuota(
                        name = "Package storage",
                        quotaType = QuotaType.CAPACITY,
                        totalLimit = 500.0,
                        unit = "MB",
                        usedAmount = 120.0,
                        cycleDurationHours = 720.0
                    )
                )
            )
        )
    )

    val ALL_PROVIDERS: List<TemplateProvider> = listOf(
        TemplateProvider(
            idKey = "google",
            name = "Google",
            logoKey = "google",
            description = "Google AI Pro and Google Free subscription ecosystems",
            plans = listOf(GOOGLE_AI_PRO, GOOGLE_FREE)
        ),
        TemplateProvider(
            idKey = "github",
            name = "GitHub",
            logoKey = "github",
            description = "GitHub Student Developer Pack and GitHub Free tiers",
            plans = listOf(GITHUB_STUDENT, GITHUB_FREE)
        )
    )

    fun applyPreset(preset: UsagePreset, planIdKey: String, serviceKey: String): VisibilityState {
        return when (preset) {
            UsagePreset.DEVELOPER -> {
                when (serviceKey) {
                    "gemini", "antigravity", "notebooklm", "copilot", "codespaces", "github_actions", "github_pro" -> VisibilityState.SHOW
                    "other_benefits", "partner_benefits" -> VisibilityState.HIDDEN
                    else -> VisibilityState.COLLAPSED
                }
            }
            UsagePreset.RESEARCH -> {
                when (serviceKey) {
                    "gemini", "notebooklm", "deep_research", "learning_platforms", "storage" -> VisibilityState.SHOW
                    "other_benefits", "partner_benefits" -> VisibilityState.HIDDEN
                    else -> VisibilityState.COLLAPSED
                }
            }
            UsagePreset.CONTENT_CREATOR -> {
                when (serviceKey) {
                    "gemini", "flow", "flow_music", "storage" -> VisibilityState.SHOW
                    "other_benefits", "partner_benefits" -> VisibilityState.HIDDEN
                    else -> VisibilityState.COLLAPSED
                }
            }
            UsagePreset.GENERAL_AI -> {
                when (serviceKey) {
                    "gemini", "antigravity", "flow", "notebooklm", "copilot" -> VisibilityState.SHOW
                    "other_benefits", "partner_benefits" -> VisibilityState.HIDDEN
                    else -> VisibilityState.COLLAPSED
                }
            }
            UsagePreset.EVERYTHING -> VisibilityState.SHOW
            UsagePreset.CUSTOMIZE -> VisibilityState.SHOW
        }
    }
}
