package com.example.joyit.feature.files

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.IntentSender
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.joyit.data.files.OpResult
import com.example.joyit.domain.model.AudioAlbum
import com.example.joyit.domain.model.DetailRow
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.model.VideoFolder
import com.example.joyit.feature.playlists.PlaylistPickerViewModel
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.playback.AudioVibeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

sealed interface AlbumActionTarget {
    val title: String
    val subtitle: String

    data class Video(val folder: VideoFolder) : AlbumActionTarget {
        override val title: String get() = folder.name
        override val subtitle: String
            get() = if (folder.videoCount == 1) "1 video" else "${folder.videoCount} videos"
    }

    data class Audio(val album: AudioAlbum) : AlbumActionTarget {
        override val title: String get() = album.name
        override val subtitle: String
            get() = if (album.songCount == 1) "1 song" else "${album.songCount} songs"
    }

    data class CustomFolder(val type: MediaType, val folder: MediaFolderOption) : AlbumActionTarget {
        override val title: String get() = folder.name
        override val subtitle: String
            get() = "Empty album · ${folder.relativePath.trimEnd('/')}"
    }
}

sealed interface ActionDialog {
    data class Rename(val target: MediaTarget, val initial: String) : ActionDialog
    data class Delete(val targets: List<MediaTarget>) : ActionDialog
    data class Details(val target: MediaTarget, val rows: List<DetailRow>) : ActionDialog
    data class AddToPlaylist(val targets: List<MediaTarget>) : ActionDialog
    data class CopyOrMove(val targets: List<MediaTarget>, val initialMove: Boolean = true) : ActionDialog
    data class CreateAlbum(val type: MediaType) : ActionDialog
    data class RenameAlbum(val target: AlbumActionTarget) : ActionDialog
    data class ConvertToAudio(val target: MediaTarget, val previewBase: String) : ActionDialog
    data class SaveAudioMode(val target: MediaTarget, val previewBase: String) : ActionDialog
    data class Confirm(
        val title: String,
        val message: String,
        val confirmText: String,
        val onConfirm: () -> Unit,
    ) : ActionDialog
}

/** Any screen reads this to open the three-dot menu of a file. Provided once, in JoyApp. */
val LocalMediaActions = staticCompositionLocalOf<MediaActionsController> {
    error("MediaActionsController is not provided")
}

@Composable
fun ProvideSelectAll(source: () -> List<MediaTarget>) {
    val controller = LocalMediaActions.current
    val token = remember { Any() }
    SideEffect { controller.setSelectAllSource(token, source) }
    DisposableEffect(token) { onDispose { controller.clearSelectAllSource(token) } }
}

private class PendingWrite(
    val op: suspend () -> OpResult,
    val successMessage: String,
    val rerun: Boolean,
    val onSuccess: (suspend () -> Unit)? = null,
    val isDelete: Boolean = false,
)

@Stable
class MediaActionsController(
    private val viewModel: MediaActionsViewModel,
    private val picker: PlaylistPickerViewModel,
    private val scope: CoroutineScope,
    private val context: Context,
) {
    var menuTarget by mutableStateOf<MediaTarget?>(null)
        private set

    var albumMenuTarget by mutableStateOf<AlbumActionTarget?>(null)
        private set

    var menuPlaylistId by mutableStateOf<Long?>(null)
        private set

    var dialog by mutableStateOf<ActionDialog?>(null)
        private set
    var toast by mutableStateOf<String?>(null)
        private set

    var changeTick by mutableIntStateOf(0)
        private set

    val trashSupported: Boolean get() = viewModel.trashSupported
    val currentVibeState: StateFlow<AudioVibeState> get() = viewModel.currentVibeState

    var onPlayVideo: (Long) -> Unit = {}
    var launchConsent: (IntentSender) -> Unit = {}

    var activePlaylistId by mutableStateOf<Long?>(null)

    private var pending: PendingWrite? = null

    // ---- Selection ----

    var selection by mutableStateOf<Map<String, MediaTarget>>(emptyMap())
        private set

    val selecting: Boolean get() = selection.isNotEmpty()
    val selectedCount: Int get() = selection.size

    val allSelected: Boolean
        get() {
            val all = selectAllSource?.invoke().orEmpty()
            return all.isNotEmpty() && all.all { isSelected(it) }
        }

    private var selectAllToken: Any? = null
    private var selectAllSource: (() -> List<MediaTarget>)? = null

    private fun keyOf(target: MediaTarget) = "${target.type.name}:${target.id}"

    fun isSelected(target: MediaTarget): Boolean = selection.containsKey(keyOf(target))

    fun toggleSelect(target: MediaTarget) {
        val key = keyOf(target)
        selection = if (selection.containsKey(key)) selection - key else selection + (key to target)
    }

    fun clearSelection() {
        if (selection.isNotEmpty()) selection = emptyMap()
    }

    fun selectAll() {
        val all = selectAllSource?.invoke().orEmpty()
        if (all.isEmpty()) return
        if (all.all { isSelected(it) }) {
            clearSelection()
        } else {
            selection = all.associateBy { keyOf(it) }
        }
    }

    fun setSelectAllSource(token: Any, source: () -> List<MediaTarget>) {
        selectAllToken = token
        selectAllSource = source
    }

    fun clearSelectAllSource(token: Any) {
        if (selectAllToken === token) {
            selectAllToken = null
            selectAllSource = null
        }
    }

    fun favoriteSelected() {
        val targets = selection.values.toList()
        if (targets.isEmpty()) return
        scope.launch {
            val added = viewModel.toggleFavorites(targets)
            toast = if (added) "Added to favorites" else "Removed from favorites"
            clearSelection()
        }
    }

    fun addSelectedToPlaylist() = askAddToPlaylist(selection.values.toList())

    fun copyOrMoveSelected() = askCopyOrMove(selection.values.toList(), initialMove = true)

    fun removeSelectedFromPlaylist() {
        val playlistId = activePlaylistId ?: return
        val targets = selection.values.toList()
        if (targets.isEmpty()) return
        scope.launch {
            targets.forEach { picker.remove(playlistId, it) }
            toast = if (targets.size == 1) "Removed from playlist" else "${targets.size} removed from playlist"
            clearSelection()
        }
    }

    fun shareSelected() {
        val targets = selection.values.toList()
        if (targets.isEmpty()) return
        try {
            context.startActivity(viewModel.shareIntent(targets))
            clearSelection()
        } catch (e: ActivityNotFoundException) {
            toast = "No app can share these files."
        }
    }

    fun deleteSelected() {
        val targets = selection.values.toList()
        if (targets.isEmpty()) return
        askDelete(targets)
    }

    // ---- Favorites, messages ----

    fun favoriteFlow(target: MediaTarget?): Flow<Boolean> =
        if (target == null) flowOf(false) else viewModel.isFavorite(target)

    fun showMessage(message: String) {
        toast = message
    }

    fun deleteMessage(count: Int): String {
        val what = if (count == 1) "the selected file" else "the $count selected files"
        return if (viewModel.trashSupported) {
            "Are you sure you want to delete $what? It goes to the Recycle bin and Android removes it for good after 30 days."
        } else {
            "Are you sure you want to delete $what? This Android version has no Recycle bin, so it is deleted permanently."
        }
    }

    // ---- Menu and dialogs ----

    fun openMenu(target: MediaTarget) {
        albumMenuTarget = null
        menuPlaylistId = activePlaylistId
        menuTarget = target
    }

    fun closeMenu() {
        menuTarget = null
    }

    fun openAlbumMenu(target: AlbumActionTarget) {
        menuTarget = null
        albumMenuTarget = target
    }

    fun closeAlbumMenu() {
        albumMenuTarget = null
    }

    fun dismissDialog() {
        dialog = null
    }

    fun clearToast() {
        toast = null
    }

    fun confirm(title: String, message: String, confirmText: String, onConfirm: () -> Unit) {
        dialog = ActionDialog.Confirm(title, message, confirmText, onConfirm)
    }

    // ---- Menu actions ----

    fun play(target: MediaTarget) {
        closeMenu()
        if (target.type == MediaType.VIDEO) {
            onPlayVideo(target.id)
        } else {
            scope.launch { viewModel.playAudio(target) }
        }
    }

    fun toggleFavorite(target: MediaTarget) {
        closeMenu()
        scope.launch {
            toast = if (viewModel.toggleFavorite(target)) "Added to favorites" else "Removed from favorites"
        }
    }

    fun share(target: MediaTarget) {
        closeMenu()
        try {
            context.startActivity(viewModel.shareIntent(listOf(target)))
        } catch (e: ActivityNotFoundException) {
            toast = "No app can share this file."
        }
    }

    fun askRename(target: MediaTarget) {
        closeMenu()
        scope.launch { dialog = ActionDialog.Rename(target, viewModel.baseName(target)) }
    }

    fun confirmRename(target: MediaTarget, name: String) {
        dialog = null
        run({ viewModel.rename(target, name) }, "Renamed")
    }

    fun askDelete(targets: List<MediaTarget>) {
        closeMenu()
        if (viewModel.trashSupported) {
            confirmDelete(targets)
        } else {
            dialog = ActionDialog.Delete(targets)
        }
    }

    fun confirmDelete(targets: List<MediaTarget>) {
        dialog = null
        run(
            op = { viewModel.trash(targets) },
            successMessage = if (viewModel.trashSupported) "Moved to Recycle bin" else "Deleted",
            isDelete = true,
        )
    }

    fun showDetails(target: MediaTarget) {
        closeMenu()
        scope.launch { dialog = ActionDialog.Details(target, viewModel.details(target)) }
    }

    suspend fun isConverted(target: MediaTarget): Boolean = viewModel.isConverted(target)

    fun askConvertToAudio(target: MediaTarget) {
        closeMenu()
        scope.launch {
            if (viewModel.isConverted(target)) {
                toast = "This video was already converted to audio."
                return@launch
            }
            val base = viewModel.baseName(target)
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .trim()
                .ifBlank { "audio" }
            dialog = ActionDialog.ConvertToAudio(target, base)
        }
    }

    fun confirmConvertToAudio(target: MediaTarget, options: AudioExportOptions) {
        dialog = null
        if (!viewModel.convertToAudio(target, options)) {
            toast = "Another export is already in progress."
        }
    }

    fun askSaveAudioMode(target: MediaTarget) {
        closeMenu()
        scope.launch {
            val base = viewModel.baseName(target)
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .trim()
                .ifBlank { "audio" }
            dialog = ActionDialog.SaveAudioMode(target, base)
        }
    }

    fun confirmSaveAudioMode(
        target: MediaTarget,
        vibe: AudioVibeState,
        options: AudioExportOptions = AudioExportOptions(),
    ) {
        dialog = null
        if (!viewModel.convertWithVibe(target, vibe, options)) {
            toast = "Another export is already in progress."
        }
    }

    // ---- Copy / Move & Folders ----

    fun askCopyOrMove(targets: List<MediaTarget>, initialMove: Boolean = true) {
        if (targets.isEmpty()) return
        closeMenu()
        val types = targets.map { it.type }.distinct()
        if (types.size > 1) {
            toast = "Please select either videos or audio files together."
            return
        }
        dialog = ActionDialog.CopyOrMove(targets, initialMove)
    }

    suspend fun loadFolders(type: MediaType): List<MediaFolderOption> = viewModel.listFolders(type)

    fun customFoldersFlow(type: MediaType): Flow<List<MediaFolderOption>> =
        viewModel.observeCustomFolders(type)

    suspend fun createCustomFolder(type: MediaType, name: String): MediaFolderOption? {
        val result = viewModel.createCustomFolder(type, name)
        return result.fold(
            onSuccess = { it },
            onFailure = {
                toast = it.message ?: "Could not create album."
                null
            },
        )
    }

    fun confirmCopyOrMove(
        targets: List<MediaTarget>,
        destRelativePath: String,
        move: Boolean,
    ) {
        dialog = null
        val folderName = destRelativePath.trimEnd('/').substringAfterLast('/', destRelativePath)
        val count = targets.size
        val message = if (move) {
            if (count == 1) "Moved to $folderName" else "$count files moved to $folderName"
        } else {
            if (count == 1) "Copied to $folderName" else "$count files copied to $folderName"
        }
        run({ viewModel.copyOrMove(targets, destRelativePath, move) }, message)
    }

    // ---- Album / Folder Create, Rename, Delete ----

    fun askCreateAlbum(type: MediaType) {
        closeAlbumMenu()
        dialog = ActionDialog.CreateAlbum(type)
    }

    fun confirmCreateAlbum(type: MediaType, name: String) {
        dialog = null
        scope.launch {
            val result = viewModel.createCustomFolder(type, name)
            result.fold(
                onSuccess = { finish("\"${it.name}\" created") },
                onFailure = { toast = it.message ?: "Could not create album." },
            )
        }
    }

    fun askRenameAlbum(target: AlbumActionTarget) {
        closeAlbumMenu()
        dialog = ActionDialog.RenameAlbum(target)
    }

    fun confirmRenameAlbum(target: AlbumActionTarget, newName: String) {
        dialog = null
        when (target) {
            is AlbumActionTarget.CustomFolder -> {
                scope.launch {
                    viewModel.renameCustomFolder(target.type, target.folder.relativePath, newName).fold(
                        onSuccess = { finish("Renamed to \"${it.name}\"") },
                        onFailure = { toast = it.message ?: "Could not rename album." },
                    )
                }
            }

            is AlbumActionTarget.Video -> {
                run(
                    op = { viewModel.renameVideoFolder(target.folder.bucketId, target.folder.name, newName) },
                    successMessage = "Album renamed",
                )
            }

            is AlbumActionTarget.Audio -> {
                run(
                    op = { viewModel.renameAudioAlbum(target.album.albumId, target.album.name, newName) },
                    successMessage = "Album renamed",
                )
            }
        }
    }

    fun askDeleteAlbum(target: AlbumActionTarget) {
        closeAlbumMenu()
        val message = when (target) {
            is AlbumActionTarget.CustomFolder ->
                "Remove the empty album \"${target.title}\"?"

            is AlbumActionTarget.Video -> {
                val countText = if (target.folder.videoCount == 1) "1 video" else "${target.folder.videoCount} videos"
                if (viewModel.trashSupported) {
                    "Move \"${target.title}\" ($countText) to the Recycle bin? Android removes it after 30 days."
                } else {
                    "Delete \"${target.title}\" and its $countText permanently? This cannot be undone."
                }
            }

            is AlbumActionTarget.Audio -> {
                val countText = if (target.album.songCount == 1) "1 song" else "${target.album.songCount} songs"
                if (viewModel.trashSupported) {
                    "Move \"${target.title}\" ($countText) to the Recycle bin? Android removes it after 30 days."
                } else {
                    "Delete \"${target.title}\" and its $countText permanently? This cannot be undone."
                }
            }
        }
        dialog = ActionDialog.Confirm(
            title = "Delete album?",
            message = message,
            confirmText = "Delete",
            onConfirm = { performDeleteAlbum(target) },
        )
    }

    private fun performDeleteAlbum(target: AlbumActionTarget) {
        when (target) {
            is AlbumActionTarget.CustomFolder -> {
                scope.launch {
                    viewModel.deleteCustomFolder(target.type, target.folder.relativePath)
                    viewModel.notifyLibraryChanged()
                    finish("Empty album removed")
                }
            }

            is AlbumActionTarget.Video -> {
                val msg = if (viewModel.trashSupported) "Moved to Recycle bin" else "Album deleted"
                run(
                    op = { viewModel.deleteVideoFolder(target.folder.bucketId, target.folder.name) },
                    successMessage = msg,
                    onSuccess = { viewModel.cleanupCustomFolder(MediaType.VIDEO, target.folder.name) },
                    isDelete = true,
                )
            }

            is AlbumActionTarget.Audio -> {
                val msg = if (viewModel.trashSupported) "Moved to Recycle bin" else "Album deleted"
                run(
                    op = { viewModel.deleteAudioAlbum(target.album.albumId, target.album.name) },
                    successMessage = msg,
                    onSuccess = { viewModel.cleanupCustomFolder(MediaType.AUDIO, target.album.name) },
                    isDelete = true,
                )
            }
        }
    }

    // ---- Playlists ----

    fun askAddToPlaylist(targets: List<MediaTarget>) {
        if (targets.isEmpty()) return
        closeMenu()
        dialog = ActionDialog.AddToPlaylist(targets)
    }

    fun playlistsFlow(type: MediaType): Flow<List<Playlist>> = picker.playlists(type)

    fun createPlaylist(name: String, type: MediaType) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        scope.launch { picker.create(clean, type) }
    }

    fun addToPlaylist(targets: List<MediaTarget>, playlist: Playlist) {
        dialog = null
        scope.launch {
            picker.add(playlist.id, targets)
            toast = "Added to \"${playlist.name}\""
            clearSelection()
        }
    }

    fun removeFromPlaylist(target: MediaTarget) {
        val playlistId = menuPlaylistId ?: return
        closeMenu()
        scope.launch {
            picker.remove(playlistId, target)
            toast = "Removed from playlist"
        }
    }

    // ---- Recycle bin ----

    fun restore(targets: List<MediaTarget>) {
        run({ viewModel.restore(targets) }, "Restored")
    }

    fun askDeleteForever(targets: List<MediaTarget>, title: String, message: String) {
        if (viewModel.trashSupported) {
            run(
                op = { viewModel.deleteForever(targets) },
                successMessage = "Deleted permanently",
                isDelete = true,
            )
        } else {
            dialog = ActionDialog.Confirm(title, message, "Delete forever") {
                run(
                    op = { viewModel.deleteForever(targets) },
                    successMessage = "Deleted permanently",
                    isDelete = true,
                )
            }
        }
    }

    // ---- Running a write ----

    private fun run(
        op: suspend () -> OpResult,
        successMessage: String,
        onSuccess: (suspend () -> Unit)? = null,
        isDelete: Boolean = false,
    ) {
        scope.launch { handle(op(), op, successMessage, onSuccess, isDelete) }
    }

    private suspend fun handle(
        result: OpResult,
        op: suspend () -> OpResult,
        successMessage: String,
        onSuccess: (suspend () -> Unit)?,
        isDelete: Boolean,
    ) {
        when (result) {
            OpResult.Done -> {
                if (isDelete) viewModel.notifyDeleteCompleted()
                onSuccess?.invoke()
                viewModel.notifyLibraryChanged()
                finish(successMessage)
            }

            is OpResult.Failed -> {
                if (isDelete) viewModel.clearPendingDeletedTargets()
                toast = result.message
            }

            is OpResult.NeedsConsent -> {
                pending = PendingWrite(op, successMessage, result.rerun, onSuccess, isDelete)
                launchConsent(result.sender)
            }
        }
    }

    fun onConsentResult(approved: Boolean) {
        val write = pending ?: return
        pending = null
        when {
            !approved -> {
                if (write.isDelete) viewModel.clearPendingDeletedTargets()
                toast = "Cancelled"
            }
            !write.rerun -> scope.launch {
                if (write.isDelete) viewModel.notifyDeleteCompleted()
                write.onSuccess?.invoke()
                viewModel.notifyLibraryChanged()
                finish(write.successMessage)
            }

            else -> scope.launch {
                handle(write.op(), write.op, write.successMessage, write.onSuccess, write.isDelete)
            }
        }
    }

    private fun finish(message: String) {
        toast = message
        changeTick++
        clearSelection()
    }
}

@Composable
fun rememberMediaActions(onPlayVideo: (Long) -> Unit): MediaActionsController {
    val viewModel: MediaActionsViewModel = hiltViewModel()
    val picker: PlaylistPickerViewModel = hiltViewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(viewModel, picker) { MediaActionsController(viewModel, picker, scope, context) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        controller.onConsentResult(result.resultCode == Activity.RESULT_OK)
    }
    SideEffect {
        controller.onPlayVideo = onPlayVideo
        controller.launchConsent = { sender ->
            launcher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }
    return controller
}