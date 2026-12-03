package com.example.appmusicav3.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY name COLLATE NOCASE ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylist(playlistId: Long): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE name COLLATE NOCASE = :name LIMIT 1")
    suspend fun getPlaylistByName(name: String): PlaylistEntity?

    @Query("""
        SELECT playlists.name AS playlistName, playlist_tracks.songId AS songId
        FROM playlists
        LEFT JOIN playlist_tracks ON playlists.id = playlist_tracks.playlistId
        ORDER BY playlists.name COLLATE NOCASE ASC, playlist_tracks.position ASC
    """)
    fun observePlaylistContents(): Flow<List<PlaylistContentRow>>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String): Int

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long): Int

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getTracks(playlistId: Long): List<PlaylistTrackEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(track: PlaylistTrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTracks(tracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearTracks(playlistId: Long)

    @Transaction
    suspend fun addTrack(playlistId: Long, songId: Long): Boolean {
        val tracks = getTracks(playlistId)
        if (tracks.none { it.songId == songId }) {
            insertTrack(PlaylistTrackEntity(playlistId, songId, tracks.size))
            return true
        }
        return false
    }

    @Transaction
    suspend fun removeTrack(playlistId: Long, songId: Long): Boolean {
        val existingTracks = getTracks(playlistId)
        if (existingTracks.none { it.songId == songId }) return false

        val remainingTracks = existingTracks.filterNot { it.songId == songId }
        clearTracks(playlistId)
        if (remainingTracks.isNotEmpty()) {
            insertTracks(remainingTracks.mapIndexed { index, track -> track.copy(position = index) })
        }
        return true
    }
}