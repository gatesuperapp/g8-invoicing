package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.a4a.g8invoicing.backup.BackupController
import com.a4a.g8invoicing.data.auth.SubscriptionState
import com.a4a.g8invoicing.data.auth.isPremium
import com.a4a.g8invoicing.ui.theme.ColorOrange
import com.a4a.g8invoicing.ui.theme.textBodyBold
import com.a4a.g8invoicing.ui.theme.textSecondary
import com.a4a.g8invoicing.pdf.PdfFolderController
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.account_backup_data_activated
import com.a4a.g8invoicing.shared.resources.account_backup_data_active_body
import com.a4a.g8invoicing.shared.resources.account_backup_data_disable_confirm_body
import com.a4a.g8invoicing.shared.resources.account_backup_data_disable_confirm_title
import com.a4a.g8invoicing.shared.resources.account_backup_data_disable_confirm_yes
import com.a4a.g8invoicing.shared.resources.account_backup_data_folder_row
import com.a4a.g8invoicing.shared.resources.account_backup_data_inactive_body
import com.a4a.g8invoicing.shared.resources.about_contact_email
import com.a4a.g8invoicing.shared.resources.account_advanced_title
import com.a4a.g8invoicing.shared.resources.account_backup_auto_first_run_error_message
import com.a4a.g8invoicing.shared.resources.account_backup_auto_first_run_error_title
import com.a4a.g8invoicing.shared.resources.account_cancellation_date
import com.a4a.g8invoicing.shared.resources.account_delete_cta
import com.a4a.g8invoicing.shared.resources.account_logout_confirm_message
import com.a4a.g8invoicing.shared.resources.account_logout_confirm_title
import com.a4a.g8invoicing.shared.resources.account_logout_confirm_yes
import com.a4a.g8invoicing.shared.resources.account_premium_row_advanced
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_cancel
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_confirm
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_message
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_title
import com.a4a.g8invoicing.shared.resources.account_delete_error
import com.a4a.g8invoicing.shared.resources.account_delete_success_message
import com.a4a.g8invoicing.shared.resources.account_delete_success_title
import com.a4a.g8invoicing.shared.resources.account_manage_subscription
import com.a4a.g8invoicing.shared.resources.account_manage_subscription_url
import com.a4a.g8invoicing.shared.resources.account_renewal_date
import com.a4a.g8invoicing.shared.resources.account_status_canceled_body
import com.a4a.g8invoicing.shared.resources.account_status_canceled_title
import com.a4a.g8invoicing.shared.resources.account_status_payment_failed_body
import com.a4a.g8invoicing.shared.resources.account_status_payment_failed_title
import com.a4a.g8invoicing.shared.resources.account_status_premium_fab
import com.a4a.g8invoicing.shared.resources.account_status_premium_fly
import com.a4a.g8invoicing.shared.resources.ok
import com.a4a.g8invoicing.shared.resources.account_backup_data_last_label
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
import com.a4a.g8invoicing.ui.shared.AppInfoDialog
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

    val isConnectedPremium = isPremium && uiState.isLoggedIn
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val stripeFallbackUrl = stringResource(Res.string.account_manage_subscription_url)
    var showLogoutConfirm by remember { mutableStateOf(false) }

    // Page title never carries the ✨ star — the row in Mon Compte can
    // tease with it, but once we're on the Premium page itself the glyph
    // repeats visually with the TopBar + subscription badge below.
    SettingsScaffold(
        title = "Premium",
        navController = navController,
        onClickBack = onClickBack,
        // Reshow-intro button only makes sense for the non-premium header
        // block — when connected premium the top is the subscription card,
        // which isn't dismissable.
        onReshowIntro = if (!isConnectedPremium && introDismissed) {
            {
                introPrefs.setDismissed(
                    com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_PREMIUM, false
                )
                introDismissed = false
            }
        } else null,
    ) {
        if (isConnectedPremium) {
            // Pretty subscription card at the top (restores the pre-2.5
            // pattern) — "𝕘𝟠 Fly ⭐ Premium" / "𝕘𝟠 Fab ⭐ Premium" badge +
            // renewal/cancellation date, or an orange alert card when the
            // subscription is in trouble (past_due / unpaid / canceled).
            PremiumSubscriptionCard(
                subscriptionState = subscriptionState,
                onManageSubscription = {
                    viewModel.openCustomerPortal(stripeFallbackUrl) { url ->
                        uriHandler.openUri(url)
                    }
                },
            )
        } else if (!introDismissed) {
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

        if (isConnectedPremium) {
            // First group: read-only info + Stripe portal shortcut (the user's
            // "learn/change my subscription" stack). Second group: account-
            // lifecycle rows (sign out + irreversible Avancé) pulled into their
            // own card so a stray tap on Logout/Avancé doesn't sit right next
            // to "Modifier mon abonnement".
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_premium_manage_row_info),
                    onClick = { navController.navigate(Screen.AccountPremiumInfo.name) },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_premium_manage_row_modify),
                    showDivider = false,
                    onClick = {
                        viewModel.openCustomerPortal(stripeFallbackUrl) { url ->
                            uriHandler.openUri(url)
                        }
                    },
                )
            }
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_premium_manage_row_logout),
                    onClick = { showLogoutConfirm = true },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_premium_row_advanced),
                    showDivider = false,
                    onClick = { navController.navigate(Screen.AccountPremiumAdvanced.name) },
                )
            }
        } else {
            // Non-premium / logged-out: Benefits teaser + Connect row that
            // opens the dedicated login page. Keeping Connect on its own
            // page avoids crowding this screen with the magic-link form
            // when the user is only browsing.
            SettingsGroup {
                SettingsRow(
                    label = stringResource(Res.string.account_premium_row_benefits),
                    onClick = { navController.navigate(Screen.AccountPremiumBenefits.name) },
                )
                SettingsRow(
                    label = stringResource(Res.string.account_premium_row_connect),
                    showDivider = false,
                    onClick = { navController.navigate(Screen.AccountPremiumConnect.name) },
                )
            }
        }
    }

    if (showLogoutConfirm) {
        // Title omitted — the body copy alone reads as the question, so the
        // header would just repeat it.
        AppConfirmDialog(
            body = stringResource(Res.string.account_logout_confirm_message),
            confirmText = stringResource(Res.string.account_logout_confirm_yes),
            onConfirm = {
                showLogoutConfirm = false
                viewModel.logout()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }
}

// Dedicated login page for non-premium users — hosts the magic-link form.
// Split from AccountPremiumScreen so the Premium root stays a navigation
// overview and the connect flow has room to breathe.
@Composable
fun AccountPremiumConnectScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val uiState = viewModel.uiState
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    SettingsScaffold(
        title = stringResource(Res.string.account_premium_connect_page_title),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsCardBlock {
            LoggedOutContent(
                uiState = uiState,
                onSubmit = { viewModel.requestMagicLink(it) },
                onClearError = { viewModel.clearError() },
                onClearSuccess = { viewModel.clearSuccess() },
                uriHandler = uriHandler,
            )
        }
    }
}

// Top-of-screen card that prints the user's plan ("𝕘𝟠 Fly ⭐ Premium" / Fab)
// with renewal date, OR an orange alert when Stripe says the subscription
// is in a bad state (past_due / unpaid / canceled). Mirrors the look of the
// pre-2.5 Account header so returning users land back on familiar ground.
@Composable
private fun PremiumSubscriptionCard(
    subscriptionState: SubscriptionState,
    onManageSubscription: () -> Unit,
) {
    val known = subscriptionState as? SubscriptionState.Known ?: return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Minimal top padding so the card hugs the SettingsScaffold
            // header, generous bottom padding so the next SettingsGroup
            // doesn't crowd the renewal date.
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
    ) {
        when (known.status) {
            "active" -> {
                val premiumStatusRes = when (known.product) {
                    "fly" -> Res.string.account_status_premium_fly
                    "fab" -> Res.string.account_status_premium_fab
                    else -> null
                }
                if (premiumStatusRes != null) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = AppColors.accent.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .border(
                                width = 1.dp,
                                color = AppColors.accent.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(premiumStatusRes),
                            color = AppColors.accent,
                        )
                    }
                    known.currentPeriodEndMs?.let { ms ->
                        Spacer(Modifier.height(8.dp))
                        val dateLabel = formatInfoDate(ms)
                        Text(
                            text = if (known.cancelAtPeriodEnd) {
                                stringResource(Res.string.account_cancellation_date, dateLabel)
                            } else {
                                stringResource(Res.string.account_renewal_date, dateLabel)
                            },
                            style = MaterialTheme.typography.textSecondary,
                        )
                    }
                }
            }
            "past_due", "unpaid", "incomplete" -> SubscriptionAlertCard(
                title = stringResource(Res.string.account_status_payment_failed_title),
                body = stringResource(Res.string.account_status_payment_failed_body),
                ctaLabel = stringResource(Res.string.account_manage_subscription),
                onCtaClick = onManageSubscription,
            )
            "canceled" -> SubscriptionAlertCard(
                title = stringResource(Res.string.account_status_canceled_title),
                body = stringResource(Res.string.account_status_canceled_body),
                ctaLabel = stringResource(Res.string.account_manage_subscription),
                onCtaClick = onManageSubscription,
            )
        }
    }
}

@Composable
private fun SubscriptionAlertCard(
    title: String,
    body: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = ColorOrange.copy(alpha = 0.10f),
                shape = RoundedCornerShape(10.dp),
            )
            .border(
                width = 1.dp,
                color = ColorOrange.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.textBodyBold,
            color = ColorOrange,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.textSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            modifier = Modifier.clickable { onCtaClick() },
            text = ctaLabel,
            style = MaterialTheme.typography.textSecondary.copy(
                color = AppColors.accent,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
            ),
        )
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

// Sub-page accessed from Premium > Avancé. Currently just the delete
// account row + its confirm/result dialogs — kept behind an extra tap so
// the destructive action doesn't sit next to the regular manage rows.
@Composable
fun AccountPremiumAdvancedScreen(
    navController: NavController,
    onClickBack: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val uiState = viewModel.uiState
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showDeletionResult by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(Res.string.account_advanced_title),
        navController = navController,
        onClickBack = onClickBack,
    ) {
        SettingsGroup {
            SettingsRow(
                label = stringResource(Res.string.account_delete_cta),
                showDivider = false,
                onClick = { showDeleteAccountDialog = true },
            )
        }
    }

    if (showDeleteAccountDialog) {
        AppConfirmDialog(
            title = stringResource(Res.string.account_delete_dialog_title),
            body = stringResource(Res.string.account_delete_dialog_message),
            confirmText = stringResource(Res.string.account_delete_dialog_confirm),
            cancelText = stringResource(Res.string.account_delete_dialog_cancel),
            destructive = true,
            onConfirm = {
                showDeleteAccountDialog = false
                showDeletionResult = true
                viewModel.deleteAccount()
            },
            onDismiss = { showDeleteAccountDialog = false },
        )
    }

    if (showDeletionResult) {
        DeleteAccountResultDialog(
            uiState = uiState,
            onClose = {
                showDeletionResult = false
                viewModel.clearAccountDeleted()
                viewModel.clearDeleteError()
            },
            uriHandler = uriHandler,
        )
    }
}

// Loader / success / error aggregator for the delete-account call. Mirrors
// the AlertDialog variant that used to live in Account.kt — kept co-located
// with the trigger row so the whole deletion flow reads top-to-bottom.
@Composable
private fun DeleteAccountResultDialog(
    uiState: AccountUiState,
    onClose: () -> Unit,
    uriHandler: androidx.compose.ui.platform.UriHandler,
) {
    val contactEmail = stringResource(Res.string.about_contact_email)
    val errorPrefix = stringResource(Res.string.account_delete_error)
    val accentColor = AppColors.accent
    val errorAnnotated = remember(uiState.deleteErrorMessage) {
        if (uiState.deleteErrorMessage == null) null else androidx.compose.ui.text.buildAnnotatedString {
            append(errorPrefix)
            pushStringAnnotation(tag = "email", annotation = "mailto:$contactEmail")
            withStyle(style = androidx.compose.ui.text.SpanStyle(color = accentColor)) {
                append(contactEmail)
            }
            pop()
        }
    }

    androidx.compose.material3.AlertDialog(
        // Block dismissal while the call is in flight — avoid "did it work?"
        // mid-delete ambiguity.
        onDismissRequest = { if (!uiState.isDeleting) onClose() },
        title = {
            if (uiState.accountDeleted) {
                Text(stringResource(Res.string.account_delete_success_title))
            }
        },
        text = {
            when {
                uiState.isDeleting -> Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.CircularProgressIndicator(color = AppColors.accent)
                }
                uiState.accountDeleted -> Text(
                    stringResource(Res.string.account_delete_success_message)
                )
                errorAnnotated != null -> androidx.compose.foundation.text.ClickableText(
                    text = errorAnnotated,
                    style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.textPrimary),
                    onClick = { offset ->
                        errorAnnotated
                            .getStringAnnotations(tag = "email", start = offset, end = offset)
                            .firstOrNull()
                            ?.let { uriHandler.openUri(it.item) }
                    },
                )
            }
        },
        confirmButton = {
            if (!uiState.isDeleting) {
                androidx.compose.material3.TextButton(onClick = onClose) {
                    Text(stringResource(Res.string.ok), color = AppColors.accent)
                }
            }
        },
    )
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
        // Benefits list — moved here from a dedicated sub-page so the user
        // sees what their plan includes next to the plan name itself.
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
    onExportDatabase: () -> ExportResult = { ExportResult.Error("Not available on this platform") },
    // Fired after a successful Downloads export; MainCompose uses it to
    // surface the "Veux-tu te l'envoyer par mail ?" dialog.
    onExportedForEmail: (String) -> Unit = {},
) {
    val backupController: BackupController = koinInject()
    val backupState by backupController.state.collectAsState()
    val isAutoActive = backupState.isActive
    var showDisableAutoConfirm by remember { mutableStateOf(false) }
    var exportErrorMessage by remember { mutableStateOf<String?>(null) }

    // "Sauvegarder maintenant" flow — restores the pre-2.5 pattern that
    // dropped during the Mon Compte redesign. Always writes a timestamped
    // zip to Downloads and surfaces the email-prompt dialog so the user
    // ends up with a copy outside the device, even when auto-backup is on
    // (the SAF folder lives on the same device until Nextcloud / Syncthing
    // sync — not a guarantee the user has an off-device copy).
    val runManualBackup: () -> Unit = {
        when (val result = onExportDatabase()) {
            is ExportResult.Success -> {
                backupController.markManualExport()
                onExportedForEmail(result.filePath)
            }
            is ExportResult.Error -> {
                exportErrorMessage = result.message
            }
        }
    }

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
                    onClick = runManualBackup,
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
                // Always writes a timestamped zip to Downloads and surfaces
                // the email-prompt dialog — no SAF folder required (the
                // user may never activate auto-backup and still deserves an
                // easy off-device copy).
                SettingsRow(
                    label = stringResource(Res.string.account_backup_data_save_now),
                    onClick = runManualBackup,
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

    // Export failure surface — rare (no storage perm, disk full, …). Reuses
    // the same visual as the auto-backup error dialogs for consistency.
    exportErrorMessage?.let { msg ->
        AppInfoDialog(
            title = stringResource(Res.string.account_backup_auto_first_run_error_title),
            body = stringResource(
                Res.string.account_backup_auto_first_run_error_message,
                msg,
            ),
            onDismiss = { exportErrorMessage = null },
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

