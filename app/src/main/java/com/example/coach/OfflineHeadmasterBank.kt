package com.example.coach

import com.example.data.local.TaskEntity
import com.example.model.CoachLanguage
import com.example.model.TaskStatus

object OfflineHeadmasterBank {

    val canonicalBengaliWarnings = listOf(
        "আবার কি Facebook দেখতে এসেছ? তোমার কাজগুলো এখনো শেষ হয়নি। ফিরে যাও এবং কাজ শুরু করো।",
        "তুমি প্রতিদিন নতুন করে শুরু করো, কিন্তু মাঝপথে থেমে যাও। এবার অভ্যাস পরিবর্তন করো।",
        "তোমার ভবিষ্যৎ তৈরি হচ্ছে আজকের কাজ দিয়ে। এখনই Focus Mode চালু করো।",
        "আর পাঁচ মিনিট নয়। এখন কাজ শেষ করার সময়।"
    )

    val canonicalEnglishWarnings = listOf(
        "Distraction blocked. Your mandatory work is still unfinished. Return to your assigned task immediately.",
        "You keep restarting every 2–3 days and stopping halfway. Break that cycle today.",
        "Your career and websites are built by today's focused hours, not by Reels or Shorts.",
        "Not five more minutes. Finish your task first, earn your entertainment later."
    )

    fun blockingWarning(appLabel: String, language: CoachLanguage, pendingCount: Int): String {
        return when (language) {
            CoachLanguage.BENGALI ->
                "আবার কি $appLabel দেখতে এসেছ? তোমার $pendingCount টি কাজ এখনো বাকি। ফিরে যাও এবং এখনই কাজ শুরু করো।"
            CoachLanguage.ENGLISH ->
                "Back on $appLabel? You still have $pendingCount unfinished task(s). Return and execute now."
            CoachLanguage.BILINGUAL ->
                "আবার কি $appLabel দেখতে এসেছ? ($pendingCount tasks pending). Return to your assigned work immediately."
        }
    }

    fun buildOfflineDirective(
        language: CoachLanguage,
        tasks: List<TaskEntity>,
        todayFocusMinutes: Int,
        socialMinutes: Int,
        focusScore: Int
    ): String {
        val pending = tasks.filter { it.status != TaskStatus.COMPLETED.name }
        val mandatoryPending = pending.count { it.isMandatory }
        val nextTask = pending.firstOrNull()?.title ?: "your next growth milestone"

        return when (language) {
            CoachLanguage.BENGALI -> buildString {
                appendLine("শৃঙ্খলা আদেশ (Offline Headmaster):")
                appendLine("• তোমার আজকের Focus Score: $focusScore/100 | Focus সময়: $todayFocusMinutes মিনিট | সোশ্যাল মিডিয়া: $socialMinutes মিনিট।")
                if (pending.isNotEmpty()) {
                    appendLine("• এখনই '$nextTask' কাজটি শুরু করো। মোট ${pending.size} টি কাজ বাকি (বাধ্যতামূলক: $mandatoryPending টি)।")
                } else {
                    appendLine("• সব কাজ শেষ! এখন ওয়েবসাইট, পোর্টফোলিও বা ইংরেজি চর্চায় সময় দাও।")
                }
                append("• ${canonicalBengaliWarnings[(todayFocusMinutes + pending.size) % canonicalBengaliWarnings.size]}")
            }
            CoachLanguage.ENGLISH -> buildString {
                appendLine("HEADMASTER DIRECTIVE (Offline Engine):")
                appendLine("• Focus Score: $focusScore/100 | Focus: ${todayFocusMinutes}m | Social Media: ${socialMinutes}m.")
                if (pending.isNotEmpty()) {
                    appendLine("• Execute '$nextTask' immediately. ${pending.size} task(s) remain ($mandatoryPending mandatory).")
                } else {
                    appendLine("• Core queue clear. Advance website dev, portfolio, or English fluency.")
                }
                append("• ${canonicalEnglishWarnings[(todayFocusMinutes + pending.size) % canonicalEnglishWarnings.size]}")
            }
            CoachLanguage.BILINGUAL -> buildString {
                appendLine("আদেশ / DIRECTIVE (Offline Bilingual):")
                appendLine("• আজকের কাজ বাকি: ${pending.size} টি (Mandatory: $mandatoryPending) | Focus: ${todayFocusMinutes}m | Score: $focusScore/100.")
                appendLine("• এখনই '$nextTask' শুরু করো। তোমার ভবিষ্যৎ তৈরি হচ্ছে আজকের কাজ দিয়ে।")
                append("• Not five more minutes—finish responsibility first, entertainment later.")
            }
        }
    }
}
