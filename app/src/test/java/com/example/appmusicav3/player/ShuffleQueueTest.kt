package com.example.appmusicav3.player

import android.net.Uri
import com.example.appmusicav3.data.model.Song
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShuffleQueueTest {
    @Test
    fun shuffleStartSelectsDeterministicRandomCandidateAndDeduplicatesQueue() {
        val firstSong = song(1L, "First")
        val secondSong = song(2L, "Second")
        val duplicateSong = firstSong.copy(title = "Duplicate")
        val randomSeed = 42
        val uniqueSongs = listOf(firstSong, secondSong)
        val expected = uniqueSongs[Random(randomSeed).nextInt(uniqueSongs.size)]

        assertEquals(
            expected,
            chooseShuffleStartSong(listOf(firstSong, duplicateSong, secondSong), Random(randomSeed))
        )
    }

    @Test
    fun emptyQueueHasNoShuffleStartingSong() {
        assertNull(chooseShuffleStartSong(emptyList()))
    }

    private fun song(id: Long, title: String) = Song(
        id = id,
        title = title,
        artist = "Artist",
        uri = Uri.parse("content://media/external/audio/media/$id"),
        albumId = 0L,
        displayName = "$title.mp3",
        durationMillis = 30_000L
    )
}