package com.example.model

enum class DisciplineMode(val title: String, val subtitle: String) {
    NORMAL("Normal Mode", "Standard blocking during restricted hours and scheduled reminders"),
    STRICT("Strict Mode", "Default discipline: mandatory tasks, proof-gated unlocks, and frequent interventions"),
    DEEP_FOCUS("Deep Focus Mode", "Maximum lock during focus sessions; only essential phone/system apps allowed")
}

enum class CoachLanguage(val label: String, val bcp47Tag: String) {
    BENGALI("Bengali (বাংলা)", "bn-BD"),
    ENGLISH("English", "en-US"),
    BILINGUAL("Bilingual (বাংলা + English)", "bn-BD")
}

enum class BlockingLevel(val label: String) {
    STANDARD("Standard Schedule + Focus"),
    MAXIMUM_SUPPORTED("Maximum Supported (Always-On Guard)"),
    DEVICE_OWNER_ENHANCED("Device Owner Lock + Suspension")
}

enum class ProofSystemMode(val label: String) {
    MIXED("Mixed Proof (Screenshot + Note + Confirm)"),
    PHOTO_OR_SCREENSHOT("Visual Proof Required"),
    WRITTEN_REPORT("Written Completion Report"),
    FOCUS_SESSION("Focus Session + Confirm")
}

enum class TaskCategory(val label: String) {
    OFFICE_WORK("Office Work"),
    FREELANCING("Freelancing"),
    ENGLISH_LEARNING("English Learning"),
    WEBSITE_DEVELOPMENT("Website Development"),
    SKILL_DEVELOPMENT("Skill Development"),
    PERSONAL_DEVELOPMENT("Personal Development"),
    FAMILY("Family"),
    HEALTH("Health"),
    OTHER("Other")
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    OVERDUE("Overdue"),
    PAUSED("Paused")
}

enum class TaskPriority(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    CRITICAL("Critical", 4)
}

enum class ProofType(val label: String) {
    PHOTO("Photo Evidence"),
    SCREENSHOT("Screenshot Upload"),
    WRITTEN_REPORT("Written Completion Report"),
    FOCUS_SESSION("Focus Session Completion"),
    MANUAL_CONFIRMATION("Manual Confirmation")
}

enum class EnforcementHealthState(val badgeText: String) {
    PROTECTION_ACTIVE("PROTECTION ACTIVE"),
    PROTECTION_DEGRADED("PROTECTION DEGRADED"),
    PROTECTION_DISABLED("PROTECTION DISABLED")
}

enum class VoiceGenderPreference(val label: String) {
    AUTO("System Default"),
    FEMALE("Female (if available)"),
    MALE("Male (if available)")
}

enum class RecurrenceType(val label: String) {
    NONE("One-Time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly")
}
