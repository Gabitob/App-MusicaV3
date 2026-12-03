package com.example.appmusicav3.data.local

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistRepository(private val playlistDao: PlaylistDao) {
    val playlists: Flow<Map<String, List<Long>>> = playlistDao.observePlaylistContents().map { rows ->
        val playlistContents = linkedMapOf<String, MutableList<Long>>()
        rows.forEach { row ->
            val songIds = playlistContents.getOrPut(row.playlistName) { mutableListOf() }
            row.songId?.let(songIds::add)
        }
        playlistContents.mapValues { (_, songIds) -> songIds.toList() }
    }

    suspend fun createPlaylist(name: String): Boolean {
        val normalizedName = name.trim()
        if (normalizedName.isEmpty() || playlistDao.getPlaylistByName(normalizedName) != null) return false

        return try {
            playlistDao.insertPlaylist(PlaylistEntity(name = normalizedName)) > 0
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    suspend fun renamePlaylist(currentName: String, newName: String): Boolean {
        val normalizedName = newName.trim()
        if (normalizedName.isEmpty()) return false

        val playlist = playlistDao.getPlaylistByName(currentName) ?: return false
        val existingPlaylist = playlistDao.getPlaylistByName(normalizedName)
        if (existingPlaylist != null && existingPlaylist.id != playlist.id) return false

        return try {
            playlistDao.renamePlaylist(playlist.id, normalizedName) > 0
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    suspend fun deletePlaylist(name: String): Boolean {
        val playlist = playlistDao.getPlaylistByName(name) ?: return false
        return playlistDao.deletePlaylist(playlist.id) > 0
    }

    suspend fun addSong(playlistName: String, songId: Long): Boolean {
        val playlist = playlistDao.getPlaylistByName(playlistName) ?: return false
        return playlistDao.addTrack(playlist.id, songId)
    }

    suspend fun removeSong(playlistName: String, songId: Long): Boolean {
        val playlist = playlistDao.getPlaylistByName(playlistName) ?: return false
        return playlistDao.removeTrack(playlist.id, songId)
    }
}