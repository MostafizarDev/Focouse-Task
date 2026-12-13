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

    fun blockingWarning(
        appLabel: String,
        language: CoachLanguage,
        pendingCount: Int,
        totalTaskCount: Int = pendingCount,
        timerActive: Boolean = false
    ): String {
        return when (language) {
            CoachLanguage.BENGALI -> when {
                timerActive ->
                    "এখন Focus Session চলছে! টাইমার শেষ না হওয়া পর্যন্ত $appLabel বন্ধ থাকবে। ফিরে যাও এবং মনোযোগ দাও।"
                pendingCount > 0 ->
                    "আবার কি $appLabel দেখতে এসেছ? তোমার $pendingCount টি কাজ এখনো বাকি। ফিরে যাও এবং এখনই কাজ শুরু করো।"
                totalTaskCount == 0 ->
                    "আজ এখনো কোনো কাজ যোগ করা হয়নি এবং Focus মিনিট জমা হয়নি। আগে একটি কাজ শেষ করো অথবা Focus Session চালাও।"
                else ->
                    "এখন $appLabel ব্যবহারের অনুমতি নেই। তোমার বিনোদন মিনিট বা নির্ধারিত সময় দেখে নাও।"
            }
            CoachLanguage.ENGLISH -> when {
                timerActive ->
                    "Focus Session is active. $appLabel stays blocked until your timer finishes."
                pendingCount > 0 ->
                    "Back on $appLabel? You still have $pendingCount unfinished task(s). Return and execute now."
                totalTaskCount == 0 ->
                    "No tasks added and 0 focus minutes earned today. Add and complete a task or finish a Focus Session first."
                else ->
                    "$appLabel is currently locked. Check your earned entertainment minutes or permitted hours."
            }
            CoachLanguage.BILINGUAL -> when {
                timerActive ->
                    "Focus Session চলছে — $appLabel blocked until timer finishes."
                pendingCount > 0 ->
                    "আবার কি $appLabel দেখতে এসেছ? ($pendingCount tasks pending). Return to your assigned work immediately."
                totalTaskCount == 0 ->
                    "আজ এখনো কোনো কাজ যোগ করা হয়নি। Add & complete a task or finish a Focus Session first."
                else ->
                    "$appLabel locked — check your entertainment balance or permitted hours."
            }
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

    fun routineAlarmCallout(
        title: String,
        description: String,
        hour: Int,
        minute: Int,
        language: CoachLanguage
    ): String {
        val time24 = "%02d:%02d".format(hour, minute)
        val bnPeriod = when {
            hour < 5 -> "রাত"
            hour < 12 -> "সকাল"
            hour < 16 -> "দুপুর"
            hour < 19 -> "বিকাল"
            else -> "রাত"
        }
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val minTextBn = if (minute == 0) "" else " $minute মিনিট"
        val bnTime = "$bnPeriod $hour12 টা$minTextBn"

        return when (language) {
            CoachLanguage.BENGALI ->
                "এখন সময় $bnTime। এখন তোমার '$title' করার সময়—$description। দেরি না করে এখনই কাজ শুরু করো!"
            CoachLanguage.ENGLISH ->
                "It is now $time24. Time for '$title' — $description. Move into action immediately!"
            CoachLanguage.BILINGUAL ->
                "এখন সময় $bnTime ($time24)। এখন তোমার '$title' করার সময়! $description — execute now!"
        }
    }

    private val morningMotivations = listOf(
        "অলসতা নয়, আজকের প্রতিটি ফোকাস মিনিটই তোমাকে সাধারণ থেকে অসাধারণ বানাবে। ফোন নয়, নিজের ভবিষ্যৎ গড়ো!" to
            "Discipline beats mood. Every focused block today builds the career and life you respect.",
        "তুমি যদি আজ নিজের সময়ের মালিক না হও, তবে রিলস আর শর্টস তোমার জীবন দখল করে নেবে। আজই জিতে দেখাও!" to
            "If you don't command your hours, algorithms will. Win this morning before checking distractions.",
        "সফল মানুষ আর ব্যর্থ মানুষের পার্থক্য হলো—সফল মানুষ মুড না থাকলেও কাজ শুরু করে। উঠে পড়ো এবং শুরু করো!" to
            "Winners execute even when they don't feel like it. Start your first task right now.",
        "২-৩ দিন পর আর থেমে যেও না। আজ এক ধাপ এগিয়ে যাও—ছোট কাজটাই বড় সাফল্যের ভিত্তি।" to
            "Break the 3-day quit cycle today. One solid focus sprint changes the entire momentum of your day.",
        "আগে দায়িত্ব, পরে বিনোদন। আজ নিজের ওপর গর্ব করার মতো অন্তত একটা বড় কাজ শেষ করে দেখাও!" to
            "Responsibility first, entertainment later. Finish one needle-moving milestone before noon."
    )

    fun dailyMotivationPair(dayIndex: Int): Pair<String, String> {
        val idx = (dayIndex.coerceAtLeast(0)) % morningMotivations.size
        return morningMotivations[idx]
    }

    fun buildMorningGreetingSpeech(
        language: CoachLanguage,
        pendingTasks: Int,
        streakDays: Int,
        dayIndex: Int,
        hour: Int
    ): String {
        val (bnQuote, enQuote) = dailyMotivationPair(dayIndex)
        val bnGreeting = when {
            hour < 12 -> "শুভ সকাল! Good Morning!"
            hour < 17 -> "শুভ দুপুর! সময় এখনো তোমার হাতে।"
            else -> "শুভ সন্ধ্যা! দিনের বাকি সময়টুকু কাজে লাগাও।"
        }
        val enGreeting = when {
            hour < 12 -> "Good Morning, Commander!"
            hour < 17 -> "Good Afternoon, Commander!"
            else -> "Good Evening, Commander!"
        }
        return when (language) {
            CoachLanguage.BENGALI ->
                "$bnGreeting তোমার বর্তমান স্ট্রিক $streakDays দিন এবং আজ $pendingTasks টি কাজ বাকি আছে। মনে রেখো—$bnQuote"
            CoachLanguage.ENGLISH ->
                "$enGreeting Your streak is $streakDays day(s) with $pendingTasks task(s) ahead. Remember: $enQuote"
            CoachLanguage.BILINGUAL ->
                "$bnGreeting $bnQuote ($pendingTasks tasks ahead — $enQuote)"
        }
    }
}
