package com.example.appmusicav3.data.library

import android.database.ContentObserver
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.net.Uri
import com.example.appmusicav3.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

data class MusicLibraryState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val permissionRequired: Boolean = false,
    val errorMessage: String? = null
)

class MusicLibraryRepository(
    context: Context,
    private val dataSource: AudioDataSource = MediaStoreAudioDataSource(context.contentResolver),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val permissionChecker: (Context) -> Boolean = AudioPermission::hasReadPermission
) {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver
    private val refreshMutex = Mutex()
    private val mutableState = MutableStateFlow(MusicLibraryState())
    private var contentObserver: ContentObserver? = null
    private var pendingRefresh: Job? = null

    val state: StateFlow<MusicLibraryState> = mutableState.asStateFlow()

    suspend fun refresh() {
        refreshMutex.withLock {
            if (!permissionChecker(appContext)) {
                mutableState.value = MusicLibraryState(permissionRequired = true)
                return@withLock
            }

            mutableState.value = mutableState.value.copy(
                isLoading = true,
                permissionRequired = false,
                errorMessage = null
            )

            try {
                val songs = withContext(ioDispatcher) { dataSource.queryAudio() }
                    .asSequence()
                    .filter { it.displayName.endsWith(".mp3", ignoreCase = true) }
                    .sortedWith(compareBy<Song> { it.title.lowercase(Locale.ROOT) }.thenBy { it.id })
                    .toList()
                mutableState.value = MusicLibraryState(songs = songs)
            } catch (exception: SecurityException) {
                mutableState.value = MusicLibraryState(permissionRequired = true)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    errorMessage = exception.localizedMessage ?: "Não foi possível carregar as músicas."
                )
            }
        }
    }

    fun startObserving(scope: CoroutineScope) {
        if (contentObserver != null) return

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                scheduleRefresh(scope)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                scheduleRefresh(scope)
            }
        }
        contentObserver = observer
        contentResolver.registerContentObserver(audioCollectionUri(), true, observer)
    }

    fun stopObserving() {
        pendingRefresh?.cancel()
        pendingRefresh = null
        contentObserver?.let(contentResolver::unregisterContentObserver)
        contentObserver = null
    }

    private fun scheduleRefresh(scope: CoroutineScope) {
        pendingRefresh?.cancel()
        pendingRefresh = scope.launch {
            delay(250)
            refresh()
        }
    }
}