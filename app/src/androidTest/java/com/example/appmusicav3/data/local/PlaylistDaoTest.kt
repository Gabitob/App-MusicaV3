package com.example.appmusicav3.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaylistDaoTest {
    @Test
    fun playlistOperationsKeepOrderAndRestoreAfterDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "playlist-test-${System.nanoTime()}.db"
        var database = openDatabase(context, databaseName)

        try {
            val repository = PlaylistRepository(database.playlistDao())
            assertTrue(repository.createPlaylist("Workout"))
            assertTrue(repository.createPlaylist("Road Trip"))
            assertFalse(repository.createPlaylist(" workout "))
            assertTrue(repository.addSong("Workout", 41L))
            assertTrue(repository.addSong("Workout", 17L))
            assertTrue(repository.addSong("Workout", 92L))
            assertFalse(repository.addSong("Workout", 17L))
            assertFalse(repository.renamePlaylist("Workout", "Road Trip"))
            assertTrue(repository.renamePlaylist("Workout", "Exercise"))
            assertEquals(listOf(41L, 17L, 92L), repository.playlists.first()["Exercise"])

            database.close()
            database = openDatabase(context, databaseName)

            val restoredRepository = PlaylistRepository(database.playlistDao())
            val restoredPlaylist = database.playlistDao().getPlaylistByName("Exercise")
            assertNotNull(restoredPlaylist)
            assertEquals(listOf(41L, 17L, 92L), restoredRepository.playlists.first()["Exercise"])
            assertTrue(restoredRepository.removeSong("Exercise", 17L))
            assertEquals(listOf(41L, 92L), restoredRepository.playlists.first()["Exercise"])
            assertTrue(restoredRepository.deletePlaylist("Exercise"))
            assertEquals(mapOf("Road Trip" to emptyList<Long>()), restoredRepository.playlists.first())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun openDatabase(context: Context, databaseName: String): MusicDatabase =
        Room.databaseBuilder(context, MusicDatabase::class.java, databaseName)
            .allowMainThreadQueries()
            .build()
}