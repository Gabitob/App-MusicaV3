package com.example.appmusicav3.ui

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun AlbumArtwork(albumId: Long, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(MottaShapes.thumbnail).background(
            Brush.linearGradient(listOf(Color(0xFF3B245B), Color(0xFF17131D)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "M",
            color = Color(0xFFFFC857),
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            style = MaterialTheme.typography.titleLarge
        )

        albumArtworkUri(albumId)?.let { imageUri ->
            val context = LocalContext.current
            val imageRequest = remember(context, imageUri) {
                albumArtworkImageRequest(context, imageUri)
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

internal fun albumArtworkUri(albumId: Long): Uri? =
    if (albumId > 0) {
        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
    } else {
        null
    }

internal fun albumArtworkImageRequest(context: Context, imageUri: Uri): ImageRequest =
    ImageRequest.Builder(context)
        .data(imageUri)
        .memoryCacheKey(albumArtworkCacheKey(imageUri))
        .diskCacheKey(albumArtworkCacheKey(imageUri))
        .crossfade(true)
        .build()

internal fun albumArtworkCacheKey(imageUri: Uri): String = imageUri.toString()