package com.example.appmusicav3.data.library

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.appmusicav3.data.model.Song

class MediaStoreAudioDataSource(
    private val contentResolver: ContentResolver
) : AudioDataSource {
    override suspend fun queryAudio(): List<Song> {
        val collection = audioCollectionUri()
        val folderPathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            MediaStore.MediaColumns.DATA
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION,
            folderPathColumn
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        return contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val folderPathColumnIndex = cursor.getColumnIndexOrThrow(folderPathColumn)
            val songs = mutableListOf<Song>()

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                songs.add(
                    Song(
                        id = id,
                        title = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() } ?: "Desconhecido",
                        artist = cursor.getString(artistColumn)?.takeIf { it.isNotBlank() }
                            ?: "Artista Desconhecido",
                        uri = ContentUris.withAppendedId(collection, id),
                        albumId = cursor.getLong(albumIdColumn),
                        displayName = cursor.getString(displayNameColumn).orEmpty(),
                        durationMillis = cursor.getLong(durationColumn),
                        folderPath = mediaStoreFolderPath(
                            cursor.getString(folderPathColumnIndex),
                            Build.VERSION.SDK_INT
                        )
                    )
                )
            }
            songs
        }.orEmpty()
    }
}

internal fun mediaStoreFolderPath(path: String?, sdkInt: Int): String {
    val normalizedPath = path?.trim()?.trimEnd('/', '\\').orEmpty()
    if (normalizedPath.isEmpty()) return ""

    if (sdkInt >= Build.VERSION_CODES.Q) {
        return normalizedPath.trimStart('/', '\\')
    }

    val lastSeparator = maxOf(normalizedPath.lastIndexOf('/'), normalizedPath.lastIndexOf('\\'))
    if (lastSeparator <= 0) return ""
    val parentPath = normalizedPath.substring(0, lastSeparator)
    return parentPath.trimStart('/', '\\')
}

internal fun audioCollectionUri(sdkInt: Int = Build.VERSION.SDK_INT): Uri =
    if (sdkInt >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }