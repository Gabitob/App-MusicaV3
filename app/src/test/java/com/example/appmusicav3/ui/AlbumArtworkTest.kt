package com.example.appmusicav3.ui

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AlbumArtworkTest {
    @Test
    fun albumArtworkUsesStableUriAndDistinctCacheKeys() {
        val firstUri = albumArtworkUri(42L)
        val secondUri = albumArtworkUri(43L)

        assertEquals(Uri.parse("content://media/external/audio/albumart/42"), firstUri)
        assertEquals(firstUri, albumArtworkUri(42L))
        assertNotEquals(albumArtworkCacheKey(firstUri!!), albumArtworkCacheKey(secondUri!!))
    }

    @Test
    fun unknownAlbumUsesFallbackWithoutRequestingAnImage() {
        assertNull(albumArtworkUri(0L))
        assertNull(albumArtworkUri(-1L))
    }
}