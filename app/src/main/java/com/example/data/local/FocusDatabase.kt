package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        FocusSessionEntity::class,
        AppUsageRecordEntity::class,
        BlockedAppEntity::class,
        ProofRecordEntity::class,
        RewardLedgerEntity::class,
        DailyLogEntity::class,
        DisciplineNotificationEntity::class,
        ScheduleBlockEntity::class,
        EmergencyOverrideEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun proofAndRewardDao(): ProofAndRewardDao
    abstract fun dailyLogAndScheduleDao(): DailyLogAndScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: FocusDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE schedule_blocks ADD COLUMN alarmEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE schedule_blocks ADD COLUMN completedDateKey TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): FocusDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FocusDatabase::class.java,
                    "focus_commander.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedCallback(private val appContext: Context) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val database = getInstance(appContext)
                    database.dailyLogAndScheduleDao().insertScheduleBlocks(defaultScheduleBlocks())
                    database.blockedAppDao().insertAllIgnore(defaultWatchlistApps())
                }
            }
        }

        fun defaultScheduleBlocks(): List<ScheduleBlockEntity> = listOf(
            ScheduleBlockEntity(
                startHour = 7, startMinute = 0, endHour = 8, endMinute = 0,
                title = "Wake Up & Morning Discipline",
                description = "Hydrate, plan top priorities, zero social media scrolling.",
                blockType = "ROUTINE", isCommitted = true, sortOrder = 1
            ),
            ScheduleBlockEntity(
                startHour = 8, startMinute = 0, endHour = 19, endMinute = 0,
                title = "Office Hours & English Practice",
                description = "Primary office deliverables plus focused English practice breaks.",
                blockType = "WORK", isCommitted = true, sortOrder = 2
            ),
            ScheduleBlockEntity(
                startHour = 19, startMinute = 0, endHour = 21, endMinute = 30,
                title = "Travel, Rest, Dinner & Family",
                description = "Commute, recovery, dinner, and present time with family.",
                blockType = "FAMILY", isCommitted = true, sortOrder = 3
            ),
            ScheduleBlockEntity(
                startHour = 21, startMinute = 30, endHour = 22, endMinute = 0,
                title = "Evening Planning Window",
                description = "Lock tomorrow's priorities and prepare deep-work environment.",
                blockType = "PLANNING", isCommitted = true, sortOrder = 4
            ),
            ScheduleBlockEntity(
                startHour = 22, startMinute = 0, endHour = 23, endMinute = 15,
                title = "Freelancing or Personal Development",
                description = "Client projects, or Website / Portfolio / English / Skill Development.",
                blockType = "GROWTH", isCommitted = true, sortOrder = 5
            ),
            ScheduleBlockEntity(
                startHour = 23, startMinute = 15, endHour = 23, endMinute = 45,
                title = "Daily Progress Review (Before Sleep)",
                description = "Complete the mandatory 5-question Daily Progress Log.",
                blockType = "REVIEW", isCommitted = true, sortOrder = 6
            )
        )

        fun defaultWatchlistApps(): List<BlockedAppEntity> = listOf(
            BlockedAppEntity("com.facebook.katana", "Facebook", "Social Media", isBlocked = false),
            BlockedAppEntity("com.facebook.lite", "Facebook Lite", "Social Media", isBlocked = false),
            BlockedAppEntity("com.google.android.youtube", "YouTube", "Video / Shorts", isBlocked = false),
            BlockedAppEntity("com.instagram.android", "Instagram", "Reels / Social", isBlocked = false),
            BlockedAppEntity("com.zhiliaoapp.musically", "TikTok", "Short Video", isBlocked = false),
            BlockedAppEntity("com.ss.android.ugc.trill", "TikTok (Global)", "Short Video", isBlocked = false)
        )
    }
}
