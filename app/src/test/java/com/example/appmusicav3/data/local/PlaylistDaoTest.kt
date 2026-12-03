package com.example.appmusicav3.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlaylistDaoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databaseName = "playlist-${UUID.randomUUID()}.db"
    private var database: MusicDatabase? = null

    @After
    fun closeDatabase() {
        database?.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun playlistAndOrderedTracksSurviveDatabaseReopen() = runBlocking {
        val firstDatabase = Room.databaseBuilder(context, MusicDatabase::class.java, databaseName).build()
        database = firstDatabase
        val firstDao = firstDatabase.playlistDao()
        val playlistId = firstDao.insertPlaylist(PlaylistEntity(name = "Favorites"))

        firstDao.addTrack(playlistId, 42L)
        firstDao.addTrack(playlistId, 8L)
        firstDao.addTrack(playlistId, 42L)
        assertEquals(listOf(42L, 8L), firstDao.getTracks(playlistId).map { it.songId })

        firstDatabase.close()
        val reopenedDatabase = Room.databaseBuilder(context, MusicDatabase::class.java, databaseName).build()
        database = reopenedDatabase
        val reopenedDao = reopenedDatabase.playlistDao()
        assertEquals("Favorites", reopenedDao.getPlaylist(playlistId)?.name)
        assertEquals(listOf(42L, 8L), reopenedDao.getTracks(playlistId).map { it.songId })

        reopenedDao.removeTrack(playlistId, 42L)
        assertEquals(listOf(8L), reopenedDao.getTracks(playlistId).map { it.songId })
    }
}