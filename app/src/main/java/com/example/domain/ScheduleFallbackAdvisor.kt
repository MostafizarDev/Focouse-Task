package com.example.domain

import com.example.data.local.ScheduleBlockEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateKeys {
    private val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun today(): String = formatter.format(Date())

    fun yesterday(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatter.format(cal.time)
    }

    fun fromMillis(millis: Long): String = formatter.format(Date(millis))

    fun previousDay(dateKey: String): String {
        val parsed = runCatching { formatter.parse(dateKey) }.getOrNull() ?: return yesterday()
        val cal = Calendar.getInstance().apply { time = parsed }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatter.format(cal.time)
    }

    fun lastNDays(days: Int): List<String> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<String>()
        for (i in (days - 1) downTo 0) {
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -i)
            result.add(formatter.format(copy.time))
        }
        return result
    }
}

object ScheduleFallbackAdvisor {
    val freelancingUnavailableAlternatives = listOf(
        "Website Development" to "Build or ship a landing page, full-stack feature, or deployment pipeline.",
        "Portfolio Development" to "Document recent engineering projects, case studies, and GitHub READMEs.",
        "English Practice" to "30m speaking + technical writing & vocabulary drill.",
        "Skill Development" to "Deep-dive Kotlin, Compose, System Design, or backend architecture."
    )

    fun hasScheduleConflict(
        existingBlocks: List<ScheduleBlockEntity>,
        startMinutesOfDay: Int,
        endMinutesOfDay: Int,
        ignoreBlockId: Long? = null
    ): ScheduleBlockEntity? {
        return existingBlocks.firstOrNull { block ->
            if (ignoreBlockId != null && block.id == ignoreBlockId) return@firstOrNull false
            if (!block.isCommitted) return@firstOrNull false
            val blockStart = block.startHour * 60 + block.startMinute
            val blockEnd = block.endHour * 60 + block.endMinute
            startMinutesOfDay < blockEnd && endMinutesOfDay > blockStart
        }
    }
}
