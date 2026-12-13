package com.example.model

enum class DisciplineMode(val title: String, val subtitle: String) {
    NORMAL("Normal Mode", "Blocks only your selected distracting apps during Focus Timer & reminders"),
    STRICT("Mid Mode (Strict)", "Default discipline: blocks selected distracting apps, requires proof & focus unlocks"),
    DEEP_FOCUS("Hard Mode (Deep Focus)", "Maximum lock on selected distracting apps (no reward unlocks); work/bank apps stay safe")
}

enum class UiLanguage(val label: String, val shortLabel: String) {
    ENGLISH("English", "EN"),
    BANGLA("বাংলা (Bangla)", "বাংলা"),
    BANGLISH("Banglish", "Banglish")
}

enum class AppThemeStyle(val label: String, val accentHex: Long, val bgHex: Long, val isDark: Boolean) {
    MIDNIGHT_COMMANDER("Midnight Commander", 0xFF14B8A6, 0xFF0D1B2A, true),
    OCEAN_SLATE("Ocean Slate", 0xFF38BDF8, 0xFF0F172A, true),
    FOREST_NIGHT("Forest Obsidian", 0xFF22C55E, 0xFF0B1914, true),
    NATURAL_DAYLIGHT("Natural Mist", 0xFF0C7A61, 0xFFF3F6F4, false),
    WARM_SUNRISE("Warm Sunrise", 0xFFD97706, 0xFFFFFBF5, false)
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
