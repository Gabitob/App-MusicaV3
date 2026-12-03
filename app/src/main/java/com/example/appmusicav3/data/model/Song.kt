package com.example.appmusicav3.data.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val albumId: Long,
    val displayName: String,
    val durationMillis: Long,
    val folderPath: String = ""
)