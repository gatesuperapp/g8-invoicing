package com.a4a.g8invoicing.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.a4a.g8invoicing.ui.screens.shared.ScaffoldWithDimmedOverlay
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import com.a4a.g8invoicing.data.AppLanguage
import com.a4a.g8invoicing.data.CurrencyManager
import com.a4a.g8invoicing.data.LocaleManager
import com.a4a.g8invoicing.data.currencyDisplayName
import com.a4a.g8invoicing.data.currencySymbol
import com.a4a.g8invoicing.ui.screens.shared.CurrencyPicker
import com.a4a.g8invoicing.backup.BackupController
import com.a4a.g8invoicing.pdf.PdfFolderController
import com.a4a.g8invoicing.data.auth.SubscriptionState
import com.a4a.g8invoicing.data.auth.isPremium
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.about_language_english
import com.a4a.g8invoicing.shared.resources.about_terms_of_service_url_1
import com.a4a.g8invoicing.shared.resources.about_terms_of_service_url_2
import com.a4a.g8invoicing.shared.resources.account_legal_line
import com.a4a.g8invoicing.shared.resources.account_legal_privacy_label
import com.a4a.g8invoicing.shared.resources.account_legal_terms_label
import com.a4a.g8invoicing.shared.resources.about_language_french
import com.a4a.g8invoicing.shared.resources.about_language_german
import com.a4a.g8invoicing.shared.resources.about_language_spanish
import com.a4a.g8invoicing.shared.resources.about_language_system
import com.a4a.g8invoicing.shared.resources.about_title_language
import com.a4a.g8invoicing.shared.resources.account_currency_title
import com.a4a.g8invoicing.shared.resources.account_currency_and_language_title
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Switch
import com.a4a.g8invoicing.ui.shared.AlertDialogDeleteDocument
import com.a4a.g8invoicing.ui.shared.AppChoiceDialog
import com.a4a.g8invoicing.ui.shared.AppDialogChoice
import com.a4a.g8invoicing.ui.shared.CollapsibleSection
import com.a4a.g8invoicing.ui.shared.SettingsGroup
import com.a4a.g8invoicing.ui.shared.SettingsGroupLabel
import com.a4a.g8invoicing.ui.shared.SettingsHeaderBlock
import com.a4a.g8invoicing.ui.shared.SettingsRow
import com.a4a.g8invoicing.ui.shared.FormInputsValidator
import com.a4a.g8invoicing.ui.shared.WebsiteFooter
import com.a4a.g8invoicing.shared.resources.account_auth_email_label
import com.a4a.g8invoicing.shared.resources.account_website_label
import com.a4a.g8invoicing.shared.resources.account_website_url
import com.a4a.g8invoicing.shared.resources.gstore_footer_free
import com.a4a.g8invoicing.shared.resources.account_auth_error
import com.a4a.g8invoicing.shared.resources.account_auth_invalid_email
import com.a4a.g8invoicing.shared.resources.account_auth_link_sent
import com.a4a.g8invoicing.shared.resources.account_auth_send_link
import com.a4a.g8invoicing.shared.resources.account_add_company
import com.a4a.g8invoicing.shared.resources.account_appearance_title
import com.a4a.g8invoicing.shared.resources.account_dark_mode_switch
import com.a4a.g8invoicing.shared.resources.account_logout
import com.a4a.g8invoicing.shared.resources.account_my_companies
import com.a4a.g8invoicing.shared.resources.document_bottom_sheet_picker_edit_link
import com.a4a.g8invoicing.shared.resources.drawer_my_company
import com.a4a.g8invoicing.shared.resources.account_manage_subscription
import com.a4a.g8invoicing.shared.resources.account_manage_subscription_url
import com.a4a.g8invoicing.shared.resources.account_cancellation_date
import com.a4a.g8invoicing.shared.resources.account_renewal_date
import com.a4a.g8invoicing.shared.resources.account_status_canceled_body
import com.a4a.g8invoicing.shared.resources.account_status_canceled_title
import com.a4a.g8invoicing.shared.resources.account_status_payment_failed_body
import com.a4a.g8invoicing.shared.resources.account_status_payment_failed_title
import com.a4a.g8invoicing.shared.resources.account_status_premium_fab
import com.a4a.g8invoicing.shared.resources.account_status_premium_fly
import com.a4a.g8invoicing.shared.resources.about_backup_text
import com.a4a.g8invoicing.shared.resources.about_contact_email
import com.a4a.g8invoicing.shared.resources.about_download_database
import com.a4a.g8invoicing.shared.resources.about_title_backup
import com.a4a.g8invoicing.shared.resources.account_auth_link_expired
import com.a4a.g8invoicing.shared.resources.account_auth_login_failed
import com.a4a.g8invoicing.shared.resources.account_header_description
import com.a4a.g8invoicing.shared.resources.account_premium_activated
import com.a4a.g8invoicing.shared.resources.account_premium_deactivated
import com.a4a.g8invoicing.shared.resources.account_row_backup_data
import com.a4a.g8invoicing.shared.resources.account_row_currency
import com.a4a.g8invoicing.shared.resources.account_row_language
import com.a4a.g8invoicing.shared.resources.account_row_backup_pdf
import com.a4a.g8invoicing.shared.resources.account_row_dark_mode
import com.a4a.g8invoicing.shared.resources.account_row_premium
import com.a4a.g8invoicing.shared.resources.account_section_appearance
import com.a4a.g8invoicing.shared.resources.account_section_backup
import com.a4a.g8invoicing.shared.resources.account_section_preferences
import com.a4a.g8invoicing.shared.resources.account_backup_auto_ago_days
import com.a4a.g8invoicing.shared.resources.account_backup_pdf_folder_default
import com.a4a.g8invoicing.shared.resources.account_backup_data_inactive_body
import com.a4a.g8invoicing.shared.resources.account_backup_auto_ago_hours
import com.a4a.g8invoicing.shared.resources.account_backup_auto_ago_just_now
import com.a4a.g8invoicing.shared.resources.account_backup_auto_ago_minutes
import com.a4a.g8invoicing.shared.resources.account_backup_cta_restore
import com.a4a.g8invoicing.shared.resources.account_backup_cta_save
import com.a4a.g8invoicing.shared.resources.account_backup_cta_save_now
import com.a4a.g8invoicing.shared.resources.account_backup_dialog_message
import com.a4a.g8invoicing.shared.resources.account_backup_dialog_no
import com.a4a.g8invoicing.shared.resources.account_backup_dialog_title
import com.a4a.g8invoicing.shared.resources.account_backup_dialog_yes
import com.a4a.g8invoicing.shared.resources.account_backup_premium_teaser
import com.a4a.g8invoicing.shared.resources.account_backup_row_folder_label
import com.a4a.g8invoicing.shared.resources.account_backup_row_subtitle_backup
import com.a4a.g8invoicing.shared.resources.account_backup_row_subtitle_pdf
import com.a4a.g8invoicing.shared.resources.account_backup_row_subtitle_unified
import com.a4a.g8invoicing.shared.resources.account_backup_status_last
import com.a4a.g8invoicing.shared.resources.account_backup_status_never
import com.a4a.g8invoicing.shared.resources.account_delete_cta
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_cancel
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_confirm
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_message
import com.a4a.g8invoicing.shared.resources.account_delete_dialog_title
import com.a4a.g8invoicing.shared.resources.account_delete_error
import com.a4a.g8invoicing.shared.resources.account_delete_success_message
import com.a4a.g8invoicing.shared.resources.account_delete_success_title
import com.a4a.g8invoicing.shared.resources.account_section_advanced
import com.a4a.g8invoicing.shared.resources.drawer_my_account
import com.a4a.g8invoicing.shared.resources.entreprise_delete_blocked_message
import com.a4a.g8invoicing.shared.resources.entreprise_delete_blocked_title
import com.a4a.g8invoicing.shared.resources.ok
import com.a4a.g8invoicing.ui.navigation.Category
import com.a4a.g8invoicing.ui.shared.GeneralBottomBar
import com.a4a.g8invoicing.ui.navigation.Screen
import com.a4a.g8invoicing.ui.theme.AppColors
import com.a4a.g8invoicing.ui.theme.ColorDarkGrayTransp
import com.a4a.g8invoicing.ui.theme.ColorHotPink
import com.a4a.g8invoicing.ui.theme.ColorOrange
import com.a4a.g8invoicing.ui.theme.ColorOrangeAmber
import com.a4a.g8invoicing.ui.theme.ColorRedLate
import com.a4a.g8invoicing.ui.states.ClientOrIssuerState
import com.a4a.g8invoicing.ui.viewmodels.ClientOrIssuerListViewModel
import com.a4a.g8invoicing.ui.theme.textBody
import com.a4a.g8invoicing.ui.theme.textBodyBold
import com.a4a.g8invoicing.ui.theme.textBodySmall
import com.a4a.g8invoicing.ui.theme.textCaption
import com.a4a.g8invoicing.ui.theme.textScreenTitle
import com.a4a.g8invoicing.ui.theme.textSecondary
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.a4a.g8invoicing.data.auth.ActivatedModulesRepository
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun Account(
    navController: NavController,
    onClickCategory: (Category) -> Unit,
    onClickBack: () -> Unit,
    onShareContent: (String) -> Unit = {},
    onExportDatabase: () -> ExportResult = { ExportResult.Error("Not available on this platform") },
    onSendDatabaseByEmail: (String) -> Unit = {},
    onRestoreDatabase: () -> Unit = {},
    isCategoriesMenuOpen: Boolean = false,
    onCategoriesMenuOpenChange: (Boolean) -> Unit = {},
    // Optional hint from the nav arg (?section=my_companies) — when set to a
    // known section id, the matching CollapsibleSection lands expanded.
    expandSection: String? = null,
    // Dark-mode toggle wiring (Apparence section). `isDarkMode` reflects the
    // effective state used by the theme wrapper (system default or explicit
    // override). `onSetDarkMode` persists an explicit override in DataStore
    // so the choice survives across launches.
    isDarkMode: Boolean = false,
    onSetDarkMode: (Boolean) -> Unit = {},
    viewModel: AccountViewModel = koinViewModel(),
    issuersListViewModel: ClientOrIssuerListViewModel = koinViewModel(),
) {
    val uriHandler = LocalUriHandler.current
    val uiState = viewModel.uiState
    val issuersUiState by issuersListViewModel.issuersUiState.collectAsState()
    val issuersCount = issuersUiState.clientsOrIssuerList.orEmpty().size

    val isDimActive = remember { mutableStateOf(false) }

    // Backup section local state (export + send-by-email + error dialogs).
    var exportedFilePath by remember { mutableStateOf<String?>(null) }
    var exportErrorMessage by remember { mutableStateOf<String?>(null) }
    var showExportErrorDialog by remember { mutableStateOf(false) }
    var showSendDatabaseByEmailDialog by remember { mutableStateOf(false) }

    // Delete-account confirmation dialog (Avancé section).
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    // Result dialog opens immediately on confirm and morphs between loader → success →
    // error as the DELETE /v1/account call resolves. Keeping it a single dialog means the
    // user sees an instant response to their click instead of "nothing happens for 3s".
    var showDeletionResult by remember { mutableStateOf(false) }

    // Animated violet/pink brush, shared by call-to-action buttons in this screen.
    val infiniteTransition = rememberInfiniteTransition(label = "border")
    val targetOffset = with(LocalDensity.current) { 1000.dp.toPx() }
    val brushOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = targetOffset,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset"
    )
    val brushSize = 400f
    val ctaBrush = Brush.linearGradient(
        colors = listOf(AppColors.accent, ColorHotPink),
        start = Offset(brushOffset, brushOffset),
        end = Offset(brushOffset + brushSize, brushOffset + brushSize),
        tileMode = TileMode.Mirror
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (uiState.isLoggedIn) {
            viewModel.refreshSubscription()
        }
    }

    val introPrefs: com.a4a.g8invoicing.data.IntroDismissPrefs = koinInject()
    var introDismissed by remember {
        mutableStateOf(introPrefs.isDismissed(com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_ACCOUNT))
    }

    ScaffoldWithDimmedOverlay(
        isDimmed = isDimActive.value,
        onDismissDim = { isDimActive.value = false },
        containerColor = AppColors.screenGrouped,
        topBar = {
            com.a4a.g8invoicing.ui.navigation.TopBar(
                title = stringResource(Res.string.drawer_my_account),
                navController = navController,
                onClickBackArrow = onClickBack,
                isCancelCtaDisplayed = false,
                appBarAction = if (introDismissed) {
                    com.a4a.g8invoicing.ui.navigation.AppBarAction(
                        icon = Icons.Outlined.Info,
                        description = "",
                        iconSizeDp = 18,
                        iconColor = AppColors.textPale,
                        onClick = {
                            introPrefs.setDismissed(
                                com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_ACCOUNT, false
                            )
                            introDismissed = false
                        },
                    )
                } else null,
            )
        },
        bottomBar = {
            GeneralBottomBar(
                navController = navController,
                onClickCategory = onClickCategory,
                onChangeBackground = { isDimActive.value = !isDimActive.value },
                isButtonNewDisplayed = false,
                isCategoriesMenuOpen = isCategoriesMenuOpen,
                onCategoriesMenuOpenChange = onCategoriesMenuOpenChange,
            )
        },
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.screenGrouped),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(top = 120.dp, bottom = 140.dp, start = 16.dp, end = 16.dp)
                    .fillMaxSize(),
            ) {
                val subscriptionState by viewModel.subscriptionState.collectAsState()
                val isPremium = subscriptionState.isPremium()

                if (!introDismissed) {
                    SettingsHeaderBlock(
                        description = stringResource(Res.string.account_header_description),
                        icon = androidx.compose.material.icons.Icons.Outlined.Person,
                        onDismiss = {
                            introPrefs.setDismissed(
                                com.a4a.g8invoicing.data.IntroDismissPrefs.KEY_ACCOUNT, true
                            )
                            introDismissed = true
                        },
                    )
                }

                // Premium block
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.account_row_premium),
                        value = stringResource(
                            if (isPremium) Res.string.account_premium_activated
                            else Res.string.account_premium_deactivated
                        ),
                        showDivider = false,
                        onClick = { navController.navigate(Screen.AccountPremium.name) },
                    )
                }

                // Sauvegarde block
                SettingsGroupLabel(
                    stringResource(Res.string.account_section_backup)
                )
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.account_row_backup_pdf),
                        onClick = { navController.navigate(Screen.AccountBackupPdf.name) },
                    )
                    SettingsRow(
                        label = stringResource(Res.string.account_row_backup_data),
                        showDivider = false,
                        onClick = { navController.navigate(Screen.AccountBackupData.name) },
                    )
                }

                // Mes entreprises block
                val myCompaniesTitle = if (issuersCount <= 1) {
                    stringResource(Res.string.drawer_my_company)
                } else {
                    stringResource(Res.string.account_my_companies)
                }
                SettingsGroupLabel(myCompaniesTitle)
                SettingsGroup {
                    MyCompaniesSection(navController = navController)
                }

                // Préférences — rows that navigate to dedicated sub-pages.
                val currencyManager: com.a4a.g8invoicing.data.CurrencyManager = koinInject()
                val localeManager: com.a4a.g8invoicing.data.LocaleManager = koinInject()
                val currentCurrency = currencyManager.currentCurrency
                val currentLanguage = localeManager.currentLanguage
                val languageLabel = when (currentLanguage) {
                    com.a4a.g8invoicing.data.AppLanguage.SYSTEM ->
                        stringResource(Res.string.about_language_system)
                    com.a4a.g8invoicing.data.AppLanguage.FRENCH ->
                        stringResource(Res.string.about_language_french)
                    com.a4a.g8invoicing.data.AppLanguage.ENGLISH ->
                        stringResource(Res.string.about_language_english)
                    com.a4a.g8invoicing.data.AppLanguage.GERMAN ->
                        stringResource(Res.string.about_language_german)
                    com.a4a.g8invoicing.data.AppLanguage.SPANISH ->
                        stringResource(Res.string.about_language_spanish)
                }
                SettingsGroupLabel(
                    stringResource(Res.string.account_section_preferences)
                )
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.account_row_currency),
                        value = currentCurrency,
                        onClick = { navController.navigate(Screen.AccountCurrency.name) },
                    )
                    SettingsRow(
                        label = stringResource(Res.string.account_row_language),
                        value = languageLabel,
                        showDivider = false,
                        onClick = { navController.navigate(Screen.AccountLanguage.name) },
                    )
                }

                // Apparence
                SettingsGroupLabel(
                    stringResource(Res.string.account_section_appearance)
                )
                SettingsGroup {
                    SettingsRow(
                        label = stringResource(Res.string.account_row_dark_mode),
                        showChevron = false,
                        showDivider = false,
                        trailing = {
                            // requiredSize constrains both the layout size
                            // and the tap target so the row stays at 44dp;
                            // scale only transforms the visual, not the
                            // intrinsic 52×32 dp Material3 Switch bounds.
                            Box(
                                modifier = Modifier.requiredSize(width = 40.dp, height = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Switch(
                                    checked = isDarkMode,
                                    onCheckedChange = onSetDarkMode,
                                    modifier = Modifier.scale(0.7f),
                                    colors = androidx.compose.material3.SwitchDefaults.colors(
                                        checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                                        checkedTrackColor = AppColors.switchCheckedTrack,
                                        checkedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                        uncheckedThumbColor = AppColors.switchUncheckedThumb,
                                        uncheckedTrackColor = AppColors.switchUncheckedTrack,
                                        uncheckedBorderColor = Color.Transparent,
                                    ),
                                )
                            }
                        },
                    )
                }

                // Avancé — delete account hidden behind a hint-style row
                if (uiState.isLoggedIn) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clickable(enabled = !uiState.isDeleting) {
                                showDeleteAccountDialog = true
                            },
                        text = stringResource(Res.string.account_delete_cta),
                        style = MaterialTheme.typography.textSecondary.copy(
                            color = ColorRedLate,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                val websiteUrl = stringResource(Res.string.account_website_url)
                WebsiteFooter(
                    prefix = stringResource(Res.string.gstore_footer_free),
                    linkLabel = stringResource(Res.string.account_website_label),
                    onClickLink = { uriHandler.openUri(websiteUrl) },
                    textAlign = TextAlign.Start,
                    horizontalPadding = 15.dp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LegalLinksFooter(uriHandler = uriHandler)
                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        if (showDeleteAccountDialog) {
            com.a4a.g8invoicing.ui.shared.AppConfirmDialog(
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
            val contactEmail = stringResource(Res.string.about_contact_email)
            val errorPrefix = stringResource(Res.string.account_delete_error)
            // Capture the theme accent in a plain local — remember{}'s lambda
            // isn't @Composable so AppColors can't be read from inside it.
            val accentColor = AppColors.accent

            // Errors include a tappable mailto: contact@the-gate.fr — same construction
            // as AuthMessageDialog, inlined here so we can drop it into the same dialog
            // body as the loader/success state.
            val errorAnnotated = remember(uiState.deleteErrorMessage) {
                if (uiState.deleteErrorMessage == null) null else buildAnnotatedString {
                    append(errorPrefix)
                    pushStringAnnotation(tag = "email", annotation = "mailto:$contactEmail")
                    withStyle(style = SpanStyle(color = accentColor)) { append(contactEmail) }
                    pop()
                }
            }

            val closeAndReset: () -> Unit = {
                showDeletionResult = false
                viewModel.clearAccountDeleted()
                viewModel.clearDeleteError()
            }

            AlertDialog(
                // Block dismissal (back button / tap outside) while the call is in flight
                // so the user can't accidentally close mid-delete and end up unsure
                // whether it succeeded.
                onDismissRequest = { if (!uiState.isDeleting) closeAndReset() },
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
                            CircularProgressIndicator(color = AppColors.accent)
                        }
                        uiState.accountDeleted -> Text(
                            stringResource(Res.string.account_delete_success_message)
                        )
                        errorAnnotated != null -> ClickableText(
                            text = errorAnnotated,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = AppColors.textPrimary,
                            ),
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
                    // Hide the OK while loading — there's nothing to confirm yet, and
                    // we don't want the user to dismiss the dialog mid-call.
                    if (!uiState.isDeleting) {
                        TextButton(onClick = closeAndReset) {
                            Text(stringResource(Res.string.ok), color = AppColors.accent)
                        }
                    }
                },
            )
        }

        if (showSendDatabaseByEmailDialog && exportedFilePath != null) {
            com.a4a.g8invoicing.ui.shared.AppConfirmDialog(
                title = stringResource(Res.string.account_backup_dialog_title),
                body = stringResource(Res.string.account_backup_dialog_message),
                confirmText = stringResource(Res.string.account_backup_dialog_yes),
                cancelText = stringResource(Res.string.account_backup_dialog_no),
                onConfirm = {
                    showSendDatabaseByEmailDialog = false
                    exportedFilePath?.let { onSendDatabaseByEmail(it) }
                },
                onDismiss = { showSendDatabaseByEmailDialog = false },
            )
        }

        if (showExportErrorDialog) {
            com.a4a.g8invoicing.ui.shared.AppInfoDialog(
                body = exportErrorMessage ?: "",
                confirmText = stringResource(Res.string.ok),
                onDismiss = { showExportErrorDialog = false },
            )
        }
    }
}

@Composable
fun AuthMessageDialog(
    messagePrefix: String,
    contactEmail: String?,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    onDismiss: () -> Unit,
    showOhNoHeader: Boolean = false,
) {
    val annotatedString = buildAnnotatedString {
        append(messagePrefix)
        if (contactEmail != null) {
            pushStringAnnotation(tag = "email", annotation = "mailto:$contactEmail")
            withStyle(style = SpanStyle(color = AppColors.accent)) {
                append(contactEmail)
            }
            pop()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column {
                if (showOhNoHeader) {
                    // Same "oh no" + kaomoji block as the export error dialog
                    // (alert_dialog_error) — kept at the modal's body text size so
                    // it stays consistent across the app. Explicit `color`
                    // because inheritance from AlertDialog's onSurface can pick
                    // up the wrong tone on dark mode and turn the kaomoji into
                    // a smudge — pinning to textPrimary keeps it legible.
                    Text(
                        text = OH_NO_HEADER,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                ClickableText(
                    text = annotatedString,
                    // Force AppColors.textPrimary — ClickableText's inherited
                    // color falls back to the ambient AlertDialog text colour,
                    // which stays anchored dark on dark theme when the
                    // prefix span has no explicit color of its own.
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = AppColors.textPrimary,
                    ),
                    onClick = { offset ->
                        annotatedString
                            .getStringAnnotations(tag = "email", start = offset, end = offset)
                            .firstOrNull()?.let { uriHandler.openUri(it.item) }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.ok), color = AppColors.accent)
            }
        },
    )
}

// TODO(i18n): move these to strings.xml via the `translations` branch post-1.9.
// Kept as Kotlin constants for now so release/1.9 doesn't have to round-trip through
// Weblate for shipping.
private const val OH_NO_HEADER = "𝕠𝕙 𝕟𝕠\n((˃ᯅ˂)ノ)"
private const val OFFLINE_MESSAGE_FR =
    "Tu sembles hors-ligne.. ou ta connexion internet (Wi-Fi ou données mobile) est instable."

@Composable
internal fun ColumnScope.LoggedOutContent(
    uiState: AccountUiState,
    onSubmit: (String) -> Unit,
    onClearError: () -> Unit,
    onClearSuccess: () -> Unit,
    uriHandler: androidx.compose.ui.platform.UriHandler,
) {
    var email by remember { mutableStateOf("") }
    // Stays false until the user clicks "Receive my link" with an invalid
    // value. We don't want to flash a red error while they're still typing.
    var hasAttemptedSubmit by remember { mutableStateOf(false) }


    val violetSelectionColors = TextSelectionColors(
        handleColor = Color.Transparent,
        backgroundColor = AppColors.accent.copy(alpha = 0.3f),
    )
    val trimmedEmail = email.trim()
    val emailIsValid = FormInputsValidator.isEmailValid(trimmedEmail)
    val showInvalidEmailError = hasAttemptedSubmit && !emailIsValid

    CompositionLocalProvider(LocalTextSelectionColors provides violetSelectionColors) {
        OutlinedTextField(
            value = email,
            onValueChange = { newValue ->
                // Cap at RFC 5321 max so we don't ever submit a 1MB string.
                email = if (newValue.length > FormInputsValidator.EMAIL_MAX_LENGTH) {
                    newValue.take(FormInputsValidator.EMAIL_MAX_LENGTH)
                } else newValue
            },
            label = { Text(stringResource(Res.string.account_auth_email_label)) },
            singleLine = true,
            enabled = !uiState.isLoading && uiState.successMessage == null,
            isError = showInvalidEmailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppColors.accent,
                unfocusedBorderColor = AppColors.textPrimary,
                focusedLabelColor = AppColors.accent,
                unfocusedLabelColor = AppColors.textPrimary,
                cursorColor = AppColors.accent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    // Rendered outside the OutlinedTextField (instead of via supportingText)
    // so the error text sits flush with the field's left edge — Material3's
    // default supportingText adds a 16.dp start padding we don't want.
    if (showInvalidEmailError) {
        Text(
            text = stringResource(Res.string.account_auth_invalid_email),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }

    TextButton(
        onClick = {
            if (emailIsValid) {
                hasAttemptedSubmit = false
                onSubmit(trimmedEmail)
            } else {
                hasAttemptedSubmit = true
            }
        },
        // Stays enabled as soon as the user has typed *something* (even invalid):
        // clicking with a malformed address shows the inline error rather than
        // silently freezing. Disabling on empty is intentional — there's nothing
        // to react to until the user has put a character in the field.
        enabled = !uiState.isLoading
            && uiState.successMessage == null
            && trimmedEmail.isNotEmpty(),
        // Right-align below the field so the short "Validate" label hugs the
        // input's trailing edge instead of floating in the middle of the row.
        modifier = Modifier.align(Alignment.End),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = AppColors.accent,
            disabledContentColor = ColorDarkGrayTransp,
        ),
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.height(18.dp).width(18.dp),
                strokeWidth = 2.dp,
                color = AppColors.accent,
            )
        } else {
            Text(stringResource(Res.string.account_auth_send_link))
        }
    }

    val contactEmail = stringResource(Res.string.about_contact_email)
    val serverErrorPrefix = stringResource(Res.string.account_auth_error)
    if (uiState.errorMessage != null) {
        val isOffline = uiState.errorMessage == "magic_link_offline"
        AuthMessageDialog(
            messagePrefix = if (isOffline) OFFLINE_MESSAGE_FR else serverErrorPrefix,
            contactEmail = if (isOffline) null else contactEmail,
            uriHandler = uriHandler,
            onDismiss = onClearError,
            showOhNoHeader = true,
        )
    }
    if (uiState.successMessage != null) {
        AuthMessageDialog(
            messagePrefix = stringResource(Res.string.account_auth_link_sent),
            contactEmail = contactEmail,
            uriHandler = uriHandler,
            onDismiss = onClearSuccess,
        )
    }

}

@Composable
private fun LoggedInContent(
    email: String?,
    subscriptionState: SubscriptionState,
    onLogout: () -> Unit,
    onOpenManageSubscription: (fallbackUrl: String) -> Unit,
) {
    if (!email.isNullOrBlank()) {
        Text(text = email)
        Spacer(modifier = Modifier.height(12.dp))
    }

    // Subscription section. Stripe status is the source of truth:
    // - "active"                                → premium badge + renewal/cancellation date + portal link
    // - "past_due" / "unpaid" / "incomplete"    → payment-failure card + update-card CTA (Stripe Portal)
    // - "canceled"                              → expired card + resubscribe CTA (Stripe Portal)
    // - null / anything else                    → nothing (never subscribed, or unknown/offline state)
    // Managing an existing subscription via Stripe Portal is explicitly allowed by Play
    // Store and Apple; only *selling* through an external link is forbidden.
    val known = subscriptionState as? SubscriptionState.Known
    val manageFallbackUrl = stringResource(Res.string.account_manage_subscription_url)

    when (known?.status) {
        "active" -> {
            val premiumStatusRes: StringResource? = when (known.product) {
                "fly" -> Res.string.account_status_premium_fly
                "fab" -> Res.string.account_status_premium_fab
                else -> null
            }
            if (premiumStatusRes != null) {
                PremiumBadge(label = stringResource(premiumStatusRes))
                Spacer(modifier = Modifier.height(8.dp))

                known.currentPeriodEndMs?.let { ms ->
                    val dateLabel = formatRenewalDate(ms)
                    val text = if (known.cancelAtPeriodEnd) {
                        stringResource(Res.string.account_cancellation_date, dateLabel)
                    } else {
                        stringResource(Res.string.account_renewal_date, dateLabel)
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                val manageLabel = stringResource(Res.string.account_manage_subscription)
                Text(
                    modifier = Modifier.clickable { onOpenManageSubscription(manageFallbackUrl) },
                    text = manageLabel,
                    style = MaterialTheme.typography.textSecondary.copy(
                        color = AppColors.accent,
                        textDecoration = TextDecoration.Underline,
                    ),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        "past_due", "unpaid", "incomplete" -> {
            // CTA reuses account_manage_subscription — Apple/Play forbid external links to
            // *sell* a subscription; managing an existing one via Stripe Portal is allowed.
            SubscriptionAlertBadge(
                title = stringResource(Res.string.account_status_payment_failed_title),
                body = stringResource(Res.string.account_status_payment_failed_body),
                ctaLabel = stringResource(Res.string.account_manage_subscription),
                onCtaClick = { onOpenManageSubscription(manageFallbackUrl) },
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        "canceled" -> {
            SubscriptionAlertBadge(
                title = stringResource(Res.string.account_status_canceled_title),
                body = stringResource(Res.string.account_status_canceled_body),
                ctaLabel = stringResource(Res.string.account_manage_subscription),
                onCtaClick = { onOpenManageSubscription(manageFallbackUrl) },
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        else -> Unit
    }

    // Confirm logout for premium users. Losing premium at logout is a real functional
    // change (creation buttons block, watermark comes back on new documents), so we
    // ask before pulling the rug. Non-premium logout stays a single-click action —
    // asking there would be noise since nothing changes for them.
    val isPremiumEntitlement = subscriptionState.isPremium()
    var showLogoutConfirm by remember { mutableStateOf(false) }

    // No separator between manage subscription and logout — design choice.
    Text(
        modifier = Modifier.clickable {
            if (isPremiumEntitlement) showLogoutConfirm = true else onLogout()
        },
        text = stringResource(Res.string.account_logout),
        style = MaterialTheme.typography.textSecondary.copy(
            color = AppColors.accent,
            textDecoration = TextDecoration.Underline,
        ),
    )

    if (showLogoutConfirm) {
        // TODO(strings): move the FR literals below to composeResources/values/strings.xml
        // on the `translations` branch. Suggested keys:
        //   account_logout_premium_confirm_title  = "Se déconnecter ?"
        //   account_logout_premium_confirm_body   = "Vos fonctions premium seront indisponibles jusqu'à reconnexion. Vos documents restent sur cet appareil."
        //   account_logout_premium_confirm_ok     = "Se déconnecter"
        //   account_logout_premium_confirm_cancel = "Annuler"
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Se déconnecter ?") },
            text = {
                Text(
                    "Vos fonctions premium seront indisponibles jusqu'à reconnexion. Vos documents restent sur cet appareil.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    onLogout()
                }) { Text("Se déconnecter") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun PremiumBadge(label: String) {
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
            text = label,
            color = AppColors.accent,
        )
    }
}

// Card shown when the subscription is in a bad state (past_due, unpaid, incomplete,
// canceled). Same rounded-container language as PremiumBadge, tinted orange to signal
// "action needed". The CTA opens the Stripe Customer Portal so the user can update
// their card or restart their subscription.
@Composable
private fun SubscriptionAlertBadge(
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
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.textSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            modifier = Modifier.clickable { onCtaClick() },
            text = ctaLabel,
            style = MaterialTheme.typography.textSecondary.copy(
                color = AppColors.accent,
                textDecoration = TextDecoration.Underline,
            ),
        )
    }
}

@Composable
private fun CurrencySelector(
    currencyManager: CurrencyManager = koinInject(),
    localeManager: LocaleManager = koinInject(),
) {
    var showPicker by remember { mutableStateOf(false) }
    val currentCode = currencyManager.currentCurrency
    val recent = currencyManager.recentCurrencies

    val uiLanguageCode = when (localeManager.currentLanguage) {
        AppLanguage.SYSTEM -> null
        else -> localeManager.currentLanguage.code
    }

    val displayLabel = remember(currentCode, uiLanguageCode) {
        val name = currencyDisplayName(currentCode, uiLanguageCode)
        val symbol = currencySymbol(currentCode)
        "$currentCode — $name ($symbol)"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = Color.Gray,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable { showPicker = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = displayLabel, color = AppColors.textPrimary)
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AppColors.iconSecondary
        )
    }

    if (showPicker) {
        CurrencyPicker(
            currentCode = currentCode,
            recentCodes = recent,
            onSelect = { code ->
                currencyManager.setCurrency(code)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSelector(
    localeManager: LocaleManager = koinInject()
) {
    var showSheet by remember { mutableStateOf(false) }
    val currentLanguage = localeManager.currentLanguage

    val systemLabel = stringResource(Res.string.about_language_system)
    val frenchLabel = stringResource(Res.string.about_language_french)
    val englishLabel = stringResource(Res.string.about_language_english)
    val germanLabel = stringResource(Res.string.about_language_german)
    val spanishLabel = stringResource(Res.string.about_language_spanish)

    fun getDisplayName(language: AppLanguage): String = when (language) {
        AppLanguage.SYSTEM -> systemLabel
        AppLanguage.FRENCH -> frenchLabel
        AppLanguage.ENGLISH -> englishLabel
        AppLanguage.GERMAN -> germanLabel
        AppLanguage.SPANISH -> spanishLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = Color.Gray,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable { showSheet = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = getDisplayName(currentLanguage),
            color = AppColors.textPrimary
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AppColors.iconSecondary
        )
    }

    if (showSheet) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                AppLanguage.values().forEach { language ->
                    Text(
                        text = getDisplayName(language),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                localeManager.setLanguage(language)
                                showSheet = false
                            }
                            .padding(vertical = 14.dp),
                        fontWeight = if (language == currentLanguage)
                            androidx.compose.ui.text.font.FontWeight.SemiBold
                        else androidx.compose.ui.text.font.FontWeight.Normal,
                    )
                }
            }
        }
    }
}

// "Apparence" section — single row hosting the Mode sombre switch. Mirrors
// the sync-to-master switch pattern used by PaymentMeansMultiSelect
// (textBodyBold label taking the remaining width, Switch scale(0.8f) with
// violet track / white thumb / transparent borders) so this new toggle
// doesn't invent a style.
/**
 * Mon Compte > Sauvegarde section — row-based layout.
 *
 * A single composable renders three visual states gated on
 * (isPremium, backupState.isActive):
 *
 *  - Non-premium / Premium + module OFF: one "Dossier" row for the
 *    PDF+manual-export location, a status line with alert colouring,
 *    a side-by-side [Sauvegarder] [Restaurer] action row, and a
 *    tappable premium teaser that navigates to the gStore module.
 *  - Premium + module ON: same shell; the Dossier row splits into two
 *    lines when the PDF folder and the auto-backup folder don't match
 *    (so the user sees both); the status line reads the auto-backup
 *    last-run; the primary CTA becomes "Sauvegarder maintenant";
 *    teaser is hidden.
 *
 * The 30-day alert threshold flips the status line amber when either
 * no backup has ever been made or the last one is too old — the user
 * doesn't have to read a paragraph to know they're at risk.
 */
@Composable
private fun ColumnScope.BackupSection(
    isPremium: Boolean,
    navController: NavController,
    onExportDatabase: () -> ExportResult,
    onRestoreDatabase: () -> Unit,
    onPickedExport: (String) -> Unit,
    onExportFailed: (String) -> Unit,
) {
    val backupController: BackupController = koinInject()
    val backupState by backupController.state.collectAsState()
    val pdfController: PdfFolderController = koinInject()
    val pdfState by pdfController.state.collectAsState()

    val isAutoActive = isPremium && backupState.isActive
    val backupFolderName = backupState.folderDisplayName
    // Resolve the Koin-bound FR default ("Téléchargements") to the localized
    // string at render time when no custom folder is picked; otherwise the
    // state's display name (built from the SAF URI by resolveDisplayName)
    // already carries the right label.
    val pdfDisplayName = if (pdfState.isCustom) {
        pdfState.displayName
    } else {
        stringResource(Res.string.account_backup_pdf_folder_default)
    }

    CollapsibleSection(title = stringResource(Res.string.about_title_backup)) {
        // Folder row(s): unified when the PDF folder is the same as the
        // auto-backup folder (or auto isn't active), two rows when the
        // user split them.
        val foldersMatch = backupFolderName != null &&
            pdfState.isCustom &&
            pdfState.displayName == backupFolderName
        if (isAutoActive && !foldersMatch && backupFolderName != null) {
            FolderRow(
                label = stringResource(Res.string.account_backup_row_subtitle_pdf),
                folderDisplay = pdfDisplayName,
                onClick = { pdfController.requestChangeFolder() },
            )
            FolderRow(
                label = stringResource(Res.string.account_backup_row_subtitle_backup),
                folderDisplay = backupFolderName,
                onClick = { backupController.requestChangeFolder() },
            )
        } else {
            FolderRow(
                label = stringResource(Res.string.account_backup_row_folder_label),
                folderDisplay = pdfDisplayName,
                subtitle = stringResource(Res.string.account_backup_row_subtitle_unified),
                onClick = { pdfController.requestChangeFolder() },
            )
        }

        Spacer(Modifier.height(12.dp))

        BackupStatusLine(state = backupState, isAutoActive = isAutoActive)
        if (!isAutoActive) {
            Text(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                text = stringResource(Res.string.account_backup_data_inactive_body),
                style = MaterialTheme.typography.textBodySmall.copy(color = AppColors.textSecondary),
                textAlign = TextAlign.Start,
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    if (isAutoActive) {
                        backupController.requestBackupNow()
                    } else {
                        when (val result = onExportDatabase()) {
                            is ExportResult.Success -> {
                                backupController.markManualExport()
                                onPickedExport(result.filePath)
                            }
                            is ExportResult.Error -> onExportFailed(result.message)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.buttonActive,
                    contentColor = AppColors.textOnAccent,
                ),
            ) {
                Text(stringResource(
                    if (isAutoActive) Res.string.account_backup_cta_save_now
                    else Res.string.account_backup_cta_save
                ))
            }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onRestoreDatabase) {
                Text(
                    text = stringResource(Res.string.account_backup_cta_restore),
                    color = AppColors.accent,
                )
            }
        }

        if (!isAutoActive) {
            Spacer(Modifier.height(16.dp))
            // Premium teaser routes INTO the app (gStore module) rather
            // than an external URL: Play Store policy forbids linking to
            // external subscription acquisition flows.
            Text(
                text = stringResource(Res.string.account_backup_premium_teaser),
                color = AppColors.accent,
                style = MaterialTheme.typography.textBodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { navController.navigate(Screen.GStore.name) }
                    .padding(vertical = 6.dp),
            )
        }
    }
}

/**
 * List row with a label on the left, a folder arborescence on the right,
 * and a trailing chevron. Tapping anywhere on the row opens the matching
 * folder picker (PDF or backup — caller passes the right [onClick]).
 */
@Composable
private fun FolderRow(
    label: String,
    folderDisplay: String,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.textBody,
            )
            Text(
                text = folderDisplay,
                style = MaterialTheme.typography.textBody.copy(color = AppColors.textSecondary),
            )
            Text(
                text = " ›",
                color = AppColors.textSecondary,
                style = MaterialTheme.typography.textBody,
            )
        }
        if (subtitle != null) {
            Text(
                modifier = Modifier.padding(top = 2.dp),
                text = subtitle,
                style = MaterialTheme.typography.textBodySmall.copy(color = AppColors.textSecondary),
            )
        }
    }
}

/**
 * Single-line status: "Dernière sauvegarde : il y a 3 h ✓" in neutral
 * grey when a save happened within the alert window, "Dernière
 * sauvegarde : jamais ⚠" (or the age for a stale run) in warning amber
 * otherwise. Uses the max of auto + manual timestamps so non-premium
 * users who just hit Sauvegarder see their action acknowledged.
 */
@Composable
private fun BackupStatusLine(state: com.a4a.g8invoicing.backup.BackupState, isAutoActive: Boolean) {
    val lastEffective = listOfNotNull(
        state.lastRunEpochMs.takeIf { it != null && it > 0 },
        state.lastManualExportEpochMs.takeIf { it != null && it > 0 },
    ).maxOrNull()
    val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
    val ageMs = lastEffective?.let { now - it }
    val hasHardError = isAutoActive && state.lastError != null
    val isAlert = hasHardError || ageMs == null || ageMs > ALERT_THRESHOLD_MS
    val color = if (isAlert) ColorOrangeAmber else AppColors.textSecondary
    val icon = if (isAlert) "⚠" else "✓"
    val whenPart = ageMs?.let { formatRelativeAge(it) }
        ?: stringResource(Res.string.account_backup_status_never)
    Text(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.account_backup_status_last, "$whenPart $icon"),
        style = MaterialTheme.typography.textBody.copy(color = color),
        textAlign = TextAlign.Start,
    )
}

// Alert threshold for the status line: 30 days without any successful
// save (auto or manual) flips the row amber. 30d matches a conservative
// "worst you'd lose a month's work" heuristic — tight enough to prompt
// action, loose enough to not cry wolf on casual users.
private const val ALERT_THRESHOLD_MS: Long = 30L * 24L * 60L * 60L * 1000L

@Composable
private fun formatRelativeAge(ageMs: Long): String {
    val minutes = ageMs / 60_000
    val hours = ageMs / 3_600_000
    val days = ageMs / 86_400_000
    return when {
        minutes < 1 -> stringResource(Res.string.account_backup_auto_ago_just_now)
        hours < 1 -> stringResource(Res.string.account_backup_auto_ago_minutes, minutes.toInt())
        days < 1 -> stringResource(Res.string.account_backup_auto_ago_hours, hours.toInt())
        else -> stringResource(Res.string.account_backup_auto_ago_days, days.toInt())
    }
}

private fun formatBackupTimestamp(epochMs: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val day = local.dayOfMonth.toString().padStart(2, '0')
    val month = local.monthNumber.toString().padStart(2, '0')
    val hour = local.hour.toString().padStart(2, '0')
    val min = local.minute.toString().padStart(2, '0')
    return "$day/$month/${local.year} $hour:$min"
}

@Composable
private fun AppearanceSection(
    isDarkMode: Boolean,
    onSetDarkMode: (Boolean) -> Unit,
) {
    // Row starts flush with the top of the CollapsibleSection's content —
    // same rhythm as the Backup section, where the intro Text sits directly
    // under the 12dp Spacer that CollapsibleSection already provides.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.account_dark_mode_switch),
            style = MaterialTheme.typography.textBody,
            modifier = Modifier
                .weight(1f)
                .padding(end = 15.dp),
        )
        Switch(
            checked = isDarkMode,
            onCheckedChange = onSetDarkMode,
            modifier = Modifier.scale(0.8f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppColors.switchCheckedTrack,
                checkedBorderColor = Color.Transparent,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

private fun formatRenewalDate(epochMs: Long): String {
    val date = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
    val day = date.dayOfMonth.toString().padStart(2, '0')
    val month = date.monthNumber.toString().padStart(2, '0')
    return "$day/$month/${date.year}"
}

@Composable
private fun MyCompaniesSection(
    navController: NavController,
    listViewModel: ClientOrIssuerListViewModel = koinViewModel(),
    modulesRepo: ActivatedModulesRepository = koinInject(),
) {
    val issuersUiState by listViewModel.issuersUiState.collectAsState()
    val issuers = issuersUiState.clientsOrIssuerList.orEmpty()
    val activated by modulesRepo.state.collectAsState()
    val multiEntrepriseOn = ActivatedModulesRepository.MODULE_MULTI_ENTREPRISE in activated

    val lastIndex = issuers.lastIndex
    val showAddRow = multiEntrepriseOn
    issuers.forEachIndexed { index, issuer ->
        val isLast = index == lastIndex && !showAddRow
        SettingsRow(
            label = issuer.name.text.ifEmpty { "—" },
            showDivider = !isLast,
            onClick = {
                navController.navigate(
                    Screen.ClientAddEdit.name + "?itemId=${issuer.id}&type=issuer"
                )
            },
        )
    }
    if (showAddRow) {
        SettingsRow(
            label = stringResource(Res.string.account_add_company),
            showDivider = false,
            onClick = {
                navController.navigate(Screen.ClientAddEdit.name + "?type=issuer")
            },
        )
    }

}

@Composable
private fun IssuerListRow(
    issuer: ClientOrIssuerState,
    showDelete: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(AppColors.surfaceMuted)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1F)) {
            Text(
                text = issuer.name.text + (issuer.firstName?.let { " " + it.text } ?: ""),
                style = MaterialTheme.typography.textBodySmall.copy(fontWeight = FontWeight.SemiBold),
            )
            // "Éditer" affordance mirrors the picker's edit hint (same textCaption
            // size, underline) — but black instead of the picker's violet since
            // this block sits on a grey background where violet washes out.
            // Tapping it fires the same onClick as the row body, so it's purely
            // a discoverability nudge (the whole surface is already tappable).
            Text(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable(onClick = onClick),
                text = stringResource(Res.string.document_bottom_sheet_picker_edit_link),
                style = MaterialTheme.typography.textCaption.copy(
                    color = AppColors.textPrimary,
                    textDecoration = TextDecoration.Underline,
                ),
            )
        }
        if (showDelete) {
            Icon(
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onDelete),
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun LegalLinksFooter(uriHandler: androidx.compose.ui.platform.UriHandler) {
    val termsUrl = stringResource(Res.string.about_terms_of_service_url_1)
    val privacyUrl = stringResource(Res.string.about_terms_of_service_url_2)
    val termsLabel = stringResource(Res.string.account_legal_terms_label)
    val privacyLabel = stringResource(Res.string.account_legal_privacy_label)
    // Template like "Lire les %1$s et la %2$s" (FR) or "%1$s und %2$s lesen" (DE).
    // We walk the placeholders in appearance order to preserve grammar per locale.
    val template = stringResource(Res.string.account_legal_line)
    // Capture AppColors.textSecondary in a local because buildAnnotatedString's
    // lambda is not @Composable — the token getter can only be read from a
    // composable context, so we resolve it here and pass the plain Color in.
    val neutralInkColor = AppColors.textSecondary

    val annotated = buildAnnotatedString {
        var cursor = 0
        while (cursor < template.length) {
            val nextTerms = template.indexOf("%1\$s", cursor)
            val nextPrivacy = template.indexOf("%2\$s", cursor)
            val next = listOf(nextTerms, nextPrivacy).filter { it >= 0 }.minOrNull() ?: -1
            if (next < 0) {
                withStyle(SpanStyle(color = neutralInkColor)) {
                    append(template.substring(cursor))
                }
                break
            }
            if (next > cursor) {
                withStyle(SpanStyle(color = neutralInkColor)) {
                    append(template.substring(cursor, next))
                }
            }
            if (next == nextTerms) {
                pushStringAnnotation(tag = "terms", annotation = termsUrl)
                withStyle(SpanStyle(color = AppColors.accent, fontWeight = FontWeight.SemiBold)) {
                    append(termsLabel)
                }
                pop()
            } else {
                pushStringAnnotation(tag = "policy", annotation = privacyUrl)
                withStyle(SpanStyle(color = AppColors.accent, fontWeight = FontWeight.SemiBold)) {
                    append(privacyLabel)
                }
                pop()
            }
            cursor = next + 4 // length of "%1$s" or "%2$s"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        ClickableText(
            text = annotated,
            style = MaterialTheme.typography.textSecondary.copy(textAlign = TextAlign.Start),
            onClick = { offset ->
                annotated.getStringAnnotations(tag = "terms", start = offset, end = offset)
                    .firstOrNull()?.let { uriHandler.openUri(it.item) }
                annotated.getStringAnnotations(tag = "policy", start = offset, end = offset)
                    .firstOrNull()?.let { uriHandler.openUri(it.item) }
            },
        )
    }
}
