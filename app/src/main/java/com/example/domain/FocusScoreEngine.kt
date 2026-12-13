package com.example.domain

import com.example.data.local.DailyLogEntity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskEntity
import com.example.model.TaskStatus
import kotlin.math.roundToInt

data class FocusScoreBreakdown(
    val totalScore: Int,
    val taskCompletionPoints: Int, // max 45
    val focusTimePoints: Int,      // max 35
    val disciplinePoints: Int,     // max 20
    val overridePenalty: Int,
    val socialPenalty: Int,
    val explanation: String
)

object FocusScoreEngine {
    fun compute(
        tasks: List<TaskEntity>,
        todayFocusMinutes: Int,
        dailyFocusGoalMinutes: Int,
        socialMediaMinutes: Int,
        todayOverridesCount: Int,
        hasTodayDailyLog: Boolean
    ): FocusScoreBreakdown {
        val taskCompletionPoints = if (tasks.isEmpty()) {
            0
        } else {
            val totalWeight = tasks.sumOf { if (it.isMandatory) 2 else 1 }
            val completedWeight = tasks
                .filter { it.status == TaskStatus.COMPLETED.name }
                .sumOf { if (it.isMandatory) 2 else 1 }
            ((completedWeight.toDouble() / totalWeight.toDouble()) * 45.0).roundToInt().coerceIn(0, 45)
        }

        val goal = dailyFocusGoalMinutes.coerceAtLeast(30)
        val focusTimePoints = ((todayFocusMinutes.toDouble() / goal.toDouble()) * 35.0)
            .roundToInt()
            .coerceIn(0, 35)

        val baseDiscipline = 10 + (if (hasTodayDailyLog) 10 else 0)
        val overridePenalty = (todayOverridesCount * 7).coerceAtMost(15)
        val socialPenalty = ((socialMediaMinutes - 15).coerceAtLeast(0) / 10 * 2).coerceAtMost(10)
        val disciplinePoints = (baseDiscipline - overridePenalty - socialPenalty).coerceIn(0, 20)

        val total = (taskCompletionPoints + focusTimePoints + disciplinePoints).coerceIn(0, 100)
        val explanation = "Tasks $taskCompletionPoints/45 + Focus $focusTimePoints/35 + Discipline $disciplinePoints/20 " +
            "(Overrides -$overridePenalty, Social -$socialPenalty)"

        return FocusScoreBreakdown(
            totalScore = total,
            taskCompletionPoints = taskCompletionPoints,
            focusTimePoints = focusTimePoints,
            disciplinePoints = disciplinePoints,
            overridePenalty = overridePenalty,
            socialPenalty = socialPenalty,
            explanation = explanation
        )
    }

    fun calculateStreakDays(logs: List<DailyLogEntity>, sessions: List<FocusSessionEntity>): Int {
        val activeDates = buildSet {
            logs.forEach { if (it.focusedWorkMinutes > 0 || it.completedToday.isNotBlank()) add(it.dateKey) }
            sessions.filter { it.completed }.forEach { add(DateKeys.fromMillis(it.startedAtMillis)) }
        }
        if (activeDates.isEmpty()) return 0
        var streak = 0
        var cursor = DateKeys.today()
        if (!activeDates.contains(cursor)) {
            cursor = DateKeys.yesterday()
        }
        while (activeDates.contains(cursor)) {
            streak++
            cursor = DateKeys.previousDay(cursor)
        }
        return streak
    }

    fun countOverridesForDate(overrides: List<EmergencyOverrideEntity>, dateKey: String): Int {
        return overrides.count { DateKeys.fromMillis(it.createdAtMillis) == dateKey }
    }
}
