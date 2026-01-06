package com.prashantsachan.postureguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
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
        
        // Statistics Keys
        private val TOTAL_WARNINGS_KEY = intPreferencesKey("total_warnings")
        private val TODAY_WARNINGS_KEY = intPreferencesKey("today_warnings")
        private val LAST_WARNING_DATE_KEY = stringPreferencesKey("last_warning_date")
        private val STREAK_DAYS_KEY = intPreferencesKey("streak_days")
        private val BEST_STREAK_KEY = intPreferencesKey("best_streak")
        private val LAST_CHECK_DATE_KEY = stringPreferencesKey("last_check_date")
        
        // Onboarding Key
        private val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        
        // Weekly warnings (last 7 days)
        private fun weeklyWarningKey(dayOffset: Int) = intPreferencesKey("weekly_warning_$dayOffset")
    }
    
    // Settings
    suspend fun saveSettings(minAngle: Float, maxAngle: Float, delay: Int, blockingEnabled: Boolean = true) {
        context.dataStore.edit { preferences ->
            preferences[MIN_ANGLE_KEY] = minAngle
            preferences[MAX_ANGLE_KEY] = maxAngle
            preferences[DELAY_KEY] = delay
            preferences[BLOCKING_ENABLED_KEY] = blockingEnabled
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
    
    val minAngle: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[MIN_ANGLE_KEY] ?: 20f
    }
    
    val maxAngle: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[MAX_ANGLE_KEY] ?: 60f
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
    
    // Statistics
    suspend fun incrementWarningCount() {
        val today = getCurrentDate()
        
        context.dataStore.edit { preferences ->
            val lastWarningDate = preferences[LAST_WARNING_DATE_KEY] ?: ""
            
            // Increment total warnings
            val totalWarnings = (preferences[TOTAL_WARNINGS_KEY] ?: 0) + 1
            preferences[TOTAL_WARNINGS_KEY] = totalWarnings
            
            // Handle today's warnings
            if (lastWarningDate == today) {
                val todayWarnings = (preferences[TODAY_WARNINGS_KEY] ?: 0) + 1
                preferences[TODAY_WARNINGS_KEY] = todayWarnings
            } else {
                // New day, reset today's count
                preferences[TODAY_WARNINGS_KEY] = 1
                preferences[LAST_WARNING_DATE_KEY] = today
                
                // Update weekly data
                updateWeeklyData(preferences, today)
            }
        }
    }
    
    private fun updateWeeklyData(preferences: MutablePreferences, today: String) {
        // Shift weekly data
        for (i in 6 downTo 1) {
            val value = preferences[weeklyWarningKey(i - 1)] ?: 0
            preferences[weeklyWarningKey(i)] = value
        }
        preferences[weeklyWarningKey(0)] = preferences[TODAY_WARNINGS_KEY] ?: 0
    }
    
    suspend fun updateStreak() {
        val today = getCurrentDate()
        
        context.dataStore.edit { preferences ->
            val lastCheckDate = preferences[LAST_CHECK_DATE_KEY] ?: ""
            val currentStreak = preferences[STREAK_DAYS_KEY] ?: 0
            val bestStreak = preferences[BEST_STREAK_KEY] ?: 0
            val todayWarnings = preferences[TODAY_WARNINGS_KEY] ?: 0
            
            if (lastCheckDate != today) {
                // New day
                if (todayWarnings == 0) {
                    // Good posture day
                    val newStreak = currentStreak + 1
                    preferences[STREAK_DAYS_KEY] = newStreak
                    
                    if (newStreak > bestStreak) {
                        preferences[BEST_STREAK_KEY] = newStreak
                    }
                } else {
                    // Reset streak
                    preferences[STREAK_DAYS_KEY] = 0
                }
                
                preferences[LAST_CHECK_DATE_KEY] = today
            }
        }
    }
    
    val totalWarnings: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[TOTAL_WARNINGS_KEY] ?: 0
    }
    
    val todayWarnings: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[TODAY_WARNINGS_KEY] ?: 0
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
            
            // Clear weekly data
            for (i in 0..6) {
                preferences[weeklyWarningKey(i)] = 0
            }
        }
    }
    
    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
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
