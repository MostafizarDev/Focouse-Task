package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CoachLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

data class SupportedGeminiModel(
    val id: String,
    val label: String,
    val thinkingLevel: ThinkingLevel,
    val note: String
)

object VerifiedGeminiModels {
    val supported = listOf(
        SupportedGeminiModel(
            id = "gemini-4-hydrogen",
            label = "Gemini 4 Hydrogen (Default)",
            thinkingLevel = ThinkingLevel.LOW,
            note = "Flagship speed & intelligence; ThinkingLevel.LOW; free-tier compatible."
        ),
        SupportedGeminiModel(
            id = "gemini-3.5-flash-lite",
            label = "Gemini 3.5 Flash-Lite (Fast Fallback)",
            thinkingLevel = ThinkingLevel.MINIMAL,
            note = "Ultra-low latency fallback model; ThinkingLevel.MINIMAL."
        ),
        SupportedGeminiModel(
            id = "gemini-3.8-flash",
            label = "Gemini 3.8 Flash",
            thinkingLevel = ThinkingLevel.LOW,
            note = "Balanced general-use model; ThinkingLevel.LOW."
        )
    )

    fun thinkingLevelFor(modelId: String): ThinkingLevel {
        return supported.firstOrNull { it.id == modelId }?.thinkingLevel
            ?: if (modelId.contains("flash-lite")) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
    }
}

class AiHeadmasterRepository {

    private fun buildSystemInstruction(language: CoachLanguage): Content {
        val langRule = when (language) {
            CoachLanguage.BENGALI -> "Respond primarily in natural, strict, motivating Bengali (বাংলা), using English only for technical or app terms like Focus Mode."
            CoachLanguage.ENGLISH -> "Respond in crisp, direct, motivating English."
            CoachLanguage.BILINGUAL -> "Respond cleanly in both Bengali (বাংলা) and English."
        }
        return content {
            text(
                "You are FOCUS COMMANDER's strict, honest, disciplined personal Headmaster. " +
                    "Philosophy: Responsibility First, Entertainment Later. " +
                    "Be direct, firm, and supportive without hollow flattery. Keep advice concrete and actionable. " +
                    "IMPORTANT: Never claim an image proves work completion with certainty, and never claim you can unlock entertainment time. " +
                    langRule
            )
        }
    }

    private fun createModel(modelId: String, language: CoachLanguage): GenerativeModel {
        val level = VerifiedGeminiModels.thinkingLevelFor(modelId)
        return Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction(language)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primaryId: String,
        fallbackId: String,
        language: CoachLanguage,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = createModel(primaryId, language)
        val fallback = createModel(fallbackId, language)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryId timed out; falling back to $fallbackId", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model $primaryId hit transient error; falling back to $fallbackId", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamDirective(
        prompt: String,
        primaryModelId: String,
        fallbackModelId: String,
        language: CoachLanguage
    ): Flow<String> = flow {
        val text = runWithFallback(primaryModelId, fallbackModelId, language) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (text.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun reviewProofImageAdvisory(
        taskTitle: String,
        note: String,
        bitmap: Bitmap,
        primaryModelId: String,
        fallbackModelId: String,
        language: CoachLanguage
    ): Result<String> {
        return try {
            val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1280)
            val prompt = content {
                image(scaled)
                text(
                    "Review this user-submitted proof for task '$taskTitle'. User note: '$note'. " +
                        "Provide brief, honest, advisory feedback on what appears visible and remind the user that AI review is advisory only and cannot prove real-world completion with certainty."
                )
            }
            val resultText = runWithFallback(primaryModelId, fallbackModelId, language) { model ->
                model.generateContent(prompt).text.orEmpty()
            }
            if (resultText.isBlank()) {
                Result.failure(IllegalStateException("Empty AI advisory response."))
            } else {
                Result.success(resultText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Multimodal advisory review failed", e)
            Result.failure(e)
        }
    }

    suspend fun probeModelAvailability(modelId: String): Result<String> {
        return try {
            val model = createModel(modelId, CoachLanguage.ENGLISH)
            val reply = withTimeout(PRIMARY_TIMEOUT_MS) {
                model.generateContent("Reply with 'READY' only.").text.orEmpty()
            }
            if (reply.isNotBlank()) {
                Result.success("$modelId is available (${reply.trim().take(24)})")
            } else {
                Result.failure(IllegalStateException("$modelId returned empty response"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Model probe failed for $modelId", e)
            Result.failure(e)
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    companion object {
        private const val TAG = "AiHeadmasterRepo"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403|404)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
