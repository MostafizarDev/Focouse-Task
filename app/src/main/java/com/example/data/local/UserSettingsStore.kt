package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BlockingLevel
import com.example.model.CoachLanguage
import com.example.model.DisciplineMode
import com.example.model.ProofSystemMode
import com.example.model.VoiceGenderPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_commander_settings"
)

data class UserSettings(
    val onboardingConfirmed: Boolean = false,
    val disciplineMode: DisciplineMode = DisciplineMode.STRICT,
    val coachLanguage: CoachLanguage = CoachLanguage.BENGALI,
    val ttsLanguage: CoachLanguage = CoachLanguage.BENGALI,
    val blockingLevel: BlockingLevel = BlockingLevel.MAXIMUM_SUPPORTED,
    val proofSystemMode: ProofSystemMode = ProofSystemMode.MIXED,
    val ttsEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val ttsVolume: Float = 0.9f,
    val ttsGenderPreference: VoiceGenderPreference = VoiceGenderPreference.AUTO,
    val quietHoursEnabled: Boolean = true,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 6,
    val repeatReminderIntervalMinutes: Int = 15,
    val focusMinutesPerRewardBlock: Int = 60,
    val rewardMinutesPerBlock: Int = 10,
    val mandatoryTasksBonusMinutes: Int = 15,
    val maxDailyEntertainmentMinutes: Int = 45,
    val maxEntertainmentSessionMinutes: Int = 15,
    val permittedEntertainmentStartHour: Int = 19,
    val permittedEntertainmentEndHour: Int = 22,
    val blockingScheduleEnabled: Boolean = true,
    val blockingStartHour: Int = 7,
    val blockingEndHour: Int = 23,
    val dailyFocusGoalMinutes: Int = 180,
    val primaryGeminiModel: String = "gemini-4-hydrogen",
    val fallbackGeminiModel: String = "gemini-3.5-flash-lite",
    val offlineCoachOnly: Boolean = false,
    val deviceOwnerConfirmed: Boolean = false,
    val cloudSyncEnabled: Boolean = false,
    val lastCloudSyncAtMillis: Long = 0L
)

class UserSettingsStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_CONFIRMED = booleanPreferencesKey("onboarding_confirmed")
        val DISCIPLINE_MODE = stringPreferencesKey("discipline_mode")
        val COACH_LANGUAGE = stringPreferencesKey("coach_language")
        val TTS_LANGUAGE = stringPreferencesKey("tts_language")
        val BLOCKING_LEVEL = stringPreferencesKey("blocking_level")
        val PROOF_SYSTEM_MODE = stringPreferencesKey("proof_system_mode")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_VOLUME = floatPreferencesKey("tts_volume")
        val TTS_GENDER = stringPreferencesKey("tts_gender")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val REMINDER_INTERVAL_MIN = intPreferencesKey("reminder_interval_min")
        val FOCUS_MIN_PER_BLOCK = intPreferencesKey("focus_min_per_block")
        val REWARD_MIN_PER_BLOCK = intPreferencesKey("reward_min_per_block")
        val MANDATORY_BONUS_MIN = intPreferencesKey("mandatory_bonus_min")
        val MAX_DAILY_ENT_MIN = intPreferencesKey("max_daily_ent_min")
        val MAX_SESSION_ENT_MIN = intPreferencesKey("max_session_ent_min")
        val PERMITTED_ENT_START = intPreferencesKey("permitted_ent_start")
        val PERMITTED_ENT_END = intPreferencesKey("permitted_ent_end")
        val BLOCKING_SCHEDULE_ENABLED = booleanPreferencesKey("blocking_schedule_enabled")
        val BLOCKING_START_HOUR = intPreferencesKey("blocking_start_hour")
        val BLOCKING_END_HOUR = intPreferencesKey("blocking_end_hour")
        val DAILY_FOCUS_GOAL = intPreferencesKey("daily_focus_goal")
        val PRIMARY_GEMINI_MODEL = stringPreferencesKey("primary_gemini_model")
        val FALLBACK_GEMINI_MODEL = stringPreferencesKey("fallback_gemini_model")
        val OFFLINE_COACH_ONLY = booleanPreferencesKey("offline_coach_only")
        val DEVICE_OWNER_CONFIRMED = booleanPreferencesKey("device_owner_confirmed")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val LAST_CLOUD_SYNC_AT = longPreferencesKey("last_cloud_sync_at")
    }

    val settingsFlow: Flow<UserSettings> = context.userSettingsDataStore.data.map { prefs ->
        UserSettings(
            onboardingConfirmed = prefs[Keys.ONBOARDING_CONFIRMED] ?: false,
            disciplineMode = enumOrDefault(prefs[Keys.DISCIPLINE_MODE], DisciplineMode.STRICT),
            coachLanguage = enumOrDefault(prefs[Keys.COACH_LANGUAGE], CoachLanguage.BENGALI),
            ttsLanguage = enumOrDefault(prefs[Keys.TTS_LANGUAGE], CoachLanguage.BENGALI),
            blockingLevel = enumOrDefault(prefs[Keys.BLOCKING_LEVEL], BlockingLevel.MAXIMUM_SUPPORTED),
            proofSystemMode = enumOrDefault(prefs[Keys.PROOF_SYSTEM_MODE], ProofSystemMode.MIXED),
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
            ttsVolume = prefs[Keys.TTS_VOLUME] ?: 0.9f,
            ttsGenderPreference = enumOrDefault(prefs[Keys.TTS_GENDER], VoiceGenderPreference.AUTO),
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietHoursStartHour = prefs[Keys.QUIET_START_HOUR] ?: 23,
            quietHoursEndHour = prefs[Keys.QUIET_END_HOUR] ?: 6,
            repeatReminderIntervalMinutes = prefs[Keys.REMINDER_INTERVAL_MIN] ?: 15,
            focusMinutesPerRewardBlock = prefs[Keys.FOCUS_MIN_PER_BLOCK] ?: 60,
            rewardMinutesPerBlock = prefs[Keys.REWARD_MIN_PER_BLOCK] ?: 10,
            mandatoryTasksBonusMinutes = prefs[Keys.MANDATORY_BONUS_MIN] ?: 15,
            maxDailyEntertainmentMinutes = prefs[Keys.MAX_DAILY_ENT_MIN] ?: 45,
            maxEntertainmentSessionMinutes = prefs[Keys.MAX_SESSION_ENT_MIN] ?: 15,
            permittedEntertainmentStartHour = prefs[Keys.PERMITTED_ENT_START] ?: 19,
            permittedEntertainmentEndHour = prefs[Keys.PERMITTED_ENT_END] ?: 22,
            blockingScheduleEnabled = prefs[Keys.BLOCKING_SCHEDULE_ENABLED] ?: true,
            blockingStartHour = prefs[Keys.BLOCKING_START_HOUR] ?: 7,
            blockingEndHour = prefs[Keys.BLOCKING_END_HOUR] ?: 23,
            dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL] ?: 180,
            primaryGeminiModel = prefs[Keys.PRIMARY_GEMINI_MODEL] ?: "gemini-4-hydrogen",
            fallbackGeminiModel = prefs[Keys.FALLBACK_GEMINI_MODEL] ?: "gemini-3.5-flash-lite",
            offlineCoachOnly = prefs[Keys.OFFLINE_COACH_ONLY] ?: false,
            deviceOwnerConfirmed = prefs[Keys.DEVICE_OWNER_CONFIRMED] ?: false,
            cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: false,
            lastCloudSyncAtMillis = prefs[Keys.LAST_CLOUD_SYNC_AT] ?: 0L
        )
    }

    suspend fun confirmOnboardingStrictDefaults() {
        context.userSettingsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_CONFIRMED] = true
            prefs[Keys.DISCIPLINE_MODE] = DisciplineMode.STRICT.name
            prefs[Keys.COACH_LANGUAGE] = CoachLanguage.BENGALI.name
            prefs[Keys.TTS_LANGUAGE] = CoachLanguage.BENGALI.name
            prefs[Keys.BLOCKING_LEVEL] = BlockingLevel.MAXIMUM_SUPPORTED.name
            prefs[Keys.PROOF_SYSTEM_MODE] = ProofSystemMode.MIXED.name
        }
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.userSettingsDataStore.edit { prefs ->
            val current = UserSettings(
                onboardingConfirmed = prefs[Keys.ONBOARDING_CONFIRMED] ?: false,
                disciplineMode = enumOrDefault(prefs[Keys.DISCIPLINE_MODE], DisciplineMode.STRICT),
                coachLanguage = enumOrDefault(prefs[Keys.COACH_LANGUAGE], CoachLanguage.BENGALI),
                ttsLanguage = enumOrDefault(prefs[Keys.TTS_LANGUAGE], CoachLanguage.BENGALI),
                blockingLevel = enumOrDefault(prefs[Keys.BLOCKING_LEVEL], BlockingLevel.MAXIMUM_SUPPORTED),
                proofSystemMode = enumOrDefault(prefs[Keys.PROOF_SYSTEM_MODE], ProofSystemMode.MIXED),
                ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
                ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
                ttsVolume = prefs[Keys.TTS_VOLUME] ?: 0.9f,
                ttsGenderPreference = enumOrDefault(prefs[Keys.TTS_GENDER], VoiceGenderPreference.AUTO),
                quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
                quietHoursStartHour = prefs[Keys.QUIET_START_HOUR] ?: 23,
                quietHoursEndHour = prefs[Keys.QUIET_END_HOUR] ?: 6,
                repeatReminderIntervalMinutes = prefs[Keys.REMINDER_INTERVAL_MIN] ?: 15,
                focusMinutesPerRewardBlock = prefs[Keys.FOCUS_MIN_PER_BLOCK] ?: 60,
                rewardMinutesPerBlock = prefs[Keys.REWARD_MIN_PER_BLOCK] ?: 10,
                mandatoryTasksBonusMinutes = prefs[Keys.MANDATORY_BONUS_MIN] ?: 15,
                maxDailyEntertainmentMinutes = prefs[Keys.MAX_DAILY_ENT_MIN] ?: 45,
                maxEntertainmentSessionMinutes = prefs[Keys.MAX_SESSION_ENT_MIN] ?: 15,
                permittedEntertainmentStartHour = prefs[Keys.PERMITTED_ENT_START] ?: 19,
                permittedEntertainmentEndHour = prefs[Keys.PERMITTED_ENT_END] ?: 22,
                blockingScheduleEnabled = prefs[Keys.BLOCKING_SCHEDULE_ENABLED] ?: true,
                blockingStartHour = prefs[Keys.BLOCKING_START_HOUR] ?: 7,
                blockingEndHour = prefs[Keys.BLOCKING_END_HOUR] ?: 23,
                dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL] ?: 180,
                primaryGeminiModel = prefs[Keys.PRIMARY_GEMINI_MODEL] ?: "gemini-4-hydrogen",
                fallbackGeminiModel = prefs[Keys.FALLBACK_GEMINI_MODEL] ?: "gemini-3.5-flash-lite",
                offlineCoachOnly = prefs[Keys.OFFLINE_COACH_ONLY] ?: false,
                deviceOwnerConfirmed = prefs[Keys.DEVICE_OWNER_CONFIRMED] ?: false,
                cloudSyncEnabled = prefs[Keys.CLOUD_SYNC_ENABLED] ?: false,
                lastCloudSyncAtMillis = prefs[Keys.LAST_CLOUD_SYNC_AT] ?: 0L
            )
            val next = transform(current)
            prefs[Keys.ONBOARDING_CONFIRMED] = next.onboardingConfirmed
            prefs[Keys.DISCIPLINE_MODE] = next.disciplineMode.name
            prefs[Keys.COACH_LANGUAGE] = next.coachLanguage.name
            prefs[Keys.TTS_LANGUAGE] = next.ttsLanguage.name
            prefs[Keys.BLOCKING_LEVEL] = next.blockingLevel.name
            prefs[Keys.PROOF_SYSTEM_MODE] = next.proofSystemMode.name
            prefs[Keys.TTS_ENABLED] = next.ttsEnabled
            prefs[Keys.TTS_SPEECH_RATE] = next.ttsSpeechRate
            prefs[Keys.TTS_VOLUME] = next.ttsVolume
            prefs[Keys.TTS_GENDER] = next.ttsGenderPreference.name
            prefs[Keys.QUIET_HOURS_ENABLED] = next.quietHoursEnabled
            prefs[Keys.QUIET_START_HOUR] = next.quietHoursStartHour
            prefs[Keys.QUIET_END_HOUR] = next.quietHoursEndHour
            prefs[Keys.REMINDER_INTERVAL_MIN] = next.repeatReminderIntervalMinutes
            prefs[Keys.FOCUS_MIN_PER_BLOCK] = next.focusMinutesPerRewardBlock
            prefs[Keys.REWARD_MIN_PER_BLOCK] = next.rewardMinutesPerBlock
            prefs[Keys.MANDATORY_BONUS_MIN] = next.mandatoryTasksBonusMinutes
            prefs[Keys.MAX_DAILY_ENT_MIN] = next.maxDailyEntertainmentMinutes
            prefs[Keys.MAX_SESSION_ENT_MIN] = next.maxEntertainmentSessionMinutes
            prefs[Keys.PERMITTED_ENT_START] = next.permittedEntertainmentStartHour
            prefs[Keys.PERMITTED_ENT_END] = next.permittedEntertainmentEndHour
            prefs[Keys.BLOCKING_SCHEDULE_ENABLED] = next.blockingScheduleEnabled
            prefs[Keys.BLOCKING_START_HOUR] = next.blockingStartHour
            prefs[Keys.BLOCKING_END_HOUR] = next.blockingEndHour
            prefs[Keys.DAILY_FOCUS_GOAL] = next.dailyFocusGoalMinutes
            prefs[Keys.PRIMARY_GEMINI_MODEL] = next.primaryGeminiModel
            prefs[Keys.FALLBACK_GEMINI_MODEL] = next.fallbackGeminiModel
            prefs[Keys.OFFLINE_COACH_ONLY] = next.offlineCoachOnly
            prefs[Keys.DEVICE_OWNER_CONFIRMED] = next.deviceOwnerConfirmed
            prefs[Keys.CLOUD_SYNC_ENABLED] = next.cloudSyncEnabled
            prefs[Keys.LAST_CLOUD_SYNC_AT] = next.lastCloudSyncAtMillis
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }
}
