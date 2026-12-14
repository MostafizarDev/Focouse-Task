package com.example.coach

import com.example.data.local.TaskEntity
import com.example.model.CoachLanguage
import com.example.model.TaskStatus

object OfflineHeadmasterBank {

    val canonicalBengaliWarnings = listOf(
        "আবার কি ফেসবুকে চলে এলে? তোমার জরুরি কাজটা কিন্তু এখনো বাকি। চলো, এখনই কাজে ফিরে যাই।",
        "প্রতিবার দুই-তিন দিন পর থেমে গেলে চলবে না। আজ অভ্যাসটা বদলে ফেলো, তুমি নিশ্চয়ই পারবে।",
        "আজকের প্রতিটি মনোযোগী মিনিটই তোমার আগামী দিনের সাফল্য গড়বে। চলো, এখন ফোকাস শুরু করি।",
        "আর পাঁচ মিনিট পরে নয়, এখনই সময় কাজটা শেষ করার।"
    )

    val canonicalEnglishWarnings = listOf(
        "Distraction blocked. Your important work is still unfinished. Let's get back on track right now.",
        "Don't stop halfway after a couple of days. Break that habit today and finish strong.",
        "Every focused minute today builds the career and future you want, not endless scrolling.",
        "Not five more minutes. Finish your priority task first, and enjoy your break guilt-free later."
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
                    "এখন ফোকাস সেশন চলছে। টাইমার শেষ না হওয়া পর্যন্ত $appLabel বন্ধ থাকবে। মনোযোগ দিয়ে কাজটা শেষ করো।"
                pendingCount > 0 ->
                    "আবার কি $appLabel দেখতে এলে? তোমার $pendingCount টা কাজ এখনো বাকি আছে। চলো, আগে কাজগুলো শেষ করি।"
                totalTaskCount == 0 ->
                    "আজ এখনো কোনো কাজ যোগ করা হয়নি আর ফোকাস মিনিটও জমা হয়নি। আগে একটা কাজ শেষ করো অথবা ফোকাস সেশন চালাও।"
                else ->
                    "এই মুহূর্তে $appLabel ব্যবহারের অনুমতি নেই। তোমার বিনোদনের সময় বা নির্ধারিত ঘণ্টা দেখে নাও।"
            }
            CoachLanguage.ENGLISH -> when {
                timerActive ->
                    "Your Focus Session is running right now. $appLabel stays paused until the timer ends."
                pendingCount > 0 ->
                    "Back on $appLabel? You still have $pendingCount unfinished task(s). Let's knock them out first."
                totalTaskCount == 0 ->
                    "No tasks added and zero focus minutes logged yet today. Finish a task or a Focus Session first."
                else ->
                    "$appLabel is currently locked. Check your earned reward minutes or evening schedule."
            }
            CoachLanguage.BILINGUAL -> when {
                timerActive ->
                    "এখন Focus Session চলছে, তাই timer শেষ না হওয়া পর্যন্ত $appLabel বন্ধ থাকবে।"
                pendingCount > 0 ->
                    "আবার $appLabel open করলে? এখনো $pendingCount টা Task বাকি আছে, আগে ওইটা complete করো।"
                totalTaskCount == 0 ->
                    "আজ এখনো কোনো Task add করা হয়নি। আগে একটা Task বা Focus Session complete করো।"
                else ->
                    "$appLabel এখন lock আছে। তোমার earned reward minutes বা time window দেখে নাও।"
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
        val nextTask = pending.firstOrNull()?.title ?: "তোমার পরের গুরুত্বপূর্ণ কাজ"

        return when (language) {
            CoachLanguage.BENGALI -> buildString {
                appendLine("শোনো, আজকের অবস্থাটা এক নজরে দেখে নিই।")
                appendLine("তোমার আজকের ফোকাস স্কোর $focusScore। মোট ফোকাস করেছ $todayFocusMinutes মিনিট, আর সোশ্যাল মিডিয়ায় গেছে $socialMinutes মিনিট।")
                if (pending.isNotEmpty()) {
                    appendLine("এখন '$nextTask' কাজটা দিয়ে শুরু করো। এখনো ${pending.size} টি কাজ বাকি, যার মধ্যে $mandatoryPending টি বাধ্যতামূলক।")
                } else {
                    appendLine("দারুণ করেছ, সব কাজ শেষ! এখন ওয়েবসাইট, পোর্টফোলিও বা ইংরেজি চর্চায় একটু বাড়তি সময় দিতে পারো।")
                }
                append(canonicalBengaliWarnings[(todayFocusMinutes + pending.size) % canonicalBengaliWarnings.size])
            }
            CoachLanguage.ENGLISH -> buildString {
                appendLine("Here is your quick progress check:")
                appendLine("Focus Score is $focusScore out of 100. You've focused for $todayFocusMinutes minutes, with $socialMinutes minutes on social apps.")
                if (pending.isNotEmpty()) {
                    appendLine("Start right now with '$nextTask'. ${pending.size} task(s) are left, including $mandatoryPending mandatory.")
                } else {
                    appendLine("Great job, your core queue is clear! Put some extra time into your portfolio or English practice.")
                }
                append(canonicalEnglishWarnings[(todayFocusMinutes + pending.size) % canonicalEnglishWarnings.size])
            }
            CoachLanguage.BILINGUAL -> buildString {
                appendLine("আজকের Progress check দেখে নিই।")
                appendLine("তোমার Focus Score এখন $focusScore, Focus করেছ $todayFocusMinutes মিনিট আর Social apps এ গেছে $socialMinutes মিনিট।")
                if (pending.isNotEmpty()) {
                    appendLine("এখন '$nextTask' Task টা শুরু করো। মোট ${pending.size} টি Task বাকি, যার মধ্যে $mandatoryPending টি Mandatory।")
                } else {
                    appendLine("দারুণ, সব Task শেষ! এখন Portfolio বা English practice এ সময় দাও।")
                }
                append("আগে দায়িত্ব শেষ করো, তারপর নিশ্চিন্তে Break নাও।")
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
                "এখন সময় $bnTime। এখন তোমার '$title' করার সময় হয়েছে। $description। চলো, দেরি না করে কাজটা শুরু করি।"
            CoachLanguage.ENGLISH ->
                "It's $time24 now. Time for '$title', $description. Let's get started right away!"
            CoachLanguage.BILINGUAL ->
                "এখন সময় $bnTime। তোমার '$title' এর Routine শুরু হয়েছে। $description। দেরি না করে এখনই start করো।"
        }
    }

    private val morningMotivations = listOf(
        "অলসতা নয়, আজকের প্রতিটি ফোকাস মিনিটই তোমাকে সাধারণ থেকে অসাধারণ বানাবে। ফোন নয়, নিজের ভবিষ্যৎ গড়ো।" to
            "Discipline beats mood. Every focused block today builds the career and life you respect.",
        "তুমি যদি আজ নিজের সময়ের মালিক না হও, তবে রিলস আর শর্টস তোমার সময় কেড়ে নেবে। আজই জিতে দেখাও।" to
            "If you don't command your hours, algorithms will. Win this morning before checking distractions.",
        "সফল মানুষ মুড না থাকলেও কাজ শুরু করে দেয়। তুমিও উঠে পড়ো, প্রথম কাজটাই আসল।" to
            "Winners execute even when they don't feel like it. Start your first task right now.",
        "দুই-তিন দিন পর আর থেমে যেও না। আজ এক ধাপ এগিয়ে যাও, ছোট কাজটাই বড় সাফল্যের ভিত্তি।" to
            "Break the 3-day quit cycle today. One solid focus sprint changes the entire momentum of your day.",
        "আগে দায়িত্ব, পরে বিনোদন। আজ নিজের ওপর গর্ব করার মতো অন্তত একটা বড় কাজ শেষ করে দেখাও।" to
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
            hour < 12 -> "শুভ সকাল!"
            hour < 17 -> "শুভ দুপুর, সময় এখনো তোমার হাতেই আছে।"
            else -> "শুভ সন্ধ্যা, দিনের বাকি সময়টুকু ভালোভাবে কাজে লাগাও।"
        }
        val enGreeting = when {
            hour < 12 -> "Good Morning!"
            hour < 17 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
        return when (language) {
            CoachLanguage.BENGALI ->
                "$bnGreeting তোমার ধারাবাহিকতা এখন $streakDays দিনের, আর আজ $pendingTasks টি কাজ বাকি আছে। মনে রেখো, $bnQuote"
            CoachLanguage.ENGLISH ->
                "$enGreeting Your streak is at $streakDays day(s), with $pendingTasks task(s) ahead. Remember, $enQuote"
            CoachLanguage.BILINGUAL ->
                "$bnGreeting তোমার Streak এখন $streakDays দিনের, আর আজ $pendingTasks টা Task বাকি আছে। $bnQuote"
        }
    }
}
