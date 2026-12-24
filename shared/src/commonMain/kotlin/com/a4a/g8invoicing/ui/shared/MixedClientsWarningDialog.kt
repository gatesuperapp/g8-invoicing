package com.a4a.g8invoicing.ui.shared

import androidx.compose.runtime.Composable
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.alert_dialog_cancel
import com.a4a.g8invoicing.shared.resources.convert_mixed_clients_body
import com.a4a.g8invoicing.shared.resources.convert_mixed_clients_confirm
import com.a4a.g8invoicing.shared.resources.convert_mixed_clients_title
import com.a4a.g8invoicing.ui.states.DocumentState
import org.jetbrains.compose.resources.stringResource

// True when the selection carries docs linked to 2+ distinct master clients.
// Falls back to the DocumentClientOrIssuer row's own id when the master
// pointer is null (legacy docs created before originalClientOrIssuerId was
// backfilled) so one-off clients on those docs still count as "the same"
// when they genuinely are.
fun List<DocumentState>.hasMultipleClients(): Boolean {
    val keys = mapNotNull { doc ->
        doc.documentClient?.let { it.originalClientOrIssuerId ?: it.id }
    }
    return keys.toSet().size > 1
}

/**
 * Warn-and-proceed modal shown before a convert / group action when the
 * selected docs belong to more than one client. The caller passes a
 * [pending] action that the confirm button invokes; dismissing cancels
 * the conversion silently. Null [pending] hides the dialog.
 */
@Composable
fun MixedClientsWarningDialog(
    pending: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (pending == null) return
    AppConfirmDialog(
        title = stringResource(Res.string.convert_mixed_clients_title),
        body = stringResource(Res.string.convert_mixed_clients_body),
        confirmText = stringResource(Res.string.convert_mixed_clients_confirm),
        cancelText = stringResource(Res.string.alert_dialog_cancel),
        onConfirm = {
            pending()
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}
