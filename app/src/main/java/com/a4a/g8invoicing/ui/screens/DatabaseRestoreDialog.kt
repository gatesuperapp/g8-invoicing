package com.a4a.g8invoicing.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.a4a.g8invoicing.data.RestoreManager
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.about_contact_email
import com.a4a.g8invoicing.shared.resources.restore_blank_error_message
import com.a4a.g8invoicing.shared.resources.restore_confirm_body_intro
import com.a4a.g8invoicing.shared.resources.restore_confirm_found_prefix
import com.a4a.g8invoicing.shared.resources.restore_confirm_found_suffix
import com.a4a.g8invoicing.shared.resources.restore_confirm_no
import com.a4a.g8invoicing.shared.resources.restore_confirm_type_hint
import com.a4a.g8invoicing.shared.resources.restore_confirm_type_keyword
import com.a4a.g8invoicing.shared.resources.restore_confirm_type_suffix
import com.a4a.g8invoicing.shared.resources.restore_confirm_validate
import com.a4a.g8invoicing.shared.resources.restore_confirm_warning_emphasis
import com.a4a.g8invoicing.shared.resources.restore_confirm_warning_mid
import com.a4a.g8invoicing.shared.resources.restore_confirm_warning_prefix
import com.a4a.g8invoicing.shared.resources.restore_confirm_warning_suffix
import com.a4a.g8invoicing.shared.resources.restore_confirm_yes
import com.a4a.g8invoicing.shared.resources.restore_email_body_intro
import com.a4a.g8invoicing.shared.resources.restore_email_subject
import com.a4a.g8invoicing.shared.resources.restore_error_downgrade
import com.a4a.g8invoicing.shared.resources.restore_error_title
import com.a4a.g8invoicing.shared.resources.restore_friendly_message
import com.a4a.g8invoicing.shared.resources.restore_oh_no_header
import com.a4a.g8invoicing.shared.resources.restore_ok
import com.a4a.g8invoicing.shared.resources.restore_pick_body
import com.a4a.g8invoicing.shared.resources.restore_pick_title
import com.a4a.g8invoicing.shared.resources.restore_pick_upload
import com.a4a.g8invoicing.shared.resources.restore_ready_body
import com.a4a.g8invoicing.shared.resources.restore_ready_confirm
import com.a4a.g8invoicing.shared.resources.restore_ready_title
import com.a4a.g8invoicing.shared.resources.restore_validating
import com.a4a.g8invoicing.ui.shared.AppConfirmDialog
import com.a4a.g8invoicing.ui.shared.AppInfoDialog
import com.a4a.g8invoicing.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private sealed class RestoreStep {
    data object Confirmation : RestoreStep()
    data object TypeConfirmation : RestoreStep()
    data object PickFile : RestoreStep()
    data object Validating : RestoreStep()
    data class Error(val message: String) : RestoreStep()
    data class Ready(val stagingFile: File) : RestoreStep()
}

/**
 * Full restore choreography: confirmation → SAF picker → validation →
 * intermediate "Terminer" screen → process kill so the boot-time swap runs
 * on next launch. Renders nothing when [active] is false.
 */
@Composable
fun DatabaseRestoreFlow(
    active: Boolean,
    onDismiss: () -> Unit,
    // Pre-selected zip URI, used by the Sauvegarde auto "Restaurer" button
    // to skip the manual SAF picker and point straight at the auto-backup
    // file inside the user's configured folder. The confirmation step
    // (destructive warning) still runs — restore always wipes the current
    // DB, regardless of the source.
    initialUri: Uri? = null,
    // Last-run timestamp of the pre-selected zip. When non-null, the
    // confirmation dialog prepends a "J'ai trouvé une sauvegarde du …"
    // sentence so the user sees which snapshot they're about to restore.
    initialBackupEpochMs: Long? = null,
) {
    if (!active) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf<RestoreStep>(RestoreStep.Confirmation) }

    // Read at composition time — the stringResource call can't run from
    // inside the (non-Composable) validation lambda below.
    val errorDowngradeMessage = stringResource(Res.string.restore_error_downgrade)

    val runValidation: (Uri) -> Unit = { uri ->
        step = RestoreStep.Validating
        scope.launch {
            val (result, staging) = withContext(Dispatchers.IO) {
                RestoreManager.validateBackup(context, uri)
            }
            step = when (result) {
                is RestoreManager.ValidationResult.Ok ->
                    RestoreStep.Ready(staging!!)
                is RestoreManager.ValidationResult.DowngradeBlocked ->
                    RestoreStep.Error(errorDowngradeMessage)
                is RestoreManager.ValidationResult.Error ->
                    RestoreStep.Error(result.reason)
            }
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            // User backed out of the SAF picker — return to the intermediate
            // step so they can retry without going through the confirmation
            // again.
            step = RestoreStep.PickFile
            return@rememberLauncherForActivityResult
        }
        runValidation(uri)
    }

    when (val s = step) {
        RestoreStep.Confirmation -> ConfirmationDialog(
            foundBackupLabel = initialBackupEpochMs?.let { formatBackupTimestamp(it) },
            onConfirm = { step = RestoreStep.TypeConfirmation },
            onCancel = onDismiss,
        )
        RestoreStep.TypeConfirmation -> TypeConfirmationDialog(
            onConfirm = {
                step = if (initialUri != null) {
                    // Auto-backup Restore button: validate the pre-pointed
                    // zip directly. The picker step is skipped — the user
                    // already chose the folder when they activated the
                    // module.
                    runValidation(initialUri)
                    RestoreStep.Validating
                } else {
                    RestoreStep.PickFile
                }
            },
            onCancel = onDismiss,
        )
        RestoreStep.PickFile -> PickFileDialog(
            onPick = {
                // Accept both the new zip format and legacy raw .db exports.
                pickerLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
            },
            onCancel = onDismiss,
        )
        RestoreStep.Validating -> ValidatingDialog()
        is RestoreStep.Error -> ErrorDialog(message = s.message, onDismiss = onDismiss)
        is RestoreStep.Ready -> ReadyDialog(
            onConfirm = {
                // Safety snapshot of the live DB before we queue the
                // incoming backup. `filesDir/backups/` survives the process
                // kill — if the user realises hours later that the restored
                // data was wrong, they can recover the previous state via
                // the internal snapshot folder (no external SAF needed).
                snapshotDatabaseInternally(context, "before_restore")
                RestoreManager.queueRestore(context, s.stagingFile)
                killApp(context)
            },
        )
    }
}

@Composable
private fun ConfirmationDialog(
    foundBackupLabel: String?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val intro = stringResource(Res.string.restore_confirm_body_intro)
    val foundPrefix = stringResource(Res.string.restore_confirm_found_prefix)
    val foundSuffix = stringResource(Res.string.restore_confirm_found_suffix)
    val warningPrefix = stringResource(Res.string.restore_confirm_warning_prefix)
    val warningMid = stringResource(Res.string.restore_confirm_warning_mid)
    val warningEmphasis = stringResource(Res.string.restore_confirm_warning_emphasis)
    val warningSuffix = stringResource(Res.string.restore_confirm_warning_suffix)

    AppConfirmDialog(
        confirmText = stringResource(Res.string.restore_confirm_yes),
        cancelText = stringResource(Res.string.restore_confirm_no),
        onConfirm = onConfirm,
        onDismiss = onCancel,
        bodyContent = {
            Text(
                buildAnnotatedString {
                    if (foundBackupLabel != null) {
                        append(foundPrefix)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(foundBackupLabel)
                        }
                        append(foundSuffix)
                    } else {
                        append(intro)
                    }
                    // Trailing paragraph break lives in code rather than inside
                    // the intro/suffix strings so the pure localized sentences
                    // stay reusable in other contexts.
                    append("\n\n")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(warningPrefix)
                    }
                    append(warningMid)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(warningEmphasis)
                    }
                    append(warningSuffix)
                }
            )
        },
    )
}

@Composable
private fun TypeConfirmationDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    // Type-to-confirm guard: the user must spell the keyword exactly (case
    // and accent-insensitive) before the primary CTA unlocks. Second step
    // of the restore flow — the destructive warning is repeated here so the
    // user reads it right next to the input they have to type.
    var typed by remember { mutableStateOf("") }
    val keyword = stringResource(Res.string.restore_confirm_type_keyword)
    val matches = normalize(typed) == normalize(keyword)
    val warningPrefix = stringResource(Res.string.restore_confirm_warning_prefix)
    val warningMid = stringResource(Res.string.restore_confirm_warning_mid)
    val warningEmphasis = stringResource(Res.string.restore_confirm_warning_emphasis)
    val warningSuffix = stringResource(Res.string.restore_confirm_warning_suffix)
    val typeHint = stringResource(Res.string.restore_confirm_type_hint)
    val typeSuffix = stringResource(Res.string.restore_confirm_type_suffix)

    AppConfirmDialog(
        confirmText = stringResource(Res.string.restore_confirm_validate),
        cancelText = stringResource(Res.string.restore_confirm_no),
        onConfirm = onConfirm,
        onDismiss = onCancel,
        confirmEnabled = matches,
        bodyContent = {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(warningPrefix)
                    }
                    append(warningMid)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(warningEmphasis)
                    }
                    append(warningSuffix)
                }
            )
            Spacer(Modifier.height(16.dp))
            Text(
                buildAnnotatedString {
                    append(typeHint)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append("« $keyword »")
                    }
                    append(typeSuffix)
                }
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.accent,
                    cursorColor = AppColors.accent,
                ),
            )
        },
    )
}

private fun normalize(input: String): String =
    input.trim().lowercase().let { s ->
        // Strip common French accents so "Sauvegarde" and "sauvegardé"
        // both pass; keeps the safeguard without being pedantic.
        s.replace('é', 'e').replace('è', 'e').replace('ê', 'e').replace('ë', 'e')
    }

private val backupTimestampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")

private fun formatBackupTimestamp(epochMs: Long): String =
    backupTimestampFormatter.format(
        Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    )

@Composable
private fun PickFileDialog(onPick: () -> Unit, onCancel: () -> Unit) {
    AppConfirmDialog(
        title = stringResource(Res.string.restore_pick_title),
        body = stringResource(Res.string.restore_pick_body),
        confirmText = stringResource(Res.string.restore_pick_upload),
        cancelText = stringResource(Res.string.restore_confirm_no),
        onConfirm = onPick,
        onDismiss = onCancel,
    )
}

@Composable
private fun ValidatingDialog() {
    // No-button loader — AppInfoDialog / AppConfirmDialog mandate a CTA so
    // this builds its shell inline, keyed off AppColors so it tracks the
    // dark-mode palette instead of falling back to Material3 defaults.
    Dialog(
        onDismissRequest = { /* not dismissable during validation */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .background(AppColors.surface, shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    modifier = Modifier.height(32.dp),
                    color = AppColors.accent,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.restore_validating),
                    color = AppColors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun ErrorDialog(message: String, onDismiss: () -> Unit) {
    // Same "oh no" pattern as PdfExportErrorDialog: friendly header + short
    // human message + the raw error rendered as a clickable purple link
    // that opens the mail client with a pre-filled contact@the-gate.fr
    // draft. Users routinely hit obscure zip / SQLite errors here (backup
    // truncated, wrong format, storage race) so a one-tap "email the
    // support the exact stack" makes triage vastly easier than expecting
    // them to screenshot + type an intro.
    val uriHandler = LocalUriHandler.current
    val blankFallback = stringResource(Res.string.restore_blank_error_message)
    val displayError = message.ifBlank { blankFallback }
    val mailtoUrl = buildMailtoUrl(
        address = stringResource(Res.string.about_contact_email),
        subject = stringResource(Res.string.restore_email_subject),
        body = stringResource(Res.string.restore_email_body_intro) + displayError,
    )
    val annotated = buildAnnotatedString {
        pushStringAnnotation(tag = "mailto", annotation = mailtoUrl)
        withStyle(
            SpanStyle(
                color = AppColors.accent,
                textDecoration = TextDecoration.Underline,
            ),
        ) {
            append(displayError)
        }
        pop()
    }

    AppInfoDialog(
        title = stringResource(Res.string.restore_error_title),
        confirmText = stringResource(Res.string.restore_ok),
        onDismiss = onDismiss,
        bodyContent = {
            Text(
                text = stringResource(Res.string.restore_oh_no_header),
                style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.textPrimary),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.restore_friendly_message),
                style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.textSecondary),
            )
            Spacer(Modifier.height(12.dp))
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.textSecondary),
                onClick = { offset ->
                    annotated
                        .getStringAnnotations(tag = "mailto", start = offset, end = offset)
                        .firstOrNull()
                        ?.let { uriHandler.openUri(it.item) }
                },
            )
        },
    )
}

/**
 * Mirror of PdfExportErrorDialog.buildMailtoUrl / percentEncode — kept
 * inline here to avoid the app-module → shared-module leak that a call
 * to the shared version would introduce.
 */
private fun buildMailtoUrl(address: String, subject: String, body: String): String =
    "mailto:$address?subject=${percentEncodeMailto(subject)}&body=${percentEncodeMailto(body)}"

private fun percentEncodeMailto(input: String): String {
    val sb = StringBuilder(input.length)
    for (byte in input.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val unreserved = (b in 0x30..0x39) ||
            (b in 0x41..0x5A) ||
            (b in 0x61..0x7A) ||
            b == 0x2D || b == 0x2E || b == 0x5F || b == 0x7E
        if (unreserved) {
            sb.append(b.toChar())
        } else {
            sb.append('%')
            val hex = b.toString(16).uppercase()
            if (hex.length == 1) sb.append('0')
            sb.append(hex)
        }
    }
    return sb.toString()
}

@Composable
private fun ReadyDialog(onConfirm: () -> Unit) {
    // Non-dismissable — the user shouldn't be able to swipe past the "kill
    // the app to finalise" step. AppInfoDialog's onDismiss doubles as the
    // confirm callback so a scrim tap still fires the kill path (same
    // behaviour as tapping "Terminer" explicitly).
    AppInfoDialog(
        title = stringResource(Res.string.restore_ready_title),
        body = stringResource(Res.string.restore_ready_body),
        confirmText = stringResource(Res.string.restore_ready_confirm),
        onDismiss = onConfirm,
    )
}

private fun killApp(@Suppress("UNUSED_PARAMETER") context: Context) {
    // Nuclear but exactly what we want: no lingering Koin instances, no cached
    // SqlDriver hanging onto the pre-restore DB file. Next cold start goes
    // through Application.onCreate → RestoreManager.applyPendingRestoreIfAny.
    Process.killProcess(Process.myPid())
}
