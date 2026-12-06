package com.a4a.g8invoicing.pdf

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Controller for the user-configurable PDF output folder. Mirrors the
 * BackupController pattern: shared interface here, Android impl in `:app`
 * (which also owns the SAF persistable-URI plumbing and the fallback to
 * the system Downloads/g8 folder).
 *
 * The folder covers PDFs only (invoices, delivery notes, credit notes,
 * sales orders, quotes). CSV / CII exports still go to Downloads — a
 * separate concern that we can unify later if needed.
 */
interface PdfFolderController {
    val state: StateFlow<PdfFolderState>
    val events: SharedFlow<PdfFolderEvent>

    fun requestChangeFolder()
}

/**
 * [displayName] is the label shown in Mon compte > Sauvegarde. When the
 * user hasn't picked a custom folder, it reads as the default Downloads
 * label (localised). [isCustom] lets callers tell the system default
 * apart from a user-picked SAF tree.
 */
data class PdfFolderState(
    val displayName: String,
    val isCustom: Boolean,
)

sealed class PdfFolderEvent {
    object ChangeRequested : PdfFolderEvent()
}
