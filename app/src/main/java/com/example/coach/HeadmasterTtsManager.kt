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
        _status.value = TtsStatus(
            ready = true,
            bengaliVoiceAvailable = bnSupported,
            englishVoiceAvailable = enSupported,
            activeLocaleTag = chosen.toLanguageTag(),
            statusDetail = if (bnSupported) {
                "Bengali & English Headmaster voice ready."
            } else {
                "Bengali TTS voice pack not installed on device; using English fallback until Bengali voice data is installed."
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
                    Locale("bn", "BD")
                } else {
                    Locale.US
                }
            }
        }

        engine.language = desiredLocale
        applyVoiceGender(engine, desiredLocale, settings.ttsGenderPreference)
        engine.setSpeechRate(settings.ttsSpeechRate.coerceIn(0.6f, 1.6f))

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.ttsVolume.coerceIn(0f, 1f))
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "fc_${now}")
        return true
    }

    private fun applyVoiceGender(
        engine: TextToSpeech,
        locale: Locale,
        gender: VoiceGenderPreference
    ) {
        if (gender == VoiceGenderPreference.AUTO) return
        val voices = runCatching { engine.voices }.getOrNull() ?: return
        val matchingLocale = voices.filter { it.locale.language == locale.language }
        val targetHint = if (gender == VoiceGenderPreference.FEMALE) "female" else "male"
        val picked: Voice? = matchingLocale.firstOrNull { voice ->
            voice.name.lowercase().contains(targetHint) ||
                (gender == VoiceGenderPreference.FEMALE && voice.name.lowercase().contains("-f-")) ||
                (gender == VoiceGenderPreference.MALE && voice.name.lowercase().contains("-m-"))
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
    }
}
