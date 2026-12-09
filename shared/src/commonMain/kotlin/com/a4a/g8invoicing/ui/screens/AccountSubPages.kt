package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.a4a.g8invoicing.backup.BackupController
import com.a4a.g8invoicing.data.auth.SubscriptionState
import com.a4a.g8invoicing.data.auth.isPremium
import com.a4a.g8invoicing.pdf.PdfFolderController
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.account_backup_data_activated
import com.a4a.g8invoicing.shared.resources.account_backup_data_active_body
import com.a4a.g8invoicing.shared.resources.account_backup_data_disable_confirm_body
import com.a4a.g8invoicing.shared.resources.account_backup_data_disable_confirm_title
import com.a4a.g8invoicing.shared.resources.account_backup_data_disable_confirm_yes
import com.a4a.g8invoicing.shared.resources.account_backup_data_folder_row
import com.a4a.g8invoicing.shared.resources.account_backup_data_inactive_body
import com.a4a.g8invoicing.shared.resources.account_backup_data_last_label
import com.a4a.g8invoicing.shared.resources.account_backup_now_confirm_body
import com.a4a.g8invoicing.shared.resources.account_backup_now_confirm_title
import com.a4a.g8invoicing.shared.resources.account_backup_now_confirm_yes
import com.a4a.g8invoicing.shared.resources.account_manage_subscription_url
import com.a4a.g8invoicing.shared.resources.account_backup_data_last_never
import com.a4a.g8invoicing.shared.resources.account_backup_data_auto_row
import com.a4a.g8invoicing.shared.resources.account_backup_data_discover
import com.a4a.g8invoicing.shared.resources.account_backup_data_pick_folder_placeholder
import com.a4a.g8invoicing.shared.resources.account_backup_data_save_now
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_folder_default
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_folder_row
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_header_body
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_setup_message
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_setup_pick_folder
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_setup_title
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_conversions
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_facturx
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_fonts
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_lockable
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_more
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_orders
import com.a4a.g8invoicing.shared.resources.account_premium_benefit_quotes
import com.a4a.g8invoicing.shared.resources.account_premium_benefits_intro
import com.a4a.g8invoicing.shared.resources.account_premium_benefits_outro
import com.a4a.g8invoicing.shared.resources.account_premium_connect_page_title
import com.a4a.g8invoicing.shared.resources.account_premium_header_description
import com.a4a.g8invoicing.shared.resources.account_premium_info_email_label
import com.a4a.g8invoicing.shared.resources.account_premium_info_plan_label
import com.a4a.g8invoicing.shared.resources.account_premium_info_renewal_label
import com.a4a.g8invoicing.shared.resources.account_premium_manage_row_info
import com.a4a.g8invoicing.shared.resources.account_premium_manage_row_logout
import com.a4a.g8invoicing.shared.resources.account_premium_manage_row_modify
import com.a4a.g8invoicing.shared.resources.account_premium_row_benefits
import com.a4a.g8invoicing.shared.resources.account_premium_row_connect
import com.a4a.g8invoicing.shared.resources.account_premium_row_manage
import com.a4a.g8invoicing.shared.resources.account_row_backup_data
import com.a4a.g8invoicing.shared.resources.account_row_backup_pdf
import com.a4a.g8invoicing.shared.resources.account_row_backup_restore
import com.a4a.g8invoicing.shared.resources.account_row_premium
import com.a4a.g8invoicing.shared.resources.drawer_my_account
import com.a4a.g8invoicing.ui.navigation.Screen
import com.a4a.g8invoicing.ui.shared.AppConfirmDialog
import com.a4a.g8invoicing.ui.shared.SettingsCardBlock
import com.a4a.g8invoicing.ui.shared.SettingsGroup
import com.a4a.g8invoicing.ui.shared.SettingsHeaderBlock
import com.a4a.g8invoicing.ui.shared.SettingsRow
import com.a4a.g8invoicing.ui.shared.SettingsScaffold
import com.a4a.g8invoicing.ui.theme.AppColors
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

// ========== Premium sub-pages ==========

@Composable
fun AccountPremiumScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val uiState = viewModel.uiState
    val subscriptionState by viewModel.subscriptionState.collectAsState()
    val isPremium = subscriptionState.isPremium()
    val introPrefs: com.a4a.g8invoicing.data.IntroDismissPrefs = koinInject()
    var introDismissed by remember {
        mutableStateOf(introPrefs.isDismissed(com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_PREMIUM))
    }

    SettingsScaffold(
        title = stringResource(Res.string.account_row_premium),
        navController = navController,
        onClickBack = onClickBack,
        onReshowIntro = if (introDismissed) {
            {
                introPrefs.setDismissed(
                    com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_PREMIUM, false
                )
                introDismissed = false
            }
        } else null,
    ) {
        if (!introDismissed) {
            SettingsHeaderBlock(
                description = stringResource(Res.string.account_premium_header_description),
                icon = Icons.Outlined.Star,
                onDismiss = {
                    introPrefs.setDismissed(
                        com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_PREMIUM, true
                    )
                    introDismissed = true
                },
            )
        }

        SettingsGroup {
            SettingsRow(
                label = stringResource(Res.string.account_premium_row_benefits),
                onClick = { navController.navigate(Screen.AccountPremiumBenefits.name) },
            )
            if (isPremium && uiState.isLoggedIn) {
                SettingsRow(
                    label = stringResource(Res.string.account_premium_row_manage),
                    showDivider = false,
                    onClick = { navController.navigate(Screen.AccountPremiumManage.name) },
                )
            } else {
                SettingsRow(
                    label = stringResource(Res.string.account_premium_row_connect),
                    showDivider = false,
                    onClick = { navController.navigate(Screen.AccountPremiumManage.name) },
                )
            }
        }
    }
}

@Composable
fun AccountPremiumBenefitsScreen(
    navController: NavController,
    onClickBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(Res.string.account_premium_row_benefits),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsCardBlock {
            Text(
                text = stringResource(Res.string.account_premium_benefits_intro),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = AppColors.textPrimary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                ),
            )
            Spacer(Modifier.height(12.dp))
            BenefitLine(stringResource(Res.string.account_premium_benefit_quotes))
            BenefitLine(stringResource(Res.string.account_premium_benefit_orders))
            BenefitLine(stringResource(Res.string.account_premium_benefit_conversions))
            BenefitLine(stringResource(Res.string.account_premium_benefit_facturx))
            BenefitLine(stringResource(Res.string.account_premium_benefit_lockable))
            BenefitLine(stringResource(Res.string.account_premium_benefit_fonts))
            BenefitLine(stringResource(Res.string.account_premium_benefit_more))
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.account_premium_benefits_outro),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = AppColors.textPrimary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                ),
            )
        }
    }
}

@Composable
private fun BenefitLine(text: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 3.dp)) {
        Text("✓ ", color = AppColors.accent, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.textPrimary),
        )
    }
}

@Composable
fun AccountPremiumManageScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val uiState = viewModel.uiState
    val subscriptionState by viewModel.subscriptionState.collectAsState()
    val isPremium = subscriptionState.isPremium()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val stripeFallbackUrl = stringResource(Res.string.account_manage_subscription_url)
    val isConnectedPremium = uiState.isLoggedIn && isPremium
    val title = if (isConnectedPremium) {
        stringResource(Res.string.account_premium_row_manage)
    } else {
        stringResource(Res.string.account_premium_connect_page_title)
    }

    SettingsScaffold(
        title = title,
        navController = navController,
        onClickBack = onClickBack,
    ) {
        if (!isConnectedPremium) {
            SettingsCardBlock {
                LoggedOutContent(
                    uiState = uiState,
                    onSubmit = { viewModel.requestMagicLink(it) },
                    onClearError = { viewModel.clearError() },
                    onClearSuccess = { viewModel.clearSuccess() },
                    uriHandler = uriHandler,
                )
            }
        } else {
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_premium_manage_row_modify),
                    onClick = {
                        viewModel.openCustomerPortal(stripeFallbackUrl) { url ->
                            uriHandler.openUri(url)
                        }
                    },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_premium_manage_row_info),
                    onClick = { navController.navigate(Screen.AccountPremiumInfo.name) },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_premium_manage_row_logout),
                    showDivider = false,
                    onClick = { viewModel.logout() },
                )
            }
        }
    }
}

@Composable
fun AccountPremiumInfoScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val uiState = viewModel.uiState
    val subscriptionState by viewModel.subscriptionState.collectAsState()
    val known = subscriptionState as? SubscriptionState.Known

    SettingsScaffold(
        title = stringResource(Res.string.account_premium_manage_row_info),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsGroup {
            SettingsRow(
                label = stringResource(Res.string.account_premium_info_email_label),
                value = uiState.userEmail,
                showChevron = false,
            )
            val renewal = known?.currentPeriodEndMs?.let { formatInfoDate(it) } ?: "—"
            SettingsRow(
                label = stringResource(Res.string.account_premium_info_renewal_label),
                value = renewal,
                showChevron = false,
            )
            SettingsRow(
                label = stringResource(Res.string.account_premium_info_plan_label),
                value = known?.plan ?: "—",
                showChevron = false,
                showDivider = false,
            )
        }
    }
}

// ========== Backup sub-pages ==========

@Composable
fun AccountBackupPdfScreen(
    navController: NavController,
    onClickBack: () -> Unit,
) {
    val pdfController: PdfFolderController = koinInject()
    val pdfState by pdfController.state.collectAsState()
    var showFolderSetup by remember { mutableStateOf(false) }

    // When the user hasn't picked a custom SAF folder, the state's display
    // name is the Koin-bound FR default ("Téléchargements"). Resolve to the
    // localized string at render time so EN/DE/ES see "Downloads" /
    // "Descargas" / "Downloads".
    val pdfDisplayName = if (pdfState.isCustom) {
        pdfState.displayName
    } else {
        stringResource(Res.string.account_backup_pdf_folder_default)
    }

    SettingsScaffold(
        title = stringResource(Res.string.account_row_backup_pdf),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsHeaderBlock(
            description = stringResource(Res.string.account_backup_pdf_header_body),
            icon = Icons.Outlined.FolderOpen,
        )
        SettingsGroup {
            SettingsRow(
                label = stringResource(Res.string.account_backup_pdf_folder_row),
                value = pdfDisplayName,
                showDivider = false,
                onClick = { showFolderSetup = true },
            )
        }
    }

    if (showFolderSetup) {
        AppConfirmDialog(
            title = stringResource(Res.string.account_backup_pdf_setup_title),
            body = stringResource(Res.string.account_backup_pdf_setup_message),
            confirmText = stringResource(Res.string.account_backup_pdf_setup_pick_folder),
            onConfirm = {
                showFolderSetup = false
                pdfController.requestChangeFolder()
            },
            onDismiss = { showFolderSetup = false },
        )
    }
}

@Composable
fun AccountBackupDataScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    onRestoreDatabase: () -> Unit = {},
) {
    val backupController: BackupController = koinInject()
    val backupState by backupController.state.collectAsState()
    val isAutoActive = backupState.isActive
    var showBackupNowConfirm by remember { mutableStateOf(false) }
    var showDisableAutoConfirm by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(Res.string.account_row_backup_data),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        // Rendered on both the active and inactive branches so disabling
        // auto-backup keeps the historical "last save" visible.
        val lastSaveMs = listOfNotNull(
            backupState.lastRunEpochMs,
            backupState.lastManualExportEpochMs,
        ).maxOrNull()
        val lastSaveValue = lastSaveMs?.let { formatInfoDateTime(it) }
            ?: (stringResource(Res.string.account_backup_data_last_never) + " ⚠")
        val folderDisplay = backupState.folderDisplayName
            ?: stringResource(Res.string.account_backup_data_pick_folder_placeholder)
        val hasFolder = backupState.folderDisplayName != null

        if (isAutoActive) {
            SettingsHeaderBlock(
                description = stringResource(Res.string.account_backup_data_active_body),
                icon = Icons.Outlined.CloudSync,
            )
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_last_label),
                    value = lastSaveValue,
                    showChevron = false,
                )
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_folder_row),
                    value = folderDisplay,
                    showDivider = false,
                    onClick = { backupController.requestChangeFolder() },
                )
            }
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_save_now),
                    onClick = { showBackupNowConfirm = true },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_auto_row),
                    value = stringResource(Res.string.account_backup_data_activated),
                    showDivider = false,
                    onClick = { showDisableAutoConfirm = true },
                )
            }
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_row_backup_restore),
                    showDivider = false,
                    onClick = { backupController.requestRestoreFromFolder() },
                )
            }
        } else {
            SettingsHeaderBlock(
                description = stringResource(Res.string.account_backup_data_inactive_body),
                icon = Icons.Outlined.CloudSync,
            )
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_last_label),
                    value = lastSaveValue,
                    showChevron = false,
                )
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_folder_row),
                    value = folderDisplay,
                    showDivider = false,
                    onClick = { backupController.requestOneShotPick() },
                )
            }
            SettingsGroup {
                // "Sauvegarder maintenant" writes to the remembered folder
                // (with overwrite confirm). If no folder yet, falls through
                // to the one-shot picker so the user doesn't hit a dead tap.
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_save_now),
                    onClick = {
                        if (hasFolder) {
                            showBackupNowConfirm = true
                        } else {
                            backupController.requestOneShotPick()
                        }
                    },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_auto_row),
                    value = stringResource(Res.string.account_backup_data_discover),
                    showDivider = false,
                    onClick = { backupController.requestActivation() },
                )
            }
            SettingsGroup {
                // Restore is available even when no folder has been picked:
                // routes through the generic SAF file picker so the user can
                // select any backup zip (e.g. after reinstall).
                SettingsRow(
                    label = stringResource(Res.string.account_row_backup_restore),
                    showDivider = false,
                    onClick = onRestoreDatabase,
                )
            }
        }
    }

    if (showBackupNowConfirm) {
        AppConfirmDialog(
            title = stringResource(Res.string.account_backup_now_confirm_title),
            body = stringResource(Res.string.account_backup_now_confirm_body),
            confirmText = stringResource(Res.string.account_backup_now_confirm_yes),
            onConfirm = {
                showBackupNowConfirm = false
                backupController.requestBackupNow()
            },
            onDismiss = { showBackupNowConfirm = false },
        )
    }

    if (showDisableAutoConfirm) {
        // requestDisable() toggles MODULE_BACKUP_RECURRING off in
        // ActivatedModulesRepository, so the gStore switch flips to off
        // alongside this screen. Folder URI stays persisted — the user
        // can keep running manual saves to the same location.
        AppConfirmDialog(
            title = stringResource(Res.string.account_backup_data_disable_confirm_title),
            body = stringResource(Res.string.account_backup_data_disable_confirm_body),
            confirmText = stringResource(Res.string.account_backup_data_disable_confirm_yes),
            destructive = true,
            onConfirm = {
                showDisableAutoConfirm = false
                backupController.requestDisable()
            },
            onDismiss = { showDisableAutoConfirm = false },
        )
    }
}

// ========== helpers ==========

private fun formatInfoDate(epochMs: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val day = local.dayOfMonth.toString().padStart(2, '0')
    val month = local.monthNumber.toString().padStart(2, '0')
    return "$day/$month/${local.year}"
}

private fun formatInfoDateTime(epochMs: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val day = local.dayOfMonth.toString().padStart(2, '0')
    val month = local.monthNumber.toString().padStart(2, '0')
    val hour = local.hour.toString().padStart(2, '0')
    val min = local.minute.toString().padStart(2, '0')
    return "$day/$month/${local.year} $hour:$min"
}

