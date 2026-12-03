package com.example.appmusicav3.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerPreferencesDataStore by preferencesDataStore(name = "player_preferences")

private val MINIMUM_TRACK_DURATION_SECONDS = intPreferencesKey("minimum_track_duration_seconds")
private val MINIMUM_TRACK_DURATION_ENABLED = booleanPreferencesKey("minimum_track_duration_enabled")
private val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
private val SLEEP_TIMER_DURATION_MINUTES = intPreferencesKey("sleep_timer_duration_minutes")

data class PlayerPreferencesState(
    val minimumTrackDurationSeconds: Int = 30,
    val isMinimumTrackDurationEnabled: Boolean = true,
    val keepScreenOn: Boolean = false,
    val sleepTimerDurationMinutes: Int = 30
)

class PlayerPreferences(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.playerPreferencesDataStore)

    val state: Flow<PlayerPreferencesState> = dataStore.data.map { preferences ->
        val minimumDurationSeconds = preferences[MINIMUM_TRACK_DURATION_SECONDS] ?: 30
        PlayerPreferencesState(
            minimumTrackDurationSeconds = minimumDurationSeconds,
            isMinimumTrackDurationEnabled = preferences[MINIMUM_TRACK_DURATION_ENABLED]
                ?: (minimumDurationSeconds > 0),
            keepScreenOn = preferences[KEEP_SCREEN_ON] ?: false,
            sleepTimerDurationMinutes = preferences[SLEEP_TIMER_DURATION_MINUTES] ?: 30
        )
    }

    suspend fun setMinimumTrackDurationSeconds(seconds: Int) {
        setMinimumTrackDuration(seconds, seconds > 0)
    }

    suspend fun setMinimumTrackDuration(seconds: Int, isEnabled: Boolean) {
        require(seconds >= 0)
        require(!isEnabled || seconds > 0)
        dataStore.edit { preferences ->
            preferences[MINIMUM_TRACK_DURATION_SECONDS] = seconds
            preferences[MINIMUM_TRACK_DURATION_ENABLED] = isEnabled
        }
    }

    suspend fun setMinimumTrackDurationEnabled(isEnabled: Boolean) {
        dataStore.edit { preferences ->
            val seconds = preferences[MINIMUM_TRACK_DURATION_SECONDS] ?: 30
            if (isEnabled && seconds == 0) {
                preferences[MINIMUM_TRACK_DURATION_SECONDS] = 30
            }
            preferences[MINIMUM_TRACK_DURATION_ENABLED] = isEnabled
        }
    }

    suspend fun setKeepScreenOn(keepScreenOn: Boolean) {
        dataStore.edit { it[KEEP_SCREEN_ON] = keepScreenOn }
    }

    suspend fun setSleepTimerDurationMinutes(minutes: Int) {
        require(minutes in 1..240)
        dataStore.edit { it[SLEEP_TIMER_DURATION_MINUTES] = minutes }
    }

}