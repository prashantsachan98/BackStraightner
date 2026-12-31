package com.prashantsachan.postureguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.prashantsachan.postureguard.sensor.PostureAngleCalculator
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.*

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "posture_data")

class PostureDataManager(private val context: Context) {
    
    companion object {
        // Settings Keys
        private val MIN_ANGLE_KEY = floatPreferencesKey("min_angle")
        private val MAX_ANGLE_KEY = floatPreferencesKey("max_angle")
        private val DELAY_KEY = intPreferencesKey("delay")
        private val BLOCKING_ENABLED_KEY = booleanPreferencesKey("blocking_enabled")
        private val SERVICE_RUNNING_KEY = booleanPreferencesKey("service_running")
        private val AGGRESSIVE_VIBRATION_KEY = booleanPreferencesKey("aggressive_vibration")
        private val POCKET_MODE_ENABLED_KEY = booleanPreferencesKey("pocket_mode_enabled")
        private val PAUSED_UNTIL_MILLIS_KEY = longPreferencesKey("paused_until_millis")
        private val GRACE_PERIOD_SECONDS_KEY = intPreferencesKey("grace_period_seconds")
        private val QUIET_HOURS_ENABLED_KEY = booleanPreferencesKey("quiet_hours_enabled")
        private val QUIET_HOURS_START_KEY = intPreferencesKey("quiet_hours_start_hour")
        private val QUIET_HOURS_END_KEY = intPreferencesKey("quiet_hours_end_hour")
        private val DAILY_GOAL_KEY = intPreferencesKey("daily_goal")
        private val EVENING_SUMMARY_ENABLED_KEY = booleanPreferencesKey("evening_summary_enabled")
        
        // Statistics Keys
        private val TOTAL_WARNINGS_KEY = intPreferencesKey("total_warnings")
        private val TODAY_WARNINGS_KEY = intPreferencesKey("today_warnings")
        private val LAST_WARNING_DATE_KEY = stringPreferencesKey("last_warning_date")
        private val STREAK_DAYS_KEY = intPreferencesKey("streak_days")
        private val BEST_STREAK_KEY = intPreferencesKey("best_streak")
        private val LAST_CHECK_DATE_KEY = stringPreferencesKey("last_check_date")
        private val LAST_MONITORED_DATE_KEY = stringPreferencesKey("last_monitored_date")
        
        // Warnings per local hour of day (0..23), accumulated until statistics are reset
        private fun hourlyWarningKey(hour: Int) = intPreferencesKey("hourly_warning_$hour")

        // Onboarding Key
        private val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        
        // Weekly warnings (last 7 days, chronological: index 0 = 6 days ago, index 6 = today)
        private fun weeklyWarningKey(dayOffset: Int) = intPreferencesKey("weekly_warning_$dayOffset")

        internal fun daysBetween(fromDate: String, toDate: String): Int {
            return try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val from = dateFormat.parse(fromDate) ?: return 0
                val to = dateFormat.parse(toDate) ?: return 0
                val diffMillis = to.time - from.time
                (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
            } catch (e: Exception) {
                0
            }
        }

        internal fun shouldIncrementStreak(
            prevDayWarnings: Int,
            dayDiff: Int,
            wasMonitoredPrevDay: Boolean
        ): Boolean {
            return prevDayWarnings == 0 && dayDiff == 1 && wasMonitoredPrevDay
        }

        fun getLast7DayLabels(today: Date = Date()): List<String> {
            val calendar = Calendar.getInstance().apply { time = today }
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val labels = MutableList(7) { "" }
            for (i in 6 downTo 0) {
                labels[i] = dayFormat.format(calendar.time).take(1)
                calendar.add(Calendar.DAY_OF_YEAR, -1)
            }
            return labels
        }
    }
    
    // Settings
    suspend fun saveSettings(minAngle: Float, maxAngle: Float, delay: Int, blockingEnabled: Boolean = true) {
        val (safeMin, safeMax) = PostureAngleCalculator.clampAngleRange(minAngle, maxAngle)
        context.dataStore.edit { preferences ->
            preferences[MIN_ANGLE_KEY] = safeMin
            preferences[MAX_ANGLE_KEY] = safeMax
            preferences[DELAY_KEY] = delay
            preferences[BLOCKING_ENABLED_KEY] = blockingEnabled
        }
    }
    
    suspend fun setAngleRange(minAngle: Float, maxAngle: Float) {
        val (safeMin, safeMax) = PostureAngleCalculator.clampAngleRange(minAngle, maxAngle)
        context.dataStore.edit { preferences ->
            preferences[MIN_ANGLE_KEY] = safeMin
            preferences[MAX_ANGLE_KEY] = safeMax
        }
    }

    suspend fun setBlockingEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[BLOCKING_ENABLED_KEY] = enabled
        }
    }
    
    suspend fun setServiceRunning(running: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SERVICE_RUNNING_KEY] = running
        }
    }

    suspend fun setAggressiveVibration(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AGGRESSIVE_VIBRATION_KEY] = enabled
        }
    }

    suspend fun setPocketModeEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[POCKET_MODE_ENABLED_KEY] = enabled
        }
    }

    suspend fun setPausedUntilMillis(untilMillis: Long) {
        context.dataStore.edit { preferences ->
            preferences[PAUSED_UNTIL_MILLIS_KEY] = untilMillis
        }
    }

    suspend fun setGracePeriodSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[GRACE_PERIOD_SECONDS_KEY] = seconds.coerceIn(0, PostureScheduleHelper.MAX_GRACE_PERIOD_SECONDS)
        }
    }

    suspend fun setQuietHours(enabled: Boolean, startHour: Int, endHour: Int) {
        context.dataStore.edit { preferences ->
            preferences[QUIET_HOURS_ENABLED_KEY] = enabled
            preferences[QUIET_HOURS_START_KEY] = startHour.coerceIn(0, 23)
            preferences[QUIET_HOURS_END_KEY] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.dataStore.edit { preferences ->
            preferences[DAILY_GOAL_KEY] = goal.coerceIn(1, 20)
        }
    }

    suspend fun setEveningSummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[EVENING_SUMMARY_ENABLED_KEY] = enabled
        }
    }
    
    val minAngle: Flow<Float> = context.dataStore.data.map { preferences ->
        val rawMin = preferences[MIN_ANGLE_KEY] ?: PostureAngleCalculator.DEFAULT_MIN_ANGLE
        val rawMax = preferences[MAX_ANGLE_KEY] ?: PostureAngleCalculator.DEFAULT_MAX_ANGLE
        PostureAngleCalculator.clampAngleRange(rawMin, rawMax).first
    }
    
    val maxAngle: Flow<Float> = context.dataStore.data.map { preferences ->
        val rawMin = preferences[MIN_ANGLE_KEY] ?: PostureAngleCalculator.DEFAULT_MIN_ANGLE
        val rawMax = preferences[MAX_ANGLE_KEY] ?: PostureAngleCalculator.DEFAULT_MAX_ANGLE
        PostureAngleCalculator.clampAngleRange(rawMin, rawMax).second
    }
    
    val delay: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[DELAY_KEY] ?: 30
    }
    
    val blockingEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[BLOCKING_ENABLED_KEY] ?: true
    }
    
    val serviceRunning: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[SERVICE_RUNNING_KEY] ?: true
    }

    val aggressiveVibration: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[AGGRESSIVE_VIBRATION_KEY] ?: false
    }

    val pocketModeEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[POCKET_MODE_ENABLED_KEY] ?: false
    }

    val pausedUntilMillis: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[PAUSED_UNTIL_MILLIS_KEY] ?: 0L
    }

    val gracePeriodSeconds: Flow<Int> = context.dataStore.data.map { preferences ->
        (preferences[GRACE_PERIOD_SECONDS_KEY] ?: PostureScheduleHelper.DEFAULT_GRACE_PERIOD_SECONDS)
            .coerceIn(0, PostureScheduleHelper.MAX_GRACE_PERIOD_SECONDS)
    }

    val quietHoursEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[QUIET_HOURS_ENABLED_KEY] ?: false
    }

    val quietHoursStartHour: Flow<Int> = context.dataStore.data.map { preferences ->
        (preferences[QUIET_HOURS_START_KEY] ?: PostureScheduleHelper.DEFAULT_QUIET_START_HOUR).coerceIn(0, 23)
    }

    val quietHoursEndHour: Flow<Int> = context.dataStore.data.map { preferences ->
        (preferences[QUIET_HOURS_END_KEY] ?: PostureScheduleHelper.DEFAULT_QUIET_END_HOUR).coerceIn(0, 23)
    }

    val dailyGoal: Flow<Int> = context.dataStore.data.map { preferences ->
        (preferences[DAILY_GOAL_KEY] ?: PostureScheduleHelper.DEFAULT_DAILY_GOAL).coerceIn(1, 20)
    }

    val eveningSummaryEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[EVENING_SUMMARY_ENABLED_KEY] ?: false
    }
    
    // Statistics
    suspend fun incrementWarningCount() {
        val today = getCurrentDate()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        context.dataStore.edit { preferences ->
            rolloverIfNeeded(preferences, today)

            val hourKey = hourlyWarningKey(hour)
            preferences[hourKey] = (preferences[hourKey] ?: 0) + 1

            // Increment total warnings
            val totalWarnings = (preferences[TOTAL_WARNINGS_KEY] ?: 0) + 1
            preferences[TOTAL_WARNINGS_KEY] = totalWarnings

            // Increment today's warnings and keep today's weekly slot in sync
            val todayWarnings = (preferences[TODAY_WARNINGS_KEY] ?: 0) + 1
            preferences[TODAY_WARNINGS_KEY] = todayWarnings
            preferences[LAST_WARNING_DATE_KEY] = today
            preferences[LAST_CHECK_DATE_KEY] = today
            preferences[weeklyWarningKey(6)] = todayWarnings

            // Any warning breaks the current zero-warning day streak
            preferences[STREAK_DAYS_KEY] = 0
        }
    }

    suspend fun markMonitoredToday() {
        val today = getCurrentDate()
        context.dataStore.edit { preferences ->
            rolloverIfNeeded(preferences, today)
            preferences[LAST_MONITORED_DATE_KEY] = today
        }
    }

    private fun rolloverIfNeeded(preferences: MutablePreferences, today: String) {
        val lastCheckDate = preferences[LAST_CHECK_DATE_KEY] ?: ""
        val lastWarningDate = preferences[LAST_WARNING_DATE_KEY] ?: ""
        val lastDate = if (lastCheckDate.isNotEmpty()) lastCheckDate else lastWarningDate

        if (lastDate.isEmpty()) {
            preferences[LAST_CHECK_DATE_KEY] = today
            preferences[TODAY_WARNINGS_KEY] = 0
            preferences[weeklyWarningKey(6)] = 0
            return
        }

        val dayDiff = daysBetween(lastDate, today)
        if (dayDiff <= 0) return

        val prevDayWarnings = preferences[TODAY_WARNINGS_KEY] ?: 0
        val recordedToday = preferences[weeklyWarningKey(6)] ?: 0
        preferences[weeklyWarningKey(6)] = maxOf(recordedToday, prevDayWarnings)

        val wasMonitoredPrevDay = (preferences[LAST_MONITORED_DATE_KEY] ?: "") == lastDate
        if (prevDayWarnings > 0) {
            preferences[STREAK_DAYS_KEY] = 0
        } else if (shouldIncrementStreak(prevDayWarnings, dayDiff, wasMonitoredPrevDay)) {
            val currentStreak = preferences[STREAK_DAYS_KEY] ?: 0
            val bestStreak = preferences[BEST_STREAK_KEY] ?: 0
            val newStreak = currentStreak + 1
            preferences[STREAK_DAYS_KEY] = newStreak
            if (newStreak > bestStreak) {
                preferences[BEST_STREAK_KEY] = newStreak
            }
        }

        val shift = dayDiff.coerceAtMost(7)
        val shifted = IntArray(7) { index ->
            val sourceIndex = index + shift
            if (sourceIndex <= 6) preferences[weeklyWarningKey(sourceIndex)] ?: 0 else 0
        }
        for (i in 0..6) {
            preferences[weeklyWarningKey(i)] = shifted[i]
        }

        preferences[TODAY_WARNINGS_KEY] = 0
        preferences[LAST_CHECK_DATE_KEY] = today
    }

    suspend fun updateStreak() {
        val today = getCurrentDate()

        context.dataStore.edit { preferences ->
            rolloverIfNeeded(preferences, today)
        }
    }

    val hourlyWarnings: Flow<List<Int>> = context.dataStore.data.map { preferences ->
        List(24) { hour -> preferences[hourlyWarningKey(hour)] ?: 0 }
    }

    val totalWarnings: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[TOTAL_WARNINGS_KEY] ?: 0
    }

    val todayWarnings: Flow<Int> = context.dataStore.data.map { preferences ->
        val today = getCurrentDate()
        val lastDate = preferences[LAST_CHECK_DATE_KEY]
            ?.takeIf { it.isNotEmpty() }
            ?: preferences[LAST_WARNING_DATE_KEY]
            ?: ""
        if (lastDate == today) preferences[TODAY_WARNINGS_KEY] ?: 0 else 0
    }
    
    val streakDays: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[STREAK_DAYS_KEY] ?: 0
    }
    
    val bestStreak: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[BEST_STREAK_KEY] ?: 0
    }
    
    fun getWeeklyWarnings(): Flow<List<Int>> = context.dataStore.data.map { preferences ->
        (0..6).map { day ->
            preferences[weeklyWarningKey(day)] ?: 0
        }
    }
    
    // Onboarding
    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = completed
        }
    }
    
    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED_KEY] ?: false
    }
    
    // Reset statistics (for testing or user request)
    suspend fun resetStatistics() {
        context.dataStore.edit { preferences ->
            preferences[TOTAL_WARNINGS_KEY] = 0
            preferences[TODAY_WARNINGS_KEY] = 0
            preferences[STREAK_DAYS_KEY] = 0
            preferences[LAST_WARNING_DATE_KEY] = getCurrentDate()
            preferences[LAST_CHECK_DATE_KEY] = getCurrentDate()
            preferences[LAST_MONITORED_DATE_KEY] = ""
            
            // Clear weekly data
            for (i in 0..6) {
                preferences[weeklyWarningKey(i)] = 0
            }
            for (hour in 0..23) {
                preferences.remove(hourlyWarningKey(hour))
            }
        }
    }
    
    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return dateFormat.format(Date())
    }
}

data class PostureStats(
    val totalWarnings: Int = 0,
    val todayWarnings: Int = 0,
    val streakDays: Int = 0,
    val bestStreak: Int = 0,
    val weeklyWarnings: List<Int> = List(7) { 0 }
)
