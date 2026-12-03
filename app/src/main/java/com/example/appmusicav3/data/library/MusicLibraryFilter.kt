package com.example.appmusicav3.data.library

import com.example.appmusicav3.data.model.Song

fun filterSongsByMinimumDuration(songs: List<Song>, minimumDurationSeconds: Int): List<Song> {
    require(minimumDurationSeconds >= 0)
    if (minimumDurationSeconds == 0) return songs

    val minimumDurationMillis = minimumDurationSeconds.toLong() * 1_000
    return songs.filter { it.durationMillis >= minimumDurationMillis }
}

fun filterSongsByQuery(songs: List<Song>, query: String): List<Song> {
    if (query.isBlank()) return songs

    return songs.filter {
        it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
    }
}

fun groupSongsByFolder(songs: List<Song>): Map<String, List<Song>> =
    songs.asSequence()
        .filter { it.folderPath.isNotBlank() }
        .groupBy { it.folderPath.trim('/', '\\') }
        .toSortedMap()

fun findFirstSongIndexForLetter(songs: List<Song>, letter: String): Int {
    if (letter == "#") {
        return songs.indexOfFirst { it.title.trimStart().firstOrNull()?.isLetter() != true }
    }

    val targetLetter = letter.singleOrNull()?.uppercaseChar() ?: return -1
    return songs.indexOfFirst { it.title.trimStart().firstOrNull()?.uppercaseChar() == targetLetter }
}