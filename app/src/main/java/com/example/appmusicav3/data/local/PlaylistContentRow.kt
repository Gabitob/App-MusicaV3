package com.example.appmusicav3.data.local

import androidx.room.ColumnInfo

data class PlaylistContentRow(
    @ColumnInfo(name = "playlistName") val playlistName: String,
    @ColumnInfo(name = "songId") val songId: Long?
)