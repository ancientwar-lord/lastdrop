package com.example.data.model

enum class VisibilityState {
    SHOW,
    COLLAPSED,
    HIDDEN
}

enum class QuotaType(val label: String) {
    ROLLING_WINDOW("Rolling Window (e.g. 5h)"),
    DAILY("Daily Limit"),
    WEEKLY("Weekly Limit"),
    MONTHLY("Monthly Limit"),
    MONTHLY_CREDITS("Monthly Credits"),
    ONE_TIME_CREDITS("One-Time / Purchased Credits"),
    CAPACITY("Storage / Capacity"),
    ENTITLEMENT("Entitlement / License"),
    UNKNOWN("Custom / Unknown")
}

enum class CycleStatus {
    ACTIVE,
    WAITING_CONFIRMATION,
    FINISHED,
    EXPIRED,
    CANCELLED
}

enum class UsageStatus(val label: String) {
    UNDERUTILIZING("Underutilizing"),
    ON_TRACK("On Track"),
    HIGH_USAGE("High Usage"),
    AT_RISK("At Risk of Exhaustion"),
    EXHAUSTED("Exhausted"),
    WAITING_CONFIRMATION("Awaiting Confirmation")
}

enum class CreditSource(val label: String) {
    INCLUDED("Included"),
    PURCHASED("Purchased"),
    BONUS("Bonus"),
    PROMOTIONAL("Promotional"),
    OTHER("Other")
}

enum class VerificationStatus {
    VERIFIED,
    USER_CONFIGURED,
    UNVERIFIED,
    UNKNOWN
}

enum class UsagePreset(val label: String, val description: String) {
    DEVELOPER("Developer / Coding", "Prioritizes Gemini, Antigravity, NotebookLM & coding tools"),
    RESEARCH("Research / Student", "Focuses on Gemini, NotebookLM, Deep Research & docs"),
    CONTENT_CREATOR("Content Creator", "Highlights Gemini, Flow & Flow Music creative credits"),
    GENERAL_AI("General AI User", "Balanced view of chat models, credits & daily usage"),
    EVERYTHING("Everything", "Shows all selected services directly on your dashboard"),
    CUSTOMIZE("Customize", "Choose exact visibility for each service")
}
