package com.example.appmusicav3

import android.content.ContentValues
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import com.example.appmusicav3.data.library.AudioPermission
import com.example.appmusicav3.data.library.groupSongsByFolder
import com.example.appmusicav3.data.library.filterSongsByMinimumDuration
import com.example.appmusicav3.data.library.filterSongsByQuery
import com.example.appmusicav3.data.library.findFirstSongIndexForLetter
import com.example.appmusicav3.data.library.MusicLibraryRepository
import com.example.appmusicav3.data.library.MusicLibraryState
import com.example.appmusicav3.data.local.MusicDatabase
import com.example.appmusicav3.data.local.PlaylistRepository
import com.example.appmusicav3.data.model.Song
import com.example.appmusicav3.data.preferences.PlayerPreferences
import com.example.appmusicav3.data.preferences.PlayerPreferencesState
import com.example.appmusicav3.player.MusicPlaybackState
import com.example.appmusicav3.player.MusicViewModel
import com.example.appmusicav3.ui.AlbumArtwork
import com.example.appmusicav3.ui.LibraryTabPager
import com.example.appmusicav3.ui.MainHeader
import com.example.appmusicav3.ui.MottaTheme
import com.example.appmusicav3.ui.MottaShapes
import com.example.appmusicav3.ui.SettingsDialog
import com.example.appmusicav3.ui.createEqualizerIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
class MainActivity : ComponentActivity() {

    private val musicLibraryRepository by lazy { MusicLibraryRepository(applicationContext) }
    private val playlistRepository by lazy {
        PlaylistRepository(MusicDatabase.getInstance(applicationContext).playlistDao())
    }
    private val playerPreferences by lazy { PlayerPreferences(applicationContext) }
    private val musicViewModel by lazy { ViewModelProvider(this)[MusicViewModel::class.java] }
    private var songs by mutableStateOf<List<Song>>(emptyList())
    private var libraryState by mutableStateOf(MusicLibraryState())
    private var playerPreferencesState by mutableStateOf(PlayerPreferencesState())
    private var playbackState by mutableStateOf(MusicPlaybackState())
    private val currentSong: Song?
        get() = playbackState.mediaId?.toLongOrNull()?.let { mediaId -> songs.firstOrNull { it.id == mediaId } }
    private val isPlaying: Boolean get() = playbackState.isPlaying
    private val currentPosition: Float get() = playbackState.positionMs.toFloat()
    private val duration: Float get() = playbackState.durationMs.toFloat()
    private var searchQuery by mutableStateOf("")
    private val isShuffleEnabled: Boolean get() = playbackState.isShuffleEnabled
    private var playlists by mutableStateOf<Map<String, List<Long>>>(emptyMap())
    private var selectedPlaylistName by mutableStateOf<String?>(null)
    private var isPlaybackMinimized by mutableStateOf(false)
    private var pendingUpdate: Triple<Song, String, String>? = null
    private var permissionRequestInProgress = false
    private var wasPermissionRequired = false

    private val displayedSongs by derivedStateOf {
        val baseList = if (selectedPlaylistName == null || selectedPlaylistName == "VIEW_ALL_PLAYLISTS") {
            filteredSongs
        } else {
            val playlistIds = playlists[selectedPlaylistName] ?: emptyList()
            val songsById = filteredSongs.associateBy { it.id }
            playlistIds.mapNotNull { songsById[it] }
        }
        baseList
    }

    private val durationFilteredSongs by derivedStateOf {
        val minimumDuration = if (playerPreferencesState.isMinimumTrackDurationEnabled) {
            playerPreferencesState.minimumTrackDurationSeconds
        } else {
            0
        }
        filterSongsByMinimumDuration(songs, minimumDuration)
    }

    private val filteredSongs by derivedStateOf {
        filterSongsByQuery(durationFilteredSongs, searchQuery)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRequestInProgress = false
        loadMusic()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            musicLibraryRepository.state.collect { state ->
                libraryState = state
                songs = state.songs
                if (state.permissionRequired && !wasPermissionRequired) {
                    Toast.makeText(this@MainActivity, "Permissão necessária para acessar músicas", Toast.LENGTH_SHORT).show()
                }
                wasPermissionRequired = state.permissionRequired
                state.errorMessage?.let {
                    Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                }
            }
        }
        lifecycleScope.launch {
            playerPreferences.state.collect {
                playerPreferencesState = it
                updateKeepScreenOnFlag()
            }
        }
        lifecycleScope.launch {
            musicViewModel.playbackState.collect {
                playbackState = it
                updateKeepScreenOnFlag()
            }
        }
        lifecycleScope.launch {
            playlistRepository.playlists.collect { playlists = it }
        }
        checkPermissions()

        var songToEdit by mutableStateOf<Song?>(null)

        setContent {
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()

            AppNavigation(
                songs = displayedSongs,
                listState = listState,
                currentSong = currentSong,
                keepScreenOn = playerPreferencesState.keepScreenOn,
                isPlaying = isPlaying,
                currentPosition = currentPosition,
                duration = duration,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                minimumDurationSeconds = playerPreferencesState.minimumTrackDurationSeconds,
                isMinimumDurationEnabled = playerPreferencesState.isMinimumTrackDurationEnabled,
                onMinimumDurationChange = { seconds, isEnabled ->
                    lifecycleScope.launch {
                        playerPreferences.setMinimumTrackDuration(seconds, isEnabled)
                    }
                },
                sleepTimerDurationMinutes = playerPreferencesState.sleepTimerDurationMinutes,
                sleepTimerRemainingMs = playbackState.sleepTimerRemainingMs,
                onSleepTimerDurationChange = { minutes ->
                    lifecycleScope.launch { playerPreferences.setSleepTimerDurationMinutes(minutes) }
                },
                onStartSleepTimer = { minutes -> musicViewModel.startSleepTimer(minutes * 60_000L) },
                onCancelSleepTimer = { musicViewModel.cancelSleepTimer() },
                onRescanLibrary = {
                    loadMusic()
                    Toast.makeText(this@MainActivity, "Biblioteca atualizada", Toast.LENGTH_SHORT).show()
                },
                onOpenEqualizer = { openEqualizer() },
                onKeepScreenOnChange = { keepScreenOn ->
                    lifecycleScope.launch { playerPreferences.setKeepScreenOn(keepScreenOn) }
                },
                onSongSelect = { song -> playSong(song, displayedSongs) },
                onSongLongClick = { songToEdit = it },
                onPlayPauseClick = { togglePlayPause() },
                onNextClick = { playNext() },
                onPreviousClick = { playPrevious() },
                onSeek = { pos -> seekTo(pos) },
                onStop = { stopMusic() },
                isPlaybackMinimized = isPlaybackMinimized,
                onToggleMinimize = { isPlaybackMinimized = !isPlaybackMinimized },
                isShuffleEnabled = isShuffleEnabled,
                onShuffleToggle = { musicViewModel.toggleShuffle() },
                onShufflePlay = { musicViewModel.startShuffle(displayedSongs) },
                playlists = playlists.keys.toList(),
                selectedPlaylistName = selectedPlaylistName,
                onPlaylistSelect = { selectedPlaylistName = it },
                onAddToPlaylist = { song, playlistName ->
                    lifecycleScope.launch {
                        if (playlistRepository.addSong(playlistName, song.id)) {
                            Toast.makeText(this@MainActivity, "Adicionado à $playlistName", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onRemoveFromPlaylist = { song, playlistName ->
                    lifecycleScope.launch {
                        if (playlistRepository.removeSong(playlistName, song.id)) {
                            Toast.makeText(this@MainActivity, "Removido de $playlistName", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDeletePlaylist = { playlistName ->
                    lifecycleScope.launch {
                        if (playlistRepository.deletePlaylist(playlistName)) {
                            selectedPlaylistName = "VIEW_ALL_PLAYLISTS"
                            Toast.makeText(this@MainActivity, "Playlist $playlistName excluída", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onCreatePlaylist = { name ->
                    lifecycleScope.launch {
                        val created = playlistRepository.createPlaylist(name)
                        val message = if (created) "Playlist criada" else "Nome inválido ou playlist já existente"
                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                    }
                },
                onRenamePlaylist = { oldName, newName ->
                    lifecycleScope.launch {
                        val renamed = playlistRepository.renamePlaylist(oldName, newName)
                        val message = if (renamed) "Playlist renomeada" else "Nome inválido ou playlist já existente"
                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                    }
                },
                onAlphabetClick = { letter ->
                    val index = findFirstSongIndexForLetter(displayedSongs, letter)
                    if (index != -1) {
                        coroutineScope.launch {
                            listState.scrollToItem(index)
                        }
                    }
                }
            )

            songToEdit?.let { song ->
                EditSongDialog(
                    song = song,
                    onDismiss = { songToEdit = null },
                    onConfirm = { newTitle, newArtist ->
                        updateSongMetadata(song, newTitle, newArtist)
                        songToEdit = null
                    }
                )
            }
        }

    }

    override fun onStart() {
        super.onStart()
        updateKeepScreenOnFlag()
        musicLibraryRepository.startObserving(lifecycleScope)
        if (!permissionRequestInProgress) loadMusic()
    }

    override fun onStop() {
        musicLibraryRepository.stopObserving()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onStop()
    }

    private fun updateKeepScreenOnFlag() {
        val shouldKeepScreenOn = lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) &&
            playerPreferencesState.keepScreenOn && playbackState.isPlaying
        if (shouldKeepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }


    private fun openEqualizer() {
        musicViewModel.requestAudioSessionId { audioSessionId ->
            val intent = audioSessionId?.let {
                createEqualizerIntent(packageManager, packageName, it)
            }
            if (intent == null) {
                Toast.makeText(this, "Equalizador do sistema não disponível", Toast.LENGTH_SHORT).show()
            } else {
                try {
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(this, "Equalizador do sistema não disponível", Toast.LENGTH_SHORT).show()
                } catch (_: SecurityException) {
                    Toast.makeText(this, "Equalizador do sistema não disponível", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == RESULT_OK) {
            pendingUpdate?.let { (song, title, artist) ->
                updateSongMetadata(song, title, artist)
            }
            pendingUpdate = null
        }
    }

    private fun checkPermissions() {
        if (!AudioPermission.hasReadPermission(this)) {
            permissionRequestInProgress = true
            requestPermissionLauncher.launch(
                arrayOf(AudioPermission.readPermissionForSdk(Build.VERSION.SDK_INT))
            )
        }
    }

    private fun loadMusic() {
        lifecycleScope.launch { musicLibraryRepository.refresh() }
    }

    private fun playSong(song: Song, queue: List<Song>) = musicViewModel.play(queue, song)


    private fun togglePlayPause() = musicViewModel.togglePlayPause()

    private fun playNext() = musicViewModel.skipToNext()

    private fun playPrevious() = musicViewModel.skipToPrevious()

    private fun seekTo(pos: Float) = musicViewModel.seekTo(pos.toLong())

    private fun stopMusic() = musicViewModel.stop()

    private fun updateSongMetadata(song: Song, newTitle: String, newArtist: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, newTitle)
                    put(MediaStore.Audio.Media.ARTIST, newArtist)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val fileName = if (newTitle.endsWith(".mp3", true)) newTitle else "$newTitle.mp3"
                        put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    }
                }

                try {
                    val updatedRows = contentResolver.update(song.uri, contentValues, null, null)
                    if (updatedRows > 0) {
                        withContext(Dispatchers.Main) {
                            songs = songs.map {
                                if (it.id == song.id) {
                                    it.copy(
                                        title = newTitle,
                                        artist = newArtist,
                                        displayName = if (newTitle.endsWith(".mp3", true)) newTitle else "$newTitle.mp3"
                                    )
                                } else it
                            }.sortedBy { it.title.lowercase() }
                            Toast.makeText(this@MainActivity, "Nome alterado!", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (securityException: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val recoverableSecurityException = securityException as? android.app.RecoverableSecurityException
                            ?: throw securityException
                        pendingUpdate = Triple(song, newTitle, newArtist)
                        val intentSender = recoverableSecurityException.userAction.actionIntent.intentSender
                        withContext(Dispatchers.Main) {
                            @Suppress("DEPRECATION")
                            startIntentSenderForResult(intentSender, 1001, null, 0, 0, 0)
                        }
                    } else throw securityException
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Erro: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

@Composable
internal fun HomeShufflePlayButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(40.dp).testTag("home-shuffle-play-button"),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Shuffle,
            contentDescription = "Reproduzir aleatoriamente",
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    keepScreenOn: Boolean,
    isPlaying: Boolean,
    currentPosition: Float,
    duration: Float,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    minimumDurationSeconds: Int,
    isMinimumDurationEnabled: Boolean,
    onMinimumDurationChange: (Int, Boolean) -> Unit,
    sleepTimerDurationMinutes: Int,
    sleepTimerRemainingMs: Long,
    onSleepTimerDurationChange: (Int) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onSongSelect: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onStop: () -> Unit,
    isPlaybackMinimized: Boolean,
    onToggleMinimize: () -> Unit,
    onAlphabetClick: (String) -> Unit,
    isShuffleEnabled: Boolean,
    onShuffleToggle: () -> Unit,
    onShufflePlay: () -> Unit,
    playlists: List<String>,
    selectedPlaylistName: String?,
    onPlaylistSelect: (String?) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    onRemoveFromPlaylist: (Song, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit
) {
    var showDurationFilterDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    var selectedArtist by remember { mutableStateOf<String?>(null) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }

    MottaTheme {
        Scaffold(
            topBar = {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                    MainHeader(
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        onSettingsClick = { showSettingsDialog = true }
                    )
                    if (selectedTab == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HomeShufflePlayButton(onClick = onShufflePlay)
                            TextButton(
                                onClick = { showDurationFilterDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = if (isMinimumDurationEnabled) MaterialTheme.colorScheme.primary else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isMinimumDurationEnabled) "Mín. ${minimumDurationSeconds}s" else "Sem filtro",
                                    color = if (isMinimumDurationEnabled) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                            var showNewPlaylistDialog by remember { mutableStateOf(false) }
                            TextButton(onClick = { showNewPlaylistDialog = true }) {
                                Text("+ Nova Playlist", color = MaterialTheme.colorScheme.primary)
                            }
                            if (showNewPlaylistDialog) {
                                var newPlaylistName by remember { mutableStateOf("") }
                                AlertDialog(
                                    onDismissRequest = { showNewPlaylistDialog = false },
                                    shape = MottaShapes.dialog,
                                    title = { Text("Nova Playlist") },
                                    text = {
                                        OutlinedTextField(
                                            value = newPlaylistName,
                                            onValueChange = { newPlaylistName = it },
                                            label = { Text("Nome da Playlist") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    confirmButton = {
                                        Button(onClick = {
                                            if (newPlaylistName.isNotBlank()) {
                                                onCreatePlaylist(newPlaylistName)
                                                showNewPlaylistDialog = false
                                            }
                                        }) { Text("Criar") }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancelar") }
                                    }
                                )
                            }
                        }
                    } else if (selectedTab == 1 && selectedPlaylistName != null && selectedPlaylistName != "VIEW_ALL_PLAYLISTS") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Playlist: $selectedPlaylistName",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onPlaylistSelect("VIEW_ALL_PLAYLISTS") }) {
                                Text("Voltar", color = Color.Gray)
                            }
                        }
                    }
                    if (showDurationFilterDialog) {
                        MinimumDurationDialog(
                            minimumDurationSeconds = minimumDurationSeconds,
                            isEnabled = isMinimumDurationEnabled,
                            onDismiss = { showDurationFilterDialog = false },
                            onApply = { seconds, isEnabled ->
                                onMinimumDurationChange(seconds, isEnabled)
                                showDurationFilterDialog = false
                            }
                        )
                    }
                    if (showSettingsDialog) {
                        SettingsDialog(
                            minimumDurationSeconds = minimumDurationSeconds,
                            isMinimumDurationEnabled = isMinimumDurationEnabled,
                            keepScreenOn = keepScreenOn,
                            sleepTimerDurationMinutes = sleepTimerDurationMinutes,
                            sleepTimerRemainingMs = sleepTimerRemainingMs,
                            onMinimumDurationChange = onMinimumDurationChange,
                            onKeepScreenOnChange = onKeepScreenOnChange,
                            onSleepTimerDurationChange = onSleepTimerDurationChange,
                            onStartSleepTimer = onStartSleepTimer,
                            onCancelSleepTimer = onCancelSleepTimer,
                            onRescanLibrary = onRescanLibrary,
                            onOpenEqualizer = onOpenEqualizer,
                            onDismiss = { showSettingsDialog = false }
                        )
                    }
                }
            },
            bottomBar = {
                Column {
                    currentSong?.let { song ->
                        PlaybackControls(
                            song = song,
                            isPlaying = isPlaying,
                            currentPosition = currentPosition,
                            duration = duration,
                            isMinimized = isPlaybackMinimized,
                            onToggleMinimize = onToggleMinimize,
                            onPlayPauseClick = onPlayPauseClick,
                            onNextClick = onNextClick,
                            onPreviousClick = onPreviousClick,
                            onSeek = onSeek,
                            onStop = onStop,
                            isShuffleEnabled = isShuffleEnabled,
                            onShuffleToggle = onShuffleToggle
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1E1E1E), Color(0xFF121212))))
                    .padding(padding)
            ) {
                LibraryTabPager(
                    labels = listOf("Músicas", "Playlists", "Artistas", "Pastas"),
                    initialPage = 0,
                    onPageChanged = { page ->
                        if (selectedTab != page) {
                            selectedTab = page
                            onPlaylistSelect(if (page == 1) "VIEW_ALL_PLAYLISTS" else null)
                            selectedArtist = null
                            selectedFolder = null
                        }
                    }
                ) { page ->
                    when (page) {
                        0 -> MusicTracksPage(
                            songs = songs,
                            listState = listState,
                            currentSong = currentSong,
                            playlists = playlists,
                            selectedPlaylistName = selectedPlaylistName,
                            onSongSelect = onSongSelect,
                            onSongLongClick = onSongLongClick,
                            onAddToPlaylist = onAddToPlaylist,
                            onRemoveFromPlaylist = onRemoveFromPlaylist,
                            onAlphabetClick = onAlphabetClick
                        )
                        1 -> PlaylistsPage(
                            songs = songs,
                            listState = listState,
                            currentSong = currentSong,
                            playlists = playlists,
                            selectedPlaylistName = selectedPlaylistName,
                            onPlaylistSelect = onPlaylistSelect,
                            onSongSelect = onSongSelect,
                            onSongLongClick = onSongLongClick,
                            onAddToPlaylist = onAddToPlaylist,
                            onRemoveFromPlaylist = onRemoveFromPlaylist,
                            onDeletePlaylist = onDeletePlaylist,
                            onRenamePlaylist = onRenamePlaylist
                        )
                        2 -> ArtistsPage(
                            songs = songs,
                            listState = listState,
                            currentSong = currentSong,
                            selectedArtist = selectedArtist,
                            onArtistSelect = { selectedArtist = it },
                            playlists = playlists,
                            onSongSelect = onSongSelect,
                            onSongLongClick = onSongLongClick,
                            onAddToPlaylist = onAddToPlaylist
                        )
                        else -> FoldersPage(
                            songs = songs,
                            listState = listState,
                            currentSong = currentSong,
                            selectedFolder = selectedFolder,
                            onFolderSelect = { selectedFolder = it },
                            playlists = playlists,
                            onSongSelect = onSongSelect,
                            onSongLongClick = onSongLongClick,
                            onAddToPlaylist = onAddToPlaylist
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicTracksPage(
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    playlists: List<String>,
    selectedPlaylistName: String?,
    onSongSelect: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    onRemoveFromPlaylist: (Song, String) -> Unit,
    onAlphabetClick: (String) -> Unit
) {
    if (songs.isEmpty()) {
        LibraryEmptyState("Nenhuma música encontrada")
    } else {
        SongCollection(
            songs = songs,
            listState = listState,
            currentSong = currentSong,
            playlists = playlists,
            selectedPlaylistName = selectedPlaylistName,
            onSongSelect = onSongSelect,
            onSongLongClick = onSongLongClick,
            onAddToPlaylist = onAddToPlaylist,
            onRemoveFromPlaylist = onRemoveFromPlaylist,
            showAlphabet = true,
            onAlphabetClick = onAlphabetClick
        )
    }
}

@Composable
private fun PlaylistsPage(
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    playlists: List<String>,
    selectedPlaylistName: String?,
    onPlaylistSelect: (String?) -> Unit,
    onSongSelect: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    onRemoveFromPlaylist: (Song, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit
) {
    var playlistToDelete by remember { mutableStateOf<String?>(null) }
    var playlistToRename by remember { mutableStateOf<String?>(null) }

    if (selectedPlaylistName != null && selectedPlaylistName != "VIEW_ALL_PLAYLISTS") {
        if (songs.isEmpty()) {
            LibraryEmptyState("Esta playlist está vazia")
        } else {
            SongCollection(
                songs = songs,
                listState = listState,
                currentSong = currentSong,
                playlists = playlists,
                selectedPlaylistName = selectedPlaylistName,
                onSongSelect = onSongSelect,
                onSongLongClick = onSongLongClick,
                onAddToPlaylist = onAddToPlaylist,
                onRemoveFromPlaylist = onRemoveFromPlaylist,
                showAlphabet = false,
                onAlphabetClick = {}
            )
        }
    } else if (playlists.isEmpty()) {
        LibraryEmptyState("Nenhuma playlist criada")
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(playlists.sorted(), key = { _, playlistName -> playlistName }) { _, playlistName ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(MottaShapes.card)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).clickable { onPlaylistSelect(playlistName) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(50.dp).clip(MottaShapes.thumbnail)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.QueueMusic, null, tint = MaterialTheme.colorScheme.primary) }
                        Spacer(Modifier.width(16.dp))
                        Text(playlistName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    IconButton(onClick = { playlistToDelete = playlistName }) {
                        Icon(Icons.Default.Delete, "Excluir", tint = Color.Red.copy(alpha = 0.6f))
                    }
                    IconButton(onClick = { playlistToRename = playlistName }) {
                        Icon(Icons.Default.Edit, "Renomear", tint = Color.Gray)
                    }
                }
                Divider(color = Color.White.copy(alpha = 0.05f), thickness = 1.dp)
            }
        }
    }

    playlistToDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            shape = MottaShapes.dialog,
            title = { Text("Excluir Playlist") },
            text = { Text("Quer deletar mesmo meu chapa?") },
            confirmButton = {
                Button(
                    onClick = { onDeletePlaylist(name); playlistToDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) { Text("Deletar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text("Cancelar", color = Color.Gray) }
            }
        )
    }
    playlistToRename?.let { oldName ->
        PlaylistNameDialog(
            title = "Renomear Playlist",
            initialName = oldName,
            confirmLabel = "Salvar",
            onDismiss = { playlistToRename = null },
            onConfirm = { newName ->
                onRenamePlaylist(oldName, newName)
                playlistToRename = null
            }
        )
    }
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MottaShapes.dialog,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome da Playlist") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ArtistsPage(
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    selectedArtist: String?,
    onArtistSelect: (String?) -> Unit,
    playlists: List<String>,
    onSongSelect: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit
) {
    val artistGroups = remember(songs) {
        songs.groupBy { it.artist.trim().ifBlank { "Artista Desconhecido" } }
    }
    val artistNames = artistGroups.keys.sortedBy { it.lowercase() }

    if (selectedArtist != null) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(selectedArtist, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { onArtistSelect(null) }) { Text("Todos os artistas") }
            }
            val artistSongs = artistGroups[selectedArtist].orEmpty()
            if (artistSongs.isEmpty()) {
                LibraryEmptyState("Nenhuma música encontrada para este artista", Modifier.weight(1f))
            } else {
                SongCollection(
                    songs = artistSongs,
                    listState = listState,
                    currentSong = currentSong,
                    playlists = playlists,
                    selectedPlaylistName = null,
                    onSongSelect = onSongSelect,
                    onSongLongClick = onSongLongClick,
                    onAddToPlaylist = onAddToPlaylist,
                    onRemoveFromPlaylist = { _, _ -> },
                    showAlphabet = false,
                    onAlphabetClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else if (artistNames.isEmpty()) {
        LibraryEmptyState("Nenhum artista encontrado")
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(artistNames, key = { _, artist -> artist }) { _, artist ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onArtistSelect(artist) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MusicNote, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Text(artist, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("${artistGroups[artist]?.size ?: 0} faixas", color = Color.Gray)
                }
                Divider(color = Color.White.copy(alpha = 0.05f), thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun FoldersPage(
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    selectedFolder: String?,
    onFolderSelect: (String?) -> Unit,
    playlists: List<String>,
    onSongSelect: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit
) {
    val folderGroups = remember(songs) { groupSongsByFolder(songs) }

    if (selectedFolder != null) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(selectedFolder, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { onFolderSelect(null) }) { Text("Todas as pastas") }
            }
            val folderSongs = folderGroups[selectedFolder].orEmpty()
            if (folderSongs.isEmpty()) {
                LibraryEmptyState("Nenhuma música encontrada nesta pasta", Modifier.weight(1f))
            } else {
                SongCollection(
                    songs = folderSongs,
                    listState = listState,
                    currentSong = currentSong,
                    playlists = playlists,
                    selectedPlaylistName = null,
                    onSongSelect = onSongSelect,
                    onSongLongClick = onSongLongClick,
                    onAddToPlaylist = onAddToPlaylist,
                    onRemoveFromPlaylist = { _, _ -> },
                    showAlphabet = false,
                    onAlphabetClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else if (folderGroups.isEmpty()) {
        LibraryEmptyState("Nenhuma pasta com áudio encontrada")
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(folderGroups.entries.toList(), key = { _, folder -> folder.key }) { _, folder ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onFolderSelect(folder.key) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Text(folder.key, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("${folder.value.size} faixas", color = Color.Gray)
                }
                Divider(color = Color.White.copy(alpha = 0.05f), thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun SongCollection(
    songs: List<Song>,
    listState: LazyListState,
    currentSong: Song?,
    playlists: List<String>,
    selectedPlaylistName: String?,
    onSongSelect: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    onRemoveFromPlaylist: (Song, String) -> Unit,
    showAlphabet: Boolean,
    onAlphabetClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                SongItem(
                    song = song,
                    isSelected = song.id == currentSong?.id,
                    onClick = { onSongSelect(song) },
                    onLongClick = { onSongLongClick(song) },
                    playlists = playlists,
                    currentPlaylist = selectedPlaylistName,
                    onAddToPlaylist = { onAddToPlaylist(song, it) },
                    onRemoveFromPlaylist = {
                        selectedPlaylistName?.let { onRemoveFromPlaylist(song, it) }
                    }
                )
                if (index < songs.size - 1) {
                    Divider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = Color.White.copy(alpha = 0.05f)
                    )
                }
            }
        }
        if (showAlphabet) AlphabetScroller(onAlphabetClick, Modifier.align(Alignment.CenterVertically))
    }
}

@Composable
private fun LibraryEmptyState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, style = MaterialTheme.typography.titleLarge, color = Color.Gray)
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AlphabetScroller(onAlphabetClick: (String) -> Unit, modifier: Modifier = Modifier) {
    val alphabet = remember { ('A'..'Z').map { it.toString() } + "#" }
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var bubbleLetter by remember { mutableStateOf<String?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    val currentOnAlphabetClick = rememberUpdatedState(onAlphabetClick)
    BoxWithConstraints(
        modifier = modifier.fillMaxHeight().width(80.dp).padding(vertical = 10.dp).testTag("alphabet-index")
    ) {
        val indexHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
        val selectLetterAt = remember(indexHeightPx, alphabet) {
            { y: Float ->
                val index = (y / indexHeightPx * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                val letter = alphabet[index]
                if (selectedLetter != letter) {
                    selectedLetter = letter
                    bubbleLetter = letter
                    currentOnAlphabetClick.value(letter)
                }
            }
        }
        val itemHeight = maxHeight / alphabet.size
        val bubbleIndex = alphabet.indexOf(bubbleLetter).coerceAtLeast(0)
        val bubbleOffset by animateDpAsState(
            targetValue = itemHeight * bubbleIndex + (itemHeight - 36.dp) / 2,
            animationSpec = tween(durationMillis = 120)
        )

        Box(
            modifier = Modifier.fillMaxSize().pointerInput(indexHeightPx, selectLetterAt) {
                detectVerticalDragGestures(
                    onDragStart = { position ->
                        isDragging = true
                        selectLetterAt(position.y)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        selectLetterAt(change.position.y)
                    },
                    onDragEnd = {
                        isDragging = false
                        selectedLetter = null
                    },
                    onDragCancel = {
                        isDragging = false
                        selectedLetter = null
                    }
                )
            }
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterEnd).width(40.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                alphabet.forEach { letter ->
                    val isSelected = selectedLetter == letter
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.25f else 1f,
                        animationSpec = tween(durationMillis = 120)
                    )
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().clip(MottaShapes.indexLetter)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable {
                                selectedLetter = letter
                                bubbleLetter = letter
                                currentOnAlphabetClick.value(letter)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            letter,
                            modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = isDragging && selectedLetter != null,
                modifier = Modifier.align(Alignment.TopStart).offset(y = bubbleOffset),
                enter = fadeIn(animationSpec = tween(100)) + scaleIn(animationSpec = tween(100)),
                exit = fadeOut(animationSpec = tween(120)) + scaleOut(animationSpec = tween(120))
            ) {
                Surface(
                    modifier = Modifier.size(36.dp).testTag("alphabet-bubble"),
                    shape = MottaShapes.card,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            bubbleLetter.orEmpty(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditSongDialog(song: Song, onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.artist) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MottaShapes.dialog,
        title = { Text("Editar Informações") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artista") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onConfirm(title, artist) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SongItem(song: Song, isSelected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit, playlists: List<String>, currentPlaylist: String? = null, onAddToPlaylist: (String) -> Unit, onRemoveFromPlaylist: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
    var showPlaylistMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            .clip(MottaShapes.card)
            .testTag("song-card-${song.id}")
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(50.dp).clip(MottaShapes.thumbnail).background(Color.DarkGray), Alignment.Center) {
            AlbumArtwork(song.albumId, Modifier.fillMaxSize())
            if (isSelected) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)), Alignment.Center) { Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(24.dp)) }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.titleMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, "Opções", tint = Color.White.copy(alpha = 0.6f)) }
            DropdownMenu(showMenu, { showMenu = false }, modifier = Modifier.background(Color(0xFF2C2C2C))) {
                DropdownMenuItem(text = { Text("Editar", color = Color.White) }, onClick = { showMenu = false; onLongClick() })
                DropdownMenuItem(text = { Text("Adicionar na playlist", color = Color.White) }, onClick = { showMenu = false; showPlaylistMenu = true })
                if (currentPlaylist != null && currentPlaylist != "VIEW_ALL_PLAYLISTS") DropdownMenuItem(text = { Text("Remover desta playlist", color = Color.Red) }, onClick = { showMenu = false; onRemoveFromPlaylist() })
            }
            DropdownMenu(showPlaylistMenu, { showPlaylistMenu = false }, modifier = Modifier.background(Color(0xFF2C2C2C))) {
                if (playlists.isEmpty()) DropdownMenuItem(text = { Text("Nenhuma playlist", color = Color.Gray) }, onClick = { showPlaylistMenu = false })
                playlists.forEach { playlist -> DropdownMenuItem(text = { Text(playlist, color = Color.White) }, onClick = { onAddToPlaylist(playlist); showPlaylistMenu = false }) }
            }
        }
    }
}

@Composable
fun PlaybackControls(
    song: Song,
    isPlaying: Boolean,
    currentPosition: Float,
    duration: Float,
    isMinimized: Boolean,
    onToggleMinimize: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onStop: () -> Unit,
    isShuffleEnabled: Boolean,
    onShuffleToggle: () -> Unit
) {
    var sliderPosition by remember(currentPosition) { mutableStateOf(currentPosition) }
    var isDragging by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("playback-controls-surface"),
        shadowElevation = 16.dp,
        shape = MottaShapes.miniPlayer,
        color = Color(0xFF1E1E1E)
    ) {
        Column(Modifier.fillMaxWidth().padding(if (isMinimized) 8.dp else 20.dp)) {
            if (isMinimized) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtwork(song.albumId, Modifier.size(40.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            song.title,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            song.artist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = onShuffleToggle) {
                        Icon(
                            Icons.Default.Shuffle,
                            "Aleatório",
                            tint = if (isShuffleEnabled) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                    IconButton(onClick = onPlayPauseClick) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            if (isPlaying) "Pausar" else "Reproduzir",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onToggleMinimize) { Icon(Icons.Default.KeyboardArrowUp, "Expandir", tint = Color.Gray) }
                    IconButton(onClick = onStop) { Icon(Icons.Default.Close, "Fechar", tint = Color.Gray) }
                }
                LinearProgressIndicator(
                    progress = if (duration > 0f) (currentPosition / duration).coerceIn(0f, 1f) else 0f,
                    modifier = Modifier.fillMaxWidth().testTag("mini-player-progress"),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Gray.copy(alpha = 0.3f)
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArtwork(song.albumId, Modifier.size(60.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onToggleMinimize) { Icon(Icons.Default.KeyboardArrowDown, "Minimizar", tint = Color.Gray) }
                    IconButton(onClick = onStop) { Icon(Icons.Default.Close, "Fechar", tint = Color.Gray) }
                }
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = if (isDragging) sliderPosition else (if (duration > 0) currentPosition.coerceIn(0f, duration) else 0f),
                    onValueChange = { isDragging = true; sliderPosition = it },
                    onValueChangeFinished = { onSeek(sliderPosition); isDragging = false },
                    valueRange = 0f..(if (duration > 0) duration else 1f),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.Gray.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                    IconButton(onClick = onShuffleToggle) {
                        Icon(
                            Icons.Default.Shuffle,
                            "Aleatório",
                            tint = if (isShuffleEnabled) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                    IconButton(onClick = onPreviousClick) { Icon(Icons.Default.SkipPrevious, "Anterior", tint = Color.White, modifier = Modifier.size(32.dp)) }
                    FloatingActionButton(onClick = onPlayPauseClick, containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.Black) { Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) "Pausar" else "Reproduzir", modifier = Modifier.size(36.dp)) }
                    IconButton(onClick = onNextClick) { Icon(Icons.Default.SkipNext, "Próxima", tint = Color.White, modifier = Modifier.size(32.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MinimumDurationDialog(
    minimumDurationSeconds: Int,
    isEnabled: Boolean,
    onDismiss: () -> Unit,
    onApply: (Int, Boolean) -> Unit
) {
    var selectedDurationSeconds by remember(minimumDurationSeconds, isEnabled) {
        mutableStateOf((minimumDurationSeconds.takeIf { it > 0 } ?: 30).coerceIn(1, 600).toFloat())
    }
    var filterEnabled by remember(isEnabled) { mutableStateOf(isEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MottaShapes.dialog,
        title = { Text("Duração mínima") },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ocultar faixas curtas")
                    Switch(checked = filterEnabled, onCheckedChange = { filterEnabled = it })
                }
                Text(
                    text = if (filterEnabled) {
                        "Mínimo: ${selectedDurationSeconds.roundToInt()} segundos"
                    } else {
                        "Filtro desativado"
                    },
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = selectedDurationSeconds,
                    onValueChange = { selectedDurationSeconds = it },
                    valueRange = 1f..600f,
                    steps = 598,
                    enabled = filterEnabled
                )
            }
        },
        confirmButton = {
            Button(onClick = { onApply(selectedDurationSeconds.roundToInt(), filterEnabled) }) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
