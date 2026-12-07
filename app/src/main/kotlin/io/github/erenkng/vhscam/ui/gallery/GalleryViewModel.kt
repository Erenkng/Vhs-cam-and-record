package io.github.erenkng.vhscam.ui.gallery

import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.erenkng.vhscam.AppContainer
import io.github.erenkng.vhscam.media.CapturedMedia
import io.github.erenkng.vhscam.media.RollState
import io.github.erenkng.vhscam.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-off messages for the viewer's snackbar. */
enum class GalleryMessage { GIF_SAVED, GIF_FAILED, TV_SAVED, TV_FAILED }

class GalleryViewModel(private val container: AppContainer) : ViewModel() {

    private val media = container.media

    private val _items = MutableStateFlow<List<CapturedMedia>?>(null)

    /** Everything in DCIM/VHS Cam, newest first; null while loading. */
    val items: StateFlow<List<CapturedMedia>?> = _items.asStateFlow()

    /** 0..1 while a GIF is being made, null otherwise. */
    val gifProgress: StateFlow<Float?> = container.gifMaker.progress

    /** 0..1 while a tape is being put on TV, null otherwise. */
    val tvProgress: StateFlow<Float?> = container.tvExporter.progress

    private val _messages = MutableSharedFlow<GalleryMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<GalleryMessage> = _messages.asSharedFlow()

    /** The single-use camera's rolls, shown at the top while they are at the lab. */
    val rolls: StateFlow<RollState> = container.rolls.state

    /** How many shots fit across the grid. */
    val columns: StateFlow<Int> = container.settings.settings
        .map { it.galleryColumns }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings.GALLERY_COLUMNS_DEFAULT)

    fun setColumns(columns: Int) {
        viewModelScope.launch { container.settings.update { it.copy(galleryColumns = columns.coerceIn(AppSettings.GALLERY_COLUMNS)) } }
    }

    init {
        viewModelScope.launch {
            media.version.collect { _items.value = media.loadAll() }
        }
        // Prints that are ready come out when the gallery opens.
        container.appScope.launch { container.rolls.develop() }
    }

    fun delete(item: CapturedMedia) = delete(listOf(item))

    /** Deletes [items], and the originals kept for the photos among them. */
    fun delete(items: List<CapturedMedia>) {
        viewModelScope.launch {
            for (item in items) {
                if (media.delete(item) && !item.isVideo) container.originals.delete(ContentUris.parseId(item.uri))
            }
        }
    }

    /** Whether the photo kept its original, so its look can change. */
    suspend fun hasOriginal(item: CapturedMedia): Boolean {
        if (item.isVideo || item.isGif) return false
        val id = ContentUris.parseId(item.uri)
        return withContext(Dispatchers.IO) { container.originals.has(id) }
    }

    /** Makes a GIF of [item] from [startMillis] on. Keeps going if the user leaves the gallery. */
    fun makeGif(item: CapturedMedia, startMillis: Long) {
        if (gifProgress.value != null) return
        container.appScope.launch {
            val result = runCatching { container.gifMaker.fromVideo(item.uri, startMillis) }
            result.exceptionOrNull()?.let { Log.e(TAG, "Making a GIF failed", it) }
            _messages.tryEmit(if (result.isSuccess) GalleryMessage.GIF_SAVED else GalleryMessage.GIF_FAILED)
        }
    }

    /** Puts [item] on an old TV as a 9:16 clip. Keeps going if the user leaves the gallery. */
    fun makeTvClip(item: CapturedMedia) {
        if (tvProgress.value != null) return
        container.appScope.launch {
            val result = runCatching { container.tvExporter.export(item.uri) }
            result.exceptionOrNull()?.let { Log.e(TAG, "Making a TV clip failed", it) }
            _messages.tryEmit(if (result.isSuccess) GalleryMessage.TV_SAVED else GalleryMessage.TV_FAILED)
        }
    }

    companion object {
        private const val TAG = "GalleryViewModel"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { GalleryViewModel(container) }
        }

        fun share(context: Context, item: CapturedMedia) = share(context, listOf(item))

        /** Offers [items] to other apps: one as itself, several together. */
        fun share(context: Context, items: List<CapturedMedia>) {
            val first = items.firstOrNull() ?: return
            val send = if (items.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = first.mimeType
                    putExtra(Intent.EXTRA_STREAM, first.uri)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = sharedType(items.map { it.mimeType })
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri }))
                    // The read grant covers every shot through the clip, not just the first.
                    clipData = ClipData.newRawUri(null, first.uri).apply {
                        items.drop(1).forEach { addItem(ClipData.Item(it.uri)) }
                    }
                }
            }
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        /** The narrowest MIME type that covers all of [types], e.g. any image for JPEGs and GIFs together. */
        internal fun sharedType(types: List<String>): String {
            val distinct = types.distinct()
            if (distinct.size == 1) return distinct.single()
            val kinds = distinct.map { it.substringBefore('/') }.distinct()
            return if (kinds.size == 1) "${kinds.single()}/*" else "*/*"
        }
    }
}
