package com.example.appmusicav3.data.library

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.appmusicav3.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MusicLibraryRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun refreshFiltersMp3AndSortsByTitle() = runBlocking {
        val source = FakeAudioDataSource(
            listOf(
                song(3, "zulu", "zulu.mp3"),
                song(2, "Alpha", "alpha.MP3"),
                song(1, "Ignored", "ignored.ogg")
            )
        )
        val repository = MusicLibraryRepository(
            context = context,
            dataSource = source,
            ioDispatcher = Dispatchers.Unconfined,
            permissionChecker = { true }
        )

        repository.refresh()

        assertEquals(listOf("Alpha", "zulu"), repository.state.value.songs.map { it.title })
        assertFalse(repository.state.value.isLoading)
        assertFalse(repository.state.value.permissionRequired)
        assertEquals(1, source.queryCount)
    }

    @Test
    fun deniedPermissionDoesNotQueryAndReportsRequiredAccess() = runBlocking {
        val source = FakeAudioDataSource(emptyList())
        val repository = MusicLibraryRepository(
            context = context,
            dataSource = source,
            ioDispatcher = Dispatchers.Unconfined,
            permissionChecker = { false }
        )

        repository.refresh()

        assertTrue(repository.state.value.permissionRequired)
        assertFalse(repository.state.value.isLoading)
        assertEquals(0, source.queryCount)
    }

    @Test
    fun audioPermissionChangesAtAndroid13() {
        assertEquals(Manifest.permission.READ_EXTERNAL_STORAGE, AudioPermission.readPermissionForSdk(32))
        assertEquals(Manifest.permission.READ_MEDIA_AUDIO, AudioPermission.readPermissionForSdk(33))
    }

    @Test
    fun minimumDurationIncludesBoundaryAndLongerTracks() {
        val songs = listOf(
            song(1, "Below", "below.mp3", durationMillis = 29_999),
            song(2, "Equal", "equal.mp3", durationMillis = 30_000),
            song(3, "Above", "above.mp3", durationMillis = 30_001)
        )

        assertEquals(
            listOf("Equal", "Above"),
            filterSongsByMinimumDuration(songs, 30).map { it.title }
        )
    }

    @Test
    fun zeroMinimumDurationIncludesShortTracks() {
        val shortSong = song(1, "Short", "short.mp3", durationMillis = 1)

        assertEquals(listOf(shortSong), filterSongsByMinimumDuration(listOf(shortSong), 0))
    }

    @Test
    fun foldersOnlyContainDirectoriesWithAudioAndGroupTheirSongs() {
        val songs = listOf(
            song(1, "Rock One", "rock-one.mp3").copy(folderPath = "Music/Rock"),
            song(2, "Rock Two", "rock-two.mp3").copy(folderPath = "Music/Rock"),
            song(3, "Jazz", "jazz.mp3").copy(folderPath = "Music/Jazz"),
            song(4, "Unknown Folder", "unknown.mp3")
        )

        val folders = groupSongsByFolder(songs)

        assertEquals(setOf("Music/Jazz", "Music/Rock"), folders.keys)
        assertEquals(2, folders["Music/Rock"]?.size)
    }

    @Test
    fun mediaStoreFolderPathSupportsRelativeAndLegacyPaths() {
        assertEquals("Music/Rock", mediaStoreFolderPath("Music/Rock/", 34))
        assertEquals(
            "storage/emulated/0/Music/Rock",
            mediaStoreFolderPath("/storage/emulated/0/Music/Rock/track.mp3", 28)
        )
        assertEquals("", mediaStoreFolderPath(null, 34))
    }

    @Test
    fun alphabetIndexFindsLettersNumbersSymbolsAndEmptyTitles() {
        val songs = listOf(
            song(1, "Alpha", "alpha.mp3"),
            song(2, "Bravo", "bravo.mp3"),
            song(3, "7 Days", "7-days.mp3"),
            song(4, "!Bang", "bang.mp3"),
            song(5, "", "empty.mp3")
        )

        assertEquals(0, findFirstSongIndexForLetter(songs, "a"))
        assertEquals(1, findFirstSongIndexForLetter(songs, "B"))
        assertEquals(2, findFirstSongIndexForLetter(songs, "#"))
        assertEquals(-1, findFirstSongIndexForLetter(songs, "Z"))
        assertEquals(
            1,
            findFirstSongIndexForLetter(
                listOf(song(6, "Alpha", "alpha.mp3"), song(7, "!Bang", "bang.mp3"), song(8, "8 Days", "8-days.mp3")),
                "#"
            )
        )
        assertEquals(0, findFirstSongIndexForLetter(listOf(song(9, "", "empty.mp3")), "#"))
    }

    private fun song(
        id: Long,
        title: String,
        fileName: String,
        durationMillis: Long = 30_000
    ) = Song(
        id = id,
        title = title,
        artist = "Artist",
        uri = Uri.parse("content://media/external/audio/media/$id"),
        albumId = 1,
        displayName = fileName,
        durationMillis = durationMillis
    )

    private class FakeAudioDataSource(private val songs: List<Song>) : AudioDataSource {
        var queryCount = 0
            private set

        override suspend fun queryAudio(): List<Song> {
            queryCount++
            return songs
        }
    }
}