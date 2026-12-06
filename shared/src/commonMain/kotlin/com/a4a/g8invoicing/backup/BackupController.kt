package com.a4a.g8invoicing.backup

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Controller for the "Sauvegarde auto" gStore module. Shared across the
 * gStore (toggle flow) and Mon Compte > Sauvegarde (status + management
 * surface). All platform-specific plumbing — SAF tree picker, WorkManager
 * scheduling, zip writes via ContentResolver — lives in the Android
 * implementation in `:app`. This interface only exposes the surface the
 * shared UI needs.
 *
 * Event model: UI calls [requestActivation] / [requestChangeFolder] /
 * [requestDisable] / [requestRestoreFromFolder]. The controller emits a
 * [BackupEvent] on [events]; `MainActivity` observes it and drives the
 * platform launcher (SAF tree picker for activation/change-folder, restore
 * flow for restore). The platform side then calls back into the Android
 * impl (not this interface) to persist the URI, run the first backup, and
 * update [state].
 */
interface BackupController {
    val state: StateFlow<BackupState>
    val events: SharedFlow<BackupEvent>

    fun requestActivation()
    fun requestChangeFolder()
    fun requestDisable()
    fun requestRestoreFromFolder()
    fun requestBackupNow()
    // One-shot save path: opens the SAF picker, writes one backup zip into
    // the picked folder, remembers the folder, but does NOT activate the
    // recurring module or schedule WorkManager. Powers the "Sauvegarder
    // maintenant" row on the inactive Mon Compte view.
    fun requestOneShotPick()
    // Records a successful manual DB export. Lets the row-based UI show
    // a unified "Dernière sauvegarde : X" line that falls back to the
    // manual export timestamp when the auto module isn't active (non-
    // premium users who export through the Sauvegarder button).
    fun markManualExport()
}

/**
 * Reactive state of the backup module, consumed by both the gStore card
 * (isActive drives the Switch) and the Mon Compte section (folder name,
 * last-run date, error message).
 */
data class BackupState(
    val isActive: Boolean = false,
    val folderDisplayName: String? = null,
    val lastRunEpochMs: Long? = null,
    val lastError: String? = null,
    // Last successful manual DB export (Sauvegarder button). Tracked
    // separately from lastRunEpochMs so the auto status subtitle doesn't
    // drift when the user's only recent action was a manual save, and so
    // the "Dernière sauvegarde : jamais" alert can weigh both kinds of
    // save to decide its colour.
    val lastManualExportEpochMs: Long? = null,
)

/**
 * One-shot UI events emitted by the controller. `MainActivity` collects
 * them and launches the matching Android flow (SAF picker, restore
 * dialog, cold-start error dialog).
 */
sealed class BackupEvent {
    object ActivationRequested : BackupEvent()
    object ChangeFolderRequested : BackupEvent()
    object RestoreRequested : BackupEvent()
    object BackupNowRequested : BackupEvent()
    object OneShotPickRequested : BackupEvent()
}
