package com.a4a.g8invoicing.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import app.cash.sqldelight.db.SqlDriver
import com.a4a.g8invoicing.backup.BackupController
import com.a4a.g8invoicing.backup.BackupEvent
import com.a4a.g8invoicing.backup.BackupState
import com.a4a.g8invoicing.data.auth.ActivatedModulesRepository
import com.a4a.g8invoicing.ui.screens.writeBackupZipTo
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android-side implementation of [BackupController].
 *
 * Holds the persistent SAF tree URI, the last-run timestamp, the last
 * error message, and drives first-run + periodic backups.
 *
 * One-way data flow:
 *   - UI (gStore switch, Mon Compte buttons) calls request*() methods on
 *     this repo via the BackupController interface. We relay a
 *     [BackupEvent] on [events]; MainActivity observes and launches the
 *     SAF picker / restore flow / etc.
 *   - MainActivity, once it has an Uri from the picker, calls
 *     [onFolderPicked]. That takes persistable permission, runs the first
 *     backup synchronously, and — on success — flips
 *     MODULE_BACKUP_RECURRING ON and schedules the periodic WorkManager
 *     job.
 *   - The periodic [BackupWorker] calls [runOnceBlocking] on each tick,
 *     updating lastRun / lastError accordingly.
 */
class BackupRepository(
    private val context: Context,
    private val settings: Settings,
    private val driver: SqlDriver,
    private val activatedModules: ActivatedModulesRepository,
    // Peek into the sibling PDF-folder module so we never release a SAF
    // URI it still relies on. After the "Unify folders" modal, both modules
    // point at the same tree — Android grants are per-(package, uri), so
    // releasing here would silently strip the PDF module's write access too.
    // Supplied via Koin (lazy lambda to avoid a circular bind).
    private val peekSharedUri: () -> Uri? = { null },
) : BackupController {

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<BackupState> = _state.asStateFlow()

    // extraBufferCapacity=1 + DROP_OLDEST keeps the controller lossless
    // even if MainActivity hasn't started collecting yet (e.g. the Mon
    // Compte button is tapped before the collector is wired). We don't
    // replay to late collectors, so events only reach whoever is actively
    // listening — matches the "one shot per user action" semantics.
    private val _events = MutableSharedFlow<BackupEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )
    override val events: SharedFlow<BackupEvent> = _events.asSharedFlow()

    // ---- BackupController ---------------------------------------------------

    override fun requestActivation() {
        _events.tryEmit(BackupEvent.ActivationRequested)
    }

    override fun requestChangeFolder() {
        _events.tryEmit(BackupEvent.ChangeFolderRequested)
    }

    override fun requestDisable() {
        onDisable()
    }

    override fun requestBackupNow() {
        _events.tryEmit(BackupEvent.BackupNowRequested)
    }

    override fun requestOneShotPick() {
        _events.tryEmit(BackupEvent.OneShotPickRequested)
    }

    override fun markManualExport() {
        settings.putLong(KEY_LAST_MANUAL_MS, System.currentTimeMillis())
        _state.value = loadState()
    }

    // ---- Android-only entry points (called from MainActivity / Worker) -----

    /**
     * Called by MainActivity once the SAF tree picker returns a non-null
     * Uri. Takes persistable read+write permission, persists the URI in
     * Settings, runs one backup synchronously, and — when [activate] is
     * true — flips MODULE_BACKUP_RECURRING ON + schedules the periodic
     * worker. When [activate] is false, the folder is remembered and the
     * one backup is written, but the recurring module stays off (one-shot
     * save flow powering the "Sauvegarder maintenant" row on the inactive
     * Mon Compte view).
     *
     * Returns a [FirstRunOutcome] so the caller can show a success/error
     * dialog with the folder name or the specific error.
     */
    fun onFolderPicked(
        uri: Uri,
        activate: Boolean = true,
        runBackup: Boolean = true,
    ): FirstRunOutcome {
        return try {
            val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            // Take the new grant FIRST — if it throws, the old folder's
            // grant and settings are still intact. The release below only
            // runs after we know the new URI is ours.
            val previousUri = getFolderUri()
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            if (previousUri != null && previousUri != uri) {
                releaseUriIfNotShared(previousUri, takeFlags)
            }

            val displayName = resolveDisplayName(uri)
            settings.putString(KEY_FOLDER_URI, uri.toString())
            settings.putString(KEY_FOLDER_DISPLAY_NAME, displayName ?: "")
            settings.remove(KEY_LAST_ERROR)

            if (!runBackup) {
                // Folder-only pick: persist the URI + display name and
                // refresh observable state. Validation is deferred to the
                // next scheduled worker or manual save so just changing
                // the folder doesn't create a stray backup file the user
                // didn't ask for.
                _state.value = loadState()
                return FirstRunOutcome.Success(displayName ?: uri.lastPathSegment ?: "")
            }

            val outcome = runOnceBlocking()
            when (outcome) {
                is BackupOutcome.Success -> {
                    if (activate) {
                        // Only flip the module on after a successful first backup.
                        // If we flipped on first and the first backup failed, the
                        // user would be stuck seeing "active" with a persistent
                        // error — worse UX than a clean "retry picking a folder".
                        activatedModules.forceActivate(
                            ActivatedModulesRepository.MODULE_BACKUP_RECURRING,
                        )
                        BackupScheduler.schedule(context, isNextcloudAuthority(uri))
                    }
                    // loadState() reads activatedModules.state.value; refresh
                    // after (possibly) flipping the flag so the Mon Compte
                    // section repaints with the latest folder + timestamps.
                    _state.value = loadState()
                    FirstRunOutcome.Success(displayName ?: uri.lastPathSegment ?: "")
                }
                is BackupOutcome.Error -> {
                    // Backing out the URI persistence on failure keeps the user
                    // in the "unconfigured" state. Change-folder retries land on
                    // a clean slate instead of a half-configured one.
                    clearFolder()
                    FirstRunOutcome.Error(outcome.message)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "onFolderPicked failed", e)
            clearFolder()
            FirstRunOutcome.Error(e.message ?: "Erreur inconnue")
        }
    }

    /**
     * Run one backup synchronously. Called by the WorkManager job on its
     * schedule and by [onFolderPicked] for the first run.
     */
    fun runOnceBlocking(): BackupOutcome {
        val uri = getFolderUri() ?: return BackupOutcome.Error("Aucun dossier configuré")
        return try {
            val tree = DocumentFile.fromTreeUri(context, uri)
                ?: return markErrorAndReturn("Dossier inaccessible (DocumentFile.fromTreeUri a renvoyé null)")

            // DocumentFile.canWrite() is a pre-flight sanity check only.
            // Several providers (some Nextcloud builds, Syncthing, a few
            // SAF proxies) return false even when the actual ContentResolver
            // write succeeds. If it says NO we still attempt the write —
            // the real IO path below is the source of truth — but we keep
            // the hint around to prepend if everything downstream also fails.
            val canWriteHint = !tree.canWrite()

            // Reuse the existing backup file if present, create otherwise.
            // Overwrite is intentional per the product decision: a single
            // rolling file in the user's folder, not a history.
            val existing = tree.findFile(BACKUP_FILE_NAME)
            val target = existing ?: tree.createFile("application/zip", BACKUP_FILE_NAME)
                ?: return markErrorAndReturn(
                    diagnosticError(
                        "Impossible de créer le fichier de sauvegarde",
                        uri,
                        canWriteHint,
                    )
                )

            context.contentResolver.openOutputStream(target.uri, "wt")
                ?.use { out -> writeBackupZipTo(context, driver, out) }
                ?: return markErrorAndReturn(
                    diagnosticError(
                        "Impossible d'ouvrir le fichier en écriture",
                        uri,
                        canWriteHint,
                    )
                )

            markSuccess()
            BackupOutcome.Success
        } catch (e: SecurityException) {
            Log.w(TAG, "runOnce: SecurityException", e)
            markErrorAndReturn(
                diagnosticError(
                    "Permission refusée (${e.message ?: "SecurityException"})",
                    uri,
                    canWriteHint = false,
                ),
                permanent = true,
            )
        } catch (e: Exception) {
            Log.w(TAG, "runOnce failed", e)
            markErrorAndReturn(
                diagnosticError(
                    "${e::class.java.simpleName}: ${e.message ?: "sans message"}",
                    uri,
                    canWriteHint = false,
                )
            )
        }
    }

    // Augments a short error message with the state of the persisted URI
    // grant and the authority of the folder URI, so the dialog shown to
    // the user carries a real diagnostic instead of a generic "permission
    // perdue ?". Example output:
    //   "Impossible d'ouvrir le fichier en écriture (dossier : org.nextcloud.documents, permission persistée : oui, canWrite() : non)"
    private fun diagnosticError(
        baseMessage: String,
        folderUri: Uri,
        canWriteHint: Boolean,
    ): String {
        val authority = folderUri.authority ?: "inconnu"
        val persisted = context.contentResolver.persistedUriPermissions
            .any { it.uri == folderUri && it.isWritePermission }
        val persistedStr = if (persisted) "oui" else "non"
        val canWriteStr = if (canWriteHint) "non" else "oui"
        return "$baseMessage (dossier : $authority, permission persistée : $persistedStr, canWrite() : $canWriteStr)"
    }

    /**
     * Returns the Uri of the backup zip inside the configured folder, or
     * null if either the folder is not configured or no backup file exists
     * there yet.
     */
    fun getBackupZipUri(): Uri? {
        val tree = getFolderUri()?.let { DocumentFile.fromTreeUri(context, it) } ?: return null
        return tree.findFile(BACKUP_FILE_NAME)?.uri
    }

    fun getFolderUri(): Uri? =
        settings.getStringOrNull(KEY_FOLDER_URI)?.let { Uri.parse(it) }

    fun isActive(): Boolean = getFolderUri() != null &&
        ActivatedModulesRepository.MODULE_BACKUP_RECURRING in activatedModules.state.value

    // ---- Internal helpers --------------------------------------------------

    // User-initiated disable from the gStore switch or Mon Compte. Keeps
    // the folder URI + lastRun timestamp so the Mon Compte "Sauvegarder
    // maintenant" button can still write to the remembered folder after
    // disabling the automatic schedule.
    private fun onDisable() {
        if (ActivatedModulesRepository.MODULE_BACKUP_RECURRING in activatedModules.state.value) {
            activatedModules.toggle(
                ActivatedModulesRepository.MODULE_BACKUP_RECURRING,
                isPremium = true,
            )
        }
        BackupScheduler.cancel(context)
        _state.value = loadState()
    }

    // Hard reset — releases SAF permission and wipes every backup setting.
    // Used when the first run fails (we don't want to leave the user in a
    // half-configured state) and when the user explicitly picks a new
    // folder via onFolderPicked (releaseCurrentUriPermission is called
    // there before the new permission is persisted).
    private fun clearFolder() {
        releaseCurrentUriPermission()
        settings.remove(KEY_FOLDER_URI)
        settings.remove(KEY_FOLDER_DISPLAY_NAME)
        settings.remove(KEY_LAST_RUN_MS)
        settings.remove(KEY_LAST_ERROR)
        if (ActivatedModulesRepository.MODULE_BACKUP_RECURRING in activatedModules.state.value) {
            activatedModules.toggle(
                ActivatedModulesRepository.MODULE_BACKUP_RECURRING,
                isPremium = true,
            )
        }
        BackupScheduler.cancel(context)
        _state.value = loadState()
    }

    private fun releaseCurrentUriPermission() {
        val current = getFolderUri() ?: return
        releaseUriIfNotShared(
            current,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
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
            // Nothing to release (e.g. app data was cleared).
        }
    }

    private fun markSuccess() {
        val now = System.currentTimeMillis()
        settings.putLong(KEY_LAST_RUN_MS, now)
        settings.remove(KEY_LAST_ERROR)
        _state.value = loadState()
    }

    private fun markErrorAndReturn(
        message: String,
        permanent: Boolean = false,
    ): BackupOutcome.Error {
        settings.putString(KEY_LAST_ERROR, message)
        _state.value = loadState()
        return BackupOutcome.Error(message, permanent)
    }

    // Produces a human-readable label like "Nextcloud · Documents" or
    // "Téléphone (racine)". The raw DocumentFile.name is just the leaf
    // folder, which collapses to "/" or "" when the user picks a root —
    // the authority-derived prefix is what tells them *which* drive the
    // backup actually lives on.
    private fun resolveDisplayName(uri: Uri): String? {
        val folderName = try {
            DocumentFile.fromTreeUri(context, uri)?.name
                ?.takeIf { it.isNotBlank() && it != "/" }
        } catch (_: Exception) {
            null
        }
        val providerName = providerDisplayName(uri.authority)
        val result = when {
            folderName != null && providerName != null -> "$providerName · $folderName"
            folderName != null -> folderName
            providerName != null -> "$providerName (racine)"
            else -> null
        }
        Log.i(
            TAG,
            "resolveDisplayName: authority=${uri.authority}, folderName=$folderName, providerName=$providerName, result=$result",
        )
        return result
    }

    // Matching is substring + case-insensitive so Nextcloud forks and
    // beta/dev flavors (authorities like `com.nextcloud.client.beta.documents`
    // or `com.nextcloud.android.documents.external`) all map to the same
    // brand name. Fine-grained to-the-byte matches would miss forks for no
    // real safety benefit — no other provider uses these keywords.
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

    private fun isNextcloudAuthority(uri: Uri): Boolean {
        val authority = uri.authority ?: return false
        return authority.contains("nextcloud", ignoreCase = true)
    }

    private fun loadState(): BackupState {
        val uri = getFolderUri()
        val isActive = uri != null &&
            ActivatedModulesRepository.MODULE_BACKUP_RECURRING in activatedModules.state.value
        val displayName = settings.getStringOrNull(KEY_FOLDER_DISPLAY_NAME)?.takeIf { it.isNotEmpty() }
        val lastRun = settings.getLongOrNull(KEY_LAST_RUN_MS)
        val lastError = settings.getStringOrNull(KEY_LAST_ERROR)?.takeIf { it.isNotEmpty() }
        val lastManual = settings.getLongOrNull(KEY_LAST_MANUAL_MS)
        return BackupState(
            isActive = isActive,
            folderDisplayName = displayName,
            lastRunEpochMs = lastRun,
            lastError = lastError,
            lastManualExportEpochMs = lastManual,
        )
    }

    companion object {
        private const val TAG = "BackupRepository"
        const val BACKUP_FILE_NAME = "g8-invoicing-backup.zip"

        private const val KEY_FOLDER_URI = "backup_folder_uri"
        private const val KEY_FOLDER_DISPLAY_NAME = "backup_folder_display_name"
        private const val KEY_LAST_RUN_MS = "backup_last_run_ms"
        private const val KEY_LAST_ERROR = "backup_last_error"
        private const val KEY_LAST_MANUAL_MS = "backup_last_manual_ms"
    }
}

sealed class BackupOutcome {
    object Success : BackupOutcome()
    // [permanent] = true means retrying would just burn battery: the grant
    // has been revoked by the OS, the folder is gone, etc. BackupWorker uses
    // this flag to short-circuit WorkManager's exponential backoff — a
    // locale-independent signal, unlike parsing [message].
    data class Error(val message: String, val permanent: Boolean = false) : BackupOutcome()
}

sealed class FirstRunOutcome {
    data class Success(val folderDisplayName: String) : FirstRunOutcome()
    data class Error(val message: String) : FirstRunOutcome()
}
