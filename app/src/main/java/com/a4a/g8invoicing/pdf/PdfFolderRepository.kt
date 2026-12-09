package com.a4a.g8invoicing.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.a4a.g8invoicing.pdf.PdfFolderController
import com.a4a.g8invoicing.pdf.PdfFolderEvent
import com.a4a.g8invoicing.pdf.PdfFolderState
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android-side implementation of [PdfFolderController]. Holds the
 * persisted SAF tree URI (null → system Downloads/g8 fallback) + its
 * display name, and exposes:
 *
 *  - [state]: reactive view consumed by Mon compte > Sauvegarde to
 *    render the "Les PDF sont enregistrés dans « X »" sentence.
 *  - [events]: one-shot [PdfFolderEvent.ChangeRequested] emitted by
 *    [requestChangeFolder]; MainCompose observes and launches the SAF
 *    tree picker. On picker success the caller invokes [onFolderPicked]
 *    to persist the URI + take persistable permission.
 *  - [getFolderUri]: synchronous read for [PdfFileManager] to redirect
 *    MediaStore writes to the user-picked tree on Android 10+. When
 *    null, the PDF generator falls back to its original MediaStore
 *    insert in Download/g8.
 */
class PdfFolderRepository(
    private val context: Context,
    private val settings: Settings,
    private val defaultDisplayName: String,
    // Peek into the sibling auto-backup module so we never release a SAF
    // URI it still relies on. After the "Unify folders" modal both modules
    // point at the same tree — Android grants are per-(package, uri), so
    // releasing here would silently strip the backup module's write access.
    // Supplied via Koin (lazy lambda to avoid a circular bind).
    private val peekSharedUri: () -> Uri? = { null },
) : PdfFolderController {

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<PdfFolderState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PdfFolderEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )
    override val events: SharedFlow<PdfFolderEvent> = _events.asSharedFlow()

    override fun requestChangeFolder() {
        _events.tryEmit(PdfFolderEvent.ChangeRequested)
    }

    // ---- Android-only entry points ----------------------------------------

    fun onFolderPicked(uri: Uri) {
        try {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            // Take the new grant FIRST — if it throws, the old folder is
            // still intact.
            val previousUri = getFolderUri()
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            if (previousUri != null && previousUri != uri) {
                releaseUriIfNotShared(previousUri, takeFlags)
            }

            val displayName = resolveDisplayName(uri) ?: uri.lastPathSegment.orEmpty()
            settings.putString(KEY_FOLDER_URI, uri.toString())
            settings.putString(KEY_FOLDER_DISPLAY_NAME, displayName)
            _state.value = loadState()
        } catch (e: Exception) {
            Log.w(TAG, "onFolderPicked failed", e)
            clearFolder()
        }
    }

    fun clearFolder() {
        releaseCurrentUriPermission()
        settings.remove(KEY_FOLDER_URI)
        settings.remove(KEY_FOLDER_DISPLAY_NAME)
        _state.value = loadState()
    }

    fun getFolderUri(): Uri? =
        settings.getStringOrNull(KEY_FOLDER_URI)?.let { Uri.parse(it) }

    // ---- Internal helpers --------------------------------------------------

    private fun releaseCurrentUriPermission() {
        val current = getFolderUri() ?: return
        releaseUriIfNotShared(
            current,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    }

    // Release the SAF grant only if no sibling module still relies on this
    // URI. Android grants are per-(package, uri, flags): a single release
    // wipes the tuple regardless of how many modules took it, so a shared
    // folder (post-Unify) would silently lose its permission here.
    private fun releaseUriIfNotShared(uri: Uri, takeFlags: Int) {
        if (uri == peekSharedUri()) return
        try {
            context.contentResolver.releasePersistableUriPermission(uri, takeFlags)
        } catch (_: SecurityException) {
            // Nothing to release (app data cleared, tree removed, ...).
        }
    }

    // Mirrors BackupRepository.resolveDisplayName: prefix the SAF folder
    // name with the provider brand ("Nextcloud · mon-dossier") so the user
    // can tell at a glance which drive the export lands on. When the user
    // picks a provider root, the folder name collapses to "/"; the brand
    // prefix becomes the sole label ("Nextcloud (racine)"). Keep this list
    // in sync with BackupRepository.providerDisplayName.
    private fun resolveDisplayName(uri: Uri): String? {
        val folderName = try {
            DocumentFile.fromTreeUri(context, uri)?.name
                ?.takeIf { it.isNotBlank() && it != "/" }
        } catch (_: Exception) {
            null
        }
        val providerName = providerDisplayName(uri.authority)
        return when {
            folderName != null && providerName != null -> "$providerName · $folderName"
            folderName != null -> folderName
            providerName != null -> "$providerName (racine)"
            else -> null
        }
    }

    private fun providerDisplayName(authority: String?): String? = when {
        authority == null -> null
        authority.contains("nextcloud", ignoreCase = true) -> "Nextcloud"
        authority.contains("google.android.apps.docs", ignoreCase = true) -> "Google Drive"
        authority.contains("dropbox", ignoreCase = true) -> "Dropbox"
        authority.contains("syncthing", ignoreCase = true) -> "Syncthing"
        authority.contains("mega", ignoreCase = true) -> "MEGA"
        authority == "com.android.externalstorage.documents" -> "Téléphone"
        authority == "com.android.providers.downloads.documents" -> "Téléchargements"
        else -> null
    }

    private fun loadState(): PdfFolderState {
        val uri = getFolderUri()
        return if (uri == null) {
            PdfFolderState(displayName = defaultDisplayName, isCustom = false)
        } else {
            val name = settings.getStringOrNull(KEY_FOLDER_DISPLAY_NAME)
                ?.takeIf { it.isNotEmpty() }
                ?: uri.lastPathSegment.orEmpty()
            PdfFolderState(displayName = name, isCustom = true)
        }
    }

    companion object {
        private const val TAG = "PdfFolderRepository"
        private const val KEY_FOLDER_URI = "pdf_folder_uri"
        private const val KEY_FOLDER_DISPLAY_NAME = "pdf_folder_display_name"
    }
}
