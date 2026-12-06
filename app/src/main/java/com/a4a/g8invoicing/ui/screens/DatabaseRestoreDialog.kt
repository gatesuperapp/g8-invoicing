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
import androidx.compose.runtime.LaunchedEffect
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
import com.a4a.g8invoicing.ui.shared.AppConfirmDialog
import com.a4a.g8invoicing.ui.shared.AppInfoDialog
import com.a4a.g8invoicing.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// TODO(i18n): all copy is hardcoded FR — extract to strings.xml via the
// `translations` branch once this ships. The strings live here (not in a
// resources file) because per CLAUDE.md rules the release/1.9 branch cannot
// touch values*/strings.xml directly.
private object RestoreCopy {
    const val CONFIRM_BODY_INTRO = "Si tu souhaites restaurer tes données à partir d'une sauvegarde de ta base de données g8, tu peux continuer.\n\n"
    const val CONFIRM_BODY_WARNING_PREFIX = "⚠️ Attention"
    const val CONFIRM_BODY_WARNING_MID = ", la restauration va "
    const val CONFIRM_BODY_WARNING_EMPHASIS = "écraser"
    const val CONFIRM_BODY_WARNING_SUFFIX = " toutes les données qui sont actuellement dans l'application.\n\nL'application se fermera, relance-la pour finaliser."
    const val CONFIRM_FOUND_PREFIX = "J'ai trouvé une sauvegarde du "
    const val CONFIRM_FOUND_SUFFIX = " dans ton dossier.\nSouhaites-tu la restaurer ?\n\n"
    const val CONFIRM_TYPE_HINT = "Pour confirmer, écris "
    const val CONFIRM_TYPE_KEYWORD = "restaurer"
    const val CONFIRM_TYPE_SUFFIX = " ci-dessous :"
    const val CONFIRM_YES = "Je suis sûr·e de moi"
    const val CONFIRM_VALIDATE = "Valider"
    const val CONFIRM_NO = "Annuler"

    const val PICK_TITLE = "Sélectionner un fichier"
    const val PICK_BODY = "Sélectionne ton fichier .zip (ou .db si ta sauvegarde date d'avant la version 1.9)."
    const val PICK_UPLOAD = "Choisir un fichier"

    const val VALIDATING = "Vérification de la sauvegarde…"

    const val ERROR_TITLE = "Restauration impossible"
    const val ERROR_DOWNGRADE = "Cette sauvegarde vient d'une version plus récente de g8. Mets à jour l'application avant de la restaurer."
    const val OK = "OK"

    const val READY_TITLE = "✅  Sauvegarde chargée"
    const val READY_BODY = "Appuie sur Terminer pour fermer l'application. Relance-la ensuite pour finaliser la restauration."
    const val READY_CONFIRM = "Terminer"
}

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
                    RestoreStep.Error(RestoreCopy.ERROR_DOWNGRADE)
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
    AppConfirmDialog(
        confirmText = RestoreCopy.CONFIRM_YES,
        cancelText = RestoreCopy.CONFIRM_NO,
        onConfirm = onConfirm,
        onDismiss = onCancel,
        bodyContent = {
            Text(
                buildAnnotatedString {
                    if (foundBackupLabel != null) {
                        append(RestoreCopy.CONFIRM_FOUND_PREFIX)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(foundBackupLabel)
                        }
                        append(RestoreCopy.CONFIRM_FOUND_SUFFIX)
                    } else {
                        append(RestoreCopy.CONFIRM_BODY_INTRO)
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(RestoreCopy.CONFIRM_BODY_WARNING_PREFIX)
                    }
                    append(RestoreCopy.CONFIRM_BODY_WARNING_MID)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(RestoreCopy.CONFIRM_BODY_WARNING_EMPHASIS)
                    }
                    append(RestoreCopy.CONFIRM_BODY_WARNING_SUFFIX)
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
    val matches = normalize(typed) == normalize(RestoreCopy.CONFIRM_TYPE_KEYWORD)

    AppConfirmDialog(
        confirmText = RestoreCopy.CONFIRM_VALIDATE,
        cancelText = RestoreCopy.CONFIRM_NO,
        onConfirm = onConfirm,
        onDismiss = onCancel,
        confirmEnabled = matches,
        bodyContent = {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(RestoreCopy.CONFIRM_BODY_WARNING_PREFIX)
                    }
                    append(RestoreCopy.CONFIRM_BODY_WARNING_MID)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(RestoreCopy.CONFIRM_BODY_WARNING_EMPHASIS)
                    }
                    append(RestoreCopy.CONFIRM_BODY_WARNING_SUFFIX)
                }
            )
            Spacer(Modifier.height(16.dp))
            Text(
                buildAnnotatedString {
                    append(RestoreCopy.CONFIRM_TYPE_HINT)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append("« ${RestoreCopy.CONFIRM_TYPE_KEYWORD} »")
                    }
                    append(RestoreCopy.CONFIRM_TYPE_SUFFIX)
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
        title = RestoreCopy.PICK_TITLE,
        body = RestoreCopy.PICK_BODY,
        confirmText = RestoreCopy.PICK_UPLOAD,
        cancelText = RestoreCopy.CONFIRM_NO,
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
                    text = RestoreCopy.VALIDATING,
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
    val displayError = message.ifBlank { "(pas de message d'erreur)" }
    val mailtoUrl = buildMailtoUrl(
        address = RESTORE_CONTACT_EMAIL,
        subject = RESTORE_EMAIL_SUBJECT,
        body = RESTORE_EMAIL_BODY_INTRO + displayError,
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
        title = RestoreCopy.ERROR_TITLE,
        confirmText = RestoreCopy.OK,
        onDismiss = onDismiss,
        bodyContent = {
            Text(
                text = RESTORE_OH_NO_HEADER,
                style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.textPrimary),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = RESTORE_FRIENDLY_MESSAGE,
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

// TODO(i18n): promote to strings.xml on the translations branch post-1.9.
// Same interim-const convention as PdfExportErrorDialog + AppConfirmDialog
// bodies elsewhere in this file.
private const val RESTORE_OH_NO_HEADER = "𝕠𝕙 𝕟𝕠\n((˃ᯅ˂)ノ)"
private const val RESTORE_CONTACT_EMAIL = "contact@the-gate.fr"
private const val RESTORE_EMAIL_SUBJECT = "[g8] Erreur de restauration de sauvegarde"
private const val RESTORE_EMAIL_BODY_INTRO =
    "Bonjour,\n\nJ'ai eu l'erreur suivante en essayant de restaurer une sauvegarde :\n\n"
private const val RESTORE_FRIENDLY_MESSAGE =
    "La sauvegarde n'a pas pu être chargée. Vérifie que c'est bien un fichier .zip ou .db exporté depuis g8, ou clique sur l'erreur pour contacter le support :"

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
        title = RestoreCopy.READY_TITLE,
        body = RestoreCopy.READY_BODY,
        confirmText = RestoreCopy.READY_CONFIRM,
        onDismiss = onConfirm,
    )
}

private fun killApp(@Suppress("UNUSED_PARAMETER") context: Context) {
    // Nuclear but exactly what we want: no lingering Koin instances, no cached
    // SqlDriver hanging onto the pre-restore DB file. Next cold start goes
    // through Application.onCreate → RestoreManager.applyPendingRestoreIfAny.
    Process.killProcess(Process.myPid())
}
