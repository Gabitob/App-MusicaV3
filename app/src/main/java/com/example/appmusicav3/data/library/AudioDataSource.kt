package com.example.appmusicav3.data.library

import com.example.appmusicav3.data.model.Song

fun interface AudioDataSource {
    suspend fun queryAudio(): List<Song>
}