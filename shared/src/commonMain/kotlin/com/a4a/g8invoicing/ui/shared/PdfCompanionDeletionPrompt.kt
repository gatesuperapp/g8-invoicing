package com.a4a.g8invoicing.ui.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_body_many
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_body_one
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_delete_many
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_delete_one
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_keep_many
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_keep_one
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_title_many
import com.a4a.g8invoicing.shared.resources.doc_delete_pdf_title_one
import com.a4a.g8invoicing.ui.states.DocumentState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/**
 * Pending state the doc-list screens hand off to [PdfCompanionDeletionPrompt]
 * once the primary "really delete?" confirmation has gone through. Generic in
 * the concrete doc state so the resolved callback can forward [docs] straight
 * into each list's typed `onClickDelete(List<XState>)`.
 */
data class PendingPdfDeletion<T : DocumentState>(val docs: List<T>, val pdfCount: Int)

/**
 * Queries the custom SAF folder off the main thread (DocumentFile.listFiles
 * crosses the SAF boundary and can be slow on large folders). Returns null
 * when nothing matches — the caller should just proceed with the DB deletion
 * in that branch.
 */
suspend fun <T : DocumentState> resolvePdfDeletion(docs: List<T>): PendingPdfDeletion<T>? =
    withContext(Dispatchers.IO) {
        val count = PdfSideEffects.countMatchingPdfs(docs)
        if (count > 0) PendingPdfDeletion(docs, count) else null
    }

/**
 * Secondary modal rendered after the primary delete confirmation when the
 * custom SAF folder holds PDFs tied to the docs being removed. Runs the
 * SAF deletion off the main thread; [onResolved] fires back on main once
 * the files are gone (or immediately when the user keeps them).
 */
@Composable
fun <T : DocumentState> PdfCompanionDeletionPrompt(
    pending: PendingPdfDeletion<T>?,
    onResolved: (docs: List<T>, deletedPdfs: Boolean) -> Unit,
) {
    if (pending == null) return
    val scope = rememberCoroutineScope()
    val isOne = pending.pdfCount == 1
    AppConfirmDialog(
        title = stringResource(
            if (isOne) Res.string.doc_delete_pdf_title_one else Res.string.doc_delete_pdf_title_many
        ),
        body = if (isOne) stringResource(Res.string.doc_delete_pdf_body_one)
        else stringResource(Res.string.doc_delete_pdf_body_many, pending.pdfCount),
        confirmText = stringResource(
            if (isOne) Res.string.doc_delete_pdf_delete_one else Res.string.doc_delete_pdf_delete_many
        ),
        cancelText = stringResource(
            if (isOne) Res.string.doc_delete_pdf_keep_one else Res.string.doc_delete_pdf_keep_many
        ),
        onConfirm = {
            scope.launch {
                withContext(Dispatchers.IO) {
                    PdfSideEffects.deleteMatchingPdfs(pending.docs)
                }
                onResolved(pending.docs, true)
            }
        },
        onDismiss = { onResolved(pending.docs, false) },
    )
}
