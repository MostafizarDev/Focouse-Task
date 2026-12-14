package com.example.coach

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.data.local.UserSettings
import com.example.domain.RewardIntegrityEngine
import com.example.model.CoachLanguage
import com.example.model.VoiceGenderPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale

data class TtsStatus(
    val ready: Boolean = false,
    val bengaliVoiceAvailable: Boolean = false,
    val englishVoiceAvailable: Boolean = false,
    val activeLocaleTag: String = "bn-BD",
    val statusDetail: String = "Initializing speech engine..."
)

class HeadmasterTtsManager private constructor(private val appContext: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private val _status = MutableStateFlow(TtsStatus())
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private var lastSpokenAtMillis = 0L

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(initStatus: Int) {
        val engine = tts ?: return
        if (initStatus != TextToSpeech.SUCCESS) {
            _status.value = TtsStatus(
                ready = false,
                statusDetail = "TextToSpeech engine unavailable on this device."
            )
            return
        }
        val bnBd = Locale("bn", "BD")
        val bnIn = Locale("bn", "IN")
        val bnSupported = engine.isLanguageAvailable(bnBd) >= TextToSpeech.LANG_AVAILABLE ||
            engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE
        val enSupported = engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE

        val chosen = when {
            engine.isLanguageAvailable(bnBd) >= TextToSpeech.LANG_AVAILABLE -> bnBd
            engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE -> bnIn
            else -> Locale.US
        }
        engine.language = chosen
        selectBestNaturalVoice(engine, chosen, VoiceGenderPreference.AUTO)
        _status.value = TtsStatus(
            ready = true,
            bengaliVoiceAvailable = bnSupported,
            englishVoiceAvailable = enSupported,
            activeLocaleTag = chosen.toLanguageTag(),
            statusDetail = if (bnSupported) {
                "Natural Bengali & English voice ready."
            } else {
                "Bengali voice pack not installed on device; using English until Bengali voice data is downloaded."
            }
        )
    }

    fun isAudioSafeForSpeech(settings: UserSettings): Boolean {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mode = audioManager.mode
        if (mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
        ) {
            return false
        }
        if (settings.quietHoursEnabled) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (RewardIntegrityEngine.isHourInWindow(hour, settings.quietHoursStartHour, settings.quietHoursEndHour)) {
                return false
            }
        }
        return true
    }

    fun speak(
        text: String,
        settings: UserSettings,
        forceBypassCooldown: Boolean = false
    ): Boolean {
        if (!settings.ttsEnabled && !forceBypassCooldown) return false
        val engine = tts ?: return false
        if (!_status.value.ready) return false
        if (!isAudioSafeForSpeech(settings) && !forceBypassCooldown) return false

        val now = System.currentTimeMillis()
        if (!forceBypassCooldown && now - lastSpokenAtMillis < 12_000L) return false
        lastSpokenAtMillis = now

        val desiredLocale = when (settings.ttsLanguage) {
            CoachLanguage.BENGALI -> {
                when {
                    engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE -> Locale("bn", "BD")
                    engine.isLanguageAvailable(Locale("bn", "IN")) >= TextToSpeech.LANG_AVAILABLE -> Locale("bn", "IN")
                    else -> Locale.US
                }
            }
            CoachLanguage.ENGLISH -> Locale.US
            CoachLanguage.BILINGUAL -> {
                val hasBengaliChars = text.any { it in '\u0980'..'\u09FF' }
                if (hasBengaliChars && _status.value.bengaliVoiceAvailable) {
                    when {
                        engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE -> Locale("bn", "BD")
                        else -> Locale("bn", "IN")
                    }
                } else {
                    Locale.US
                }
            }
        }

        engine.language = desiredLocale
        selectBestNaturalVoice(engine, desiredLocale, settings.ttsGenderPreference)

        // Calibrated warmth and natural cadence so Bengali/English voices don't rush or sound synthetic
        val paceMultiplier = if (desiredLocale.language == "bn") 0.92f else 0.97f
        val calibratedRate = (settings.ttsSpeechRate * paceMultiplier).coerceIn(0.62f, 1.45f)
        engine.setPitch(0.97f)
        engine.setSpeechRate(calibratedRate)

        val spokenText = sanitizeForNaturalSpeech(text, desiredLocale.language == "bn")
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.ttsVolume.coerceIn(0f, 1f))
        }
        engine.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, "fc_${now}")
        return true
    }

    private fun selectBestNaturalVoice(
        engine: TextToSpeech,
        locale: Locale,
        gender: VoiceGenderPreference
    ) {
        val voices = runCatching { engine.voices }.getOrNull() ?: return
        val matchingLocale = voices.filter { it.locale.language == locale.language }
        if (matchingLocale.isEmpty()) return

        val picked: Voice? = matchingLocale.maxByOrNull { voice ->
            var score = 0
            val lower = voice.name.lowercase()
            if (voice.locale.country.equals(locale.country, ignoreCase = true)) score += 30
            when {
                voice.quality >= Voice.QUALITY_VERY_HIGH -> score += 60
                voice.quality >= Voice.QUALITY_HIGH -> score += 42
                voice.quality >= Voice.QUALITY_NORMAL -> score += 18
            }
            if (!voice.isNetworkConnectionRequired) score += 20
            if (lower.contains("local") || lower.contains("network").not()) score += 6
            // Avoid legacy robotic synthesisers whenever Google neural voices are present
            if (lower.contains("espeak") || lower.contains("pico") || lower.contains("svox")) score -= 80
            // Prefer modern multi-speaker neural tags over legacy v1 voices
            if (lower.contains("-x-") || lower.contains("neural") || lower.contains("wavenet")) score += 25

            when (gender) {
                VoiceGenderPreference.FEMALE -> {
                    if (lower.contains("female") || lower.contains("-f-") || lower.contains("ban-l")) score += 45
                }
                VoiceGenderPreference.MALE -> {
                    if (lower.contains("male") || lower.contains("-m-") || lower.contains("bab-")) score += 45
                }
                VoiceGenderPreference.AUTO -> Unit
            }
            score
        }
        if (picked != null) {
            runCatching { engine.voice = picked }
        }
    }

    fun stop() {
        tts?.stop()
    }

    companion object {
        @Volatile
        private var INSTANCE: HeadmasterTtsManager? = null

        fun getInstance(context: Context): HeadmasterTtsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HeadmasterTtsManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        /**
         * Cleans UI formatting characters and expands shorthand units so TTS reads fluidly
         * like a real human rather than reading symbols aloud.
         */
        fun sanitizeForNaturalSpeech(raw: String, preferBengali: Boolean): String {
            var out = raw
                .replace("•", ", ")
                .replace("*", "")
                .replace("#", "")
                .replace("✓", "")
                .replace("—", ", ")
                .replace("|", ", ")
                .replace("\n", ". ")

            out = out.replace(Regex("(\\d+)\\s*/\\s*(\\d+)")) { match ->
                val a = match.groupValues[1]
                val b = match.groupValues[2]
                if (preferBengali) "$b এর মধ্যে $a" else "$a out of $b"
            }

            out = out.replace(Regex("\\b(\\d+)m\\b")) { match ->
                val mins = match.groupValues[1]
                if (preferBengali) "$mins মিনিট" else "$mins minutes"
            }

            // Collapse repeated punctuation/spaces into crisp human pauses
            out = out
                .replace(Regex("\\s*,\\s*,+"), ", ")
                .replace(Regex("\\.\\s*\\.+"), ".")
                .replace(Regex("\\s{2,}"), " ")
                .trim()

            return out
        }
    }
}
