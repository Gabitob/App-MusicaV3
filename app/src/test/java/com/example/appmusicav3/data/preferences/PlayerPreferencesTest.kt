package com.example.appmusicav3.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PlayerPreferencesTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun minimumDurationDefaultsToThirtySeconds() = runBlocking {
        val job = SupervisorJob()
        try {
            val preferences = PlayerPreferences(createDataStore(temporaryFolder.root.resolve("player.preferences_pb"), job))

            assertEquals(30, preferences.state.first().minimumTrackDurationSeconds)
            assertEquals(true, preferences.state.first().isMinimumTrackDurationEnabled)
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun minimumDurationSurvivesDataStoreRecreation() = runBlocking {
        assertPersisted(
            update = { it.setMinimumTrackDurationSeconds(0) },
            expected = PlayerPreferencesState(
                minimumTrackDurationSeconds = 0,
                isMinimumTrackDurationEnabled = false
            )
        )
    }

    @Test
    fun disabledMinimumDurationPreservesTheSelectedThreshold() = runBlocking {
        val file = temporaryFolder.root.resolve("player.preferences_pb")
        val job = SupervisorJob()
        try {
            val preferences = PlayerPreferences(createDataStore(file, job))
            preferences.setMinimumTrackDuration(45, false)

            assertEquals(
                PlayerPreferencesState(
                    minimumTrackDurationSeconds = 45,
                    isMinimumTrackDurationEnabled = false
                ),
                preferences.state.first()
            )
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun keepScreenOnSurvivesDataStoreRecreation() = runBlocking {
        assertPersisted(
            update = { it.setKeepScreenOn(true) },
            expected = PlayerPreferencesState(keepScreenOn = true)
        )
    }

    @Test
    fun sleepTimerDurationSurvivesDataStoreRecreation() = runBlocking {
        assertPersisted(
            update = { it.setSleepTimerDurationMinutes(45) },
            expected = PlayerPreferencesState(sleepTimerDurationMinutes = 45)
        )
    }


    private suspend fun assertPersisted(
        update: suspend (PlayerPreferences) -> Unit,
        expected: PlayerPreferencesState
    ) {
        val file = temporaryFolder.root.resolve("player.preferences_pb")
        val firstJob = SupervisorJob()
        try {
            update(PlayerPreferences(createDataStore(file, firstJob)))
        } finally {
            firstJob.cancelAndJoin()
        }

        val secondJob = SupervisorJob()
        try {
            val preferences = PlayerPreferences(createDataStore(file, secondJob))
            assertEquals(expected, preferences.state.first())
        } finally {
            secondJob.cancelAndJoin()
        }
    }

    private fun createDataStore(file: File, job: Job) = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(job + Dispatchers.IO),
        produceFile = { file }
    )
}