package com.a4a.g8invoicing.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.appbar_invoices
import com.a4a.g8invoicing.shared.resources.appbar_tag_cancelled
import com.a4a.g8invoicing.shared.resources.appbar_tag_draft
import com.a4a.g8invoicing.shared.resources.appbar_tag_late
import com.a4a.g8invoicing.shared.resources.appbar_tag_paid
import com.a4a.g8invoicing.shared.resources.appbar_tag_reminded
import com.a4a.g8invoicing.shared.resources.appbar_tag_sent
import com.a4a.g8invoicing.shared.resources.invoice_advice_bottom_menu
import com.a4a.g8invoicing.shared.resources.invoice_advice_bottom_menu1
import com.a4a.g8invoicing.shared.resources.invoice_advice_bottom_menu2
import com.a4a.g8invoicing.shared.resources.invoice_advice_legal_1
import com.a4a.g8invoicing.shared.resources.invoice_advice_legal_2
import com.a4a.g8invoicing.shared.resources.invoice_advice_legal_help
import com.a4a.g8invoicing.ui.navigation.Category
import com.a4a.g8invoicing.ui.navigation.DocumentTag
import com.a4a.g8invoicing.ui.navigation.TagFilterOption
import com.a4a.g8invoicing.ui.navigation.TopBar
import com.a4a.g8invoicing.ui.theme.ColorCancelled
import com.a4a.g8invoicing.ui.theme.ColorGreenPaid
import com.a4a.g8invoicing.ui.theme.ColorGreyDraft
import com.a4a.g8invoicing.ui.theme.ColorRedLate
import com.a4a.g8invoicing.ui.theme.ColorReminded
import com.a4a.g8invoicing.ui.theme.ColorSent
import com.a4a.g8invoicing.ui.navigation.actionNew
import com.a4a.g8invoicing.ui.navigation.actionDelete
import com.a4a.g8invoicing.ui.navigation.actionDuplicate
import com.a4a.g8invoicing.ui.navigation.actionUnselectAll
import com.a4a.g8invoicing.ui.screens.shared.ScaffoldWithDimmedOverlay
import com.a4a.g8invoicing.ui.screens.shared.filterByQuery
import com.a4a.g8invoicing.shared.resources.corrected_invoice_created_button
import com.a4a.g8invoicing.shared.resources.corrected_invoice_created_title
import com.a4a.g8invoicing.shared.resources.credit_note_created_button
import com.a4a.g8invoicing.shared.resources.credit_note_created_title
import com.a4a.g8invoicing.ui.shared.AlertDialogDeleteDocument
import com.a4a.g8invoicing.ui.shared.AlertDialogInvoiceCreated
import com.a4a.g8invoicing.ui.shared.GeneralBottomBar
import com.a4a.g8invoicing.ui.shared.PdfCompanionDeletionPrompt
import com.a4a.g8invoicing.ui.shared.PendingPdfDeletion
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.OnboardingDialog
import com.a4a.g8invoicing.ui.shared.resolvePdfDeletion
import com.a4a.g8invoicing.ui.shared.WhatsNewDialog
import com.a4a.g8invoicing.ui.shared.animations.BatOpenMouth
import com.a4a.g8invoicing.ui.shared.animations.BatSmilingEyes
import com.a4a.g8invoicing.shared.resources.invoice_empty_cta
import com.a4a.g8invoicing.ui.shared.animations.LottieMascotHalo
import com.a4a.g8invoicing.ui.states.InvoiceState
import com.a4a.g8invoicing.ui.states.InvoicesUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun InvoiceList(
    navController: NavController,
    documentsUiState: InvoicesUiState,
    onClickDelete: (List<InvoiceState>) -> Unit,
    onClickDuplicate: (List<InvoiceState>) -> Unit,
    onClickCreateCreditNote: (List<InvoiceState>) -> Unit,
    onClickCreateCorrectedInvoice: (List<InvoiceState>) -> Unit,
    onClickViewCreatedCreditNote: (Long) -> Unit = {},
    onDismissCreditNoteCreatedDialog: () -> Unit = {},
    onClickViewCreatedCorrectedInvoice: (Long) -> Unit = {},
    onDismissCorrectedInvoiceCreatedDialog: () -> Unit = {},
    onClickTag: (List<InvoiceState>, DocumentTag) -> Unit,
    onClickLock: (List<InvoiceState>) -> Unit,
    onClickNew: () -> Unit,
    onClickCategory: (Category) -> Unit,
    onClickListItem: (Int) -> Unit,
    onClickBack: () -> Unit,
    onSendReminder: (InvoiceState) -> Unit,
    // Callbacks for platform-specific back handling
    isCategoriesMenuOpen: Boolean = false,
    onCategoriesMenuOpenChange: (Boolean) -> Unit = {},
    // What's New Dialog
    showWhatsNewDialog: Boolean = false,
    appVersion: String = "",
    onDismissWhatsNew: () -> Unit = {},
    // 1.8 Onboarding wizard
    showOnboardingDialog: Boolean = false,
    onDismissOnboarding: () -> Unit = {},
    // Database backup CTA offered inside the wizard's Factur-X intro step —
    // same handlers as Account → Sauvegarde.
    onExportDatabase: () -> ExportResult = { ExportResult.Error("Not available on this platform") },
    onSendDatabaseByEmail: (String) -> Unit = {},
    showCategoryButton: Boolean = true,
    showBottomBar: Boolean = true, // False on desktop - actions go to top bar
) {
    // Main list to handle actions with selected items
    val selectedItems = remember { mutableStateListOf<InvoiceState>() }
    // Will recompose the BottomBar (only) when an item is selected, or when all items are unselected
    val selectedMode = remember { mutableStateOf(false) }
    // Pending companion-PDF deletion secondary modal — see #52.
    var pendingPdfDelete by remember { mutableStateOf<PendingPdfDeletion<InvoiceState>?>(null) }
    val pdfDeletionScope = rememberCoroutineScope()

    // Search state — lives at the screen level so the query survives item
    // taps + list recompositions but resets when leaving the tab.
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }

    // Status filter — saveable ordinal so the pick survives detail-screen
    // round-trips (NavBackStackEntry stays alive). Resolves back to the
    // DocumentTag enum on read.
    var selectedTagFilterOrdinal by rememberSaveable { mutableStateOf<Int?>(null) }
    val selectedTagFilter: DocumentTag? = selectedTagFilterOrdinal
        ?.let { DocumentTag.entries.getOrNull(it) }
    // Localized labels + status dot colours for the invoice tag filter.
    // Hoisted into the composition so stringResource calls stay valid.
    val tagFilterOptions = listOf(
        TagFilterOption(DocumentTag.DRAFT, stringResource(Res.string.appbar_tag_draft), ColorGreyDraft),
        TagFilterOption(DocumentTag.SENT, stringResource(Res.string.appbar_tag_sent), ColorSent),
        TagFilterOption(DocumentTag.PAID, stringResource(Res.string.appbar_tag_paid), ColorGreenPaid),
        TagFilterOption(DocumentTag.LATE, stringResource(Res.string.appbar_tag_late), ColorRedLate),
        TagFilterOption(DocumentTag.REMINDED, stringResource(Res.string.appbar_tag_reminded), ColorReminded),
        TagFilterOption(DocumentTag.CANCELLED, stringResource(Res.string.appbar_tag_cancelled), ColorCancelled),
    )

    // Alert dialogs
    val openDeleteAlertDialog = remember { mutableStateOf(false) }

    // Add background when bottom menu expanded
    val isDimActive = remember { mutableStateOf(false) }

    // What's New dialog
    if (showWhatsNewDialog) {
        WhatsNewDialog(
            appVersion = appVersion,
            onDismiss = onDismissWhatsNew
        )
    }

    // 1.8 Onboarding wizard. Takes over the whole screen, non-dismissable.
    // Only completes via the ThankYou step's "Terminer" — which triggers the
    // ViewModel commit that persists per-issuer answers + bulk product type,
    // then calls onDismissOnboarding to mark it seen.
    if (showOnboardingDialog) {
        OnboardingDialog(
            onDismiss = onDismissOnboarding,
            onExportDatabase = onExportDatabase,
            onSendDatabaseByEmail = onSendDatabaseByEmail,
        )
    }

    // System back closes the search bar first if it's open.
    PlatformBackHandler(enabled = searchExpanded) {
        searchQuery = TextFieldValue("")
        searchExpanded = false
    }

    // When items are selected, intercept system back to clear the selection
    // first instead of falling through to navigation (which on the start
    // destination is a no-op and just flashes a ripple).
    PlatformBackHandler(enabled = selectedItems.isNotEmpty()) {
        resetSelectedItems(selectedItems, selectedMode)
    }

    // Top bar actions for desktop (when bottom bar is hidden)
    val topBarActions = if (!showBottomBar) {
        if (selectedItems.isEmpty()) {
            arrayOf(actionNew(onClickNew))
        } else {
            arrayOf(
                actionUnselectAll { resetSelectedItems(selectedItems, selectedMode) },
                actionDuplicate {
                    onClickDuplicate(selectedItems.toList())
                    resetSelectedItems(selectedItems, selectedMode)
                },
                actionDelete {
                    isDimActive.value = true
                    openDeleteAlertDialog.value = true
                }
            )
        }
    } else null

    ScaffoldWithDimmedOverlay(
        isDimmed = isDimActive.value,
        onDismissDim = { isDimActive.value = false },
        topBar = {
            TopBar(
                title = stringResource(Res.string.appbar_invoices),
                navController = navController,
                onClickBackArrow = {
                    if (selectedItems.isNotEmpty()) {
                        resetSelectedItems(selectedItems, selectedMode)
                    } else {
                        onClickBack()
                    }
                },
                isCancelCtaDisplayed = false,
                appBarActions = topBarActions,
                searchEnabled = selectedItems.isEmpty(),
                searchExpanded = searchExpanded,
                searchQuery = searchQuery,
                onSearchToggle = { searchExpanded = !searchExpanded },
                onSearchQueryChange = { searchQuery = it },
                tagFilterEnabled = selectedItems.isEmpty(),
                tagFilterOptions = tagFilterOptions,
                selectedTagFilter = selectedTagFilter,
                onTagFilterChange = { picked -> selectedTagFilterOrdinal = picked?.ordinal },
            )
        },
        bottomBar = {
            if (showBottomBar) {
                GeneralBottomBar(
                    navController = navController,
                    numberOfItemsSelected = selectedItems.size,
                    onClickDelete = {
                        isDimActive.value = !isDimActive.value
                        openDeleteAlertDialog.value = true
                    },
                    onClickCreateCreditNote = {
                        onClickCreateCreditNote(selectedItems.toList())
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickCreateCorrectedInvoice = {
                        onClickCreateCorrectedInvoice(selectedItems.toList())
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickDuplicate = {
                        onClickDuplicate(selectedItems.toList())
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickUnselectAll = {
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickTag = {
                        onClickTag(selectedItems.toList(), it)
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickLock = {
                        onClickLock(selectedItems.toList())
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickSendReminder = {
                        val document = selectedItems.first()
                        onSendReminder(document)
                        resetSelectedItems(selectedItems, selectedMode)
                    },
                    onClickNew = { onClickNew() },
                    onClickCategory = onClickCategory,
                    isInvoice = true,
                    onChangeBackground = {
                        isDimActive.value = !isDimActive.value
                    },
                    isCategoriesMenuOpen = isCategoriesMenuOpen,
                    onCategoriesMenuOpenChange = onCategoriesMenuOpenChange,
                    showCategoryButton = showCategoryButton
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                val filteredDocuments = remember(
                    documentsUiState.documentStates, searchQuery.text, selectedTagFilter,
                ) {
                    documentsUiState.documentStates
                        .filterByQuery(searchQuery.text)
                        .let { list ->
                            val tag = selectedTagFilter ?: return@let list
                            list.filter { it.documentTag == tag }
                        }
                }
                val hasActiveQuery = searchQuery.text.isNotBlank()

                // Délai pour éviter le flash de l'animation pendant le chargement
                var showEmptyState by remember { mutableStateOf(false) }
                LaunchedEffect(documentsUiState.documentStates.isEmpty()) {
                    if (documentsUiState.documentStates.isEmpty()) {
                        kotlinx.coroutines.delay(300)
                        showEmptyState = true
                    } else {
                        showEmptyState = false
                    }
                }

                if (documentsUiState.documentStates.isEmpty() && showEmptyState) {
                    EmptyListMascot(
                        buttonLabel = stringResource(Res.string.invoice_empty_cta),
                        onCreate = onClickNew,
                    )
                } else if (documentsUiState.documentStates.isNotEmpty()) {
                    Column {
                        DocumentListContent(
                            documents = filteredDocuments,
                            onItemClick = onClickListItem,
                            addDocumentToSelectedList = {
                                selectedItems.add(it as InvoiceState)
                                selectedMode.value = true
                            },
                            removeDocumentFromSelectedList = {
                                selectedItems.remove(it as InvoiceState)
                                if (selectedItems.isEmpty()) {
                                    selectedMode.value = false
                                }
                            },
                            selectedIds = selectedItems.mapNotNull { it.documentId }.toSet()
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        // Hide the discover-menu hint while the user is searching —
                        // the list can naturally shrink to 1 result and the hint
                        // would be irrelevant noise.
                        if (documentsUiState.documentStates.size == 1 && !hasActiveQuery)
                            DisplayBatHelperMenuAdvice()
                    }
                }
            }
        }

        if (openDeleteAlertDialog.value) {
            AlertDialogDeleteDocument(
                onDismissRequest = {
                    openDeleteAlertDialog.value = false
                    isDimActive.value = !isDimActive.value
                },
                onConfirmation = {
                    openDeleteAlertDialog.value = false
                    val docs = selectedItems.toList()
                    pdfDeletionScope.launch {
                        val pdfPrompt = resolvePdfDeletion(docs)
                        if (pdfPrompt != null) {
                            pendingPdfDelete = pdfPrompt
                        } else {
                            onClickDelete(docs)
                            selectedItems.clear()
                            selectedMode.value = false
                            isDimActive.value = !isDimActive.value
                        }
                    }
                },
                isInvoice = true
            )
        }

        PdfCompanionDeletionPrompt(pendingPdfDelete) { docs, _ ->
            onClickDelete(docs)
            selectedItems.clear()
            selectedMode.value = false
            isDimActive.value = !isDimActive.value
            pendingPdfDelete = null
        }

        // "Just-created" popups after converting to a credit note or a
        // corrected invoice. Same pattern as BL → invoice on DeliveryNoteList.
        documentsUiState.createdCreditNoteId?.let { creditNoteId ->
            AlertDialogInvoiceCreated(
                onDismissRequest = { onDismissCreditNoteCreatedDialog() },
                onConfirmation = {
                    onDismissCreditNoteCreatedDialog()
                    onClickViewCreatedCreditNote(creditNoteId)
                },
                titleText = stringResource(Res.string.credit_note_created_title),
                buttonText = stringResource(Res.string.credit_note_created_button),
            )
        }
        documentsUiState.createdCorrectedInvoiceId?.let { correctedInvoiceId ->
            AlertDialogInvoiceCreated(
                onDismissRequest = { onDismissCorrectedInvoiceCreatedDialog() },
                onConfirmation = {
                    onDismissCorrectedInvoiceCreatedDialog()
                    onClickViewCreatedCorrectedInvoice(correctedInvoiceId)
                },
                titleText = stringResource(Res.string.corrected_invoice_created_title),
                buttonText = stringResource(Res.string.corrected_invoice_created_button),
            )
        }
    }
}


@Composable
private fun DisplayBatHelperWelcome() {
    // Advice bubble on the empty invoice tab. Cycles 0 → 1 → 2 → 0 on
    // every tap: "Clique sur moi …!" → actionable hint #1 → hint #2.
    var visibleText by remember { mutableIntStateOf(0) }
    val numberOfIterations = remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp)
            .padding(
                top = 20.dp,
                start = 40.dp,
                end = 40.dp,
                bottom = 20.dp
            )
            .fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LottieMascotHalo(
            modifier = Modifier
                .size(320.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    visibleText = if (visibleText < 2) visibleText + 1 else 0
                    numberOfIterations.intValue += 1
                }
        ) {
            BatSmilingEyes(
                modifier = Modifier
                    .width(110.dp)
                    .height(110.dp),
                iterations = numberOfIterations.intValue
            )
        }

        // Symmetric 600 ms fade for every transition (0 → 1, 1 → 2, 2 → 0).
        // fillMaxWidth on the Crossfade + inner Text pins the string to the
        // centre column so length variation between advice #0/#1/#2 doesn't
        // shift the block horizontally during the fade.
        Crossfade(
            targetState = visibleText,
            animationSpec = tween(durationMillis = 600),
            label = "invoiceAdviceText",
            modifier = Modifier.fillMaxWidth(),
        ) { state ->
            val text = when (state) {
                0 -> stringResource(Res.string.invoice_advice_legal_help)
                1 -> stringResource(Res.string.invoice_advice_legal_1)
                2 -> stringResource(Res.string.invoice_advice_legal_2)
                else -> ""
            }
            Text(
                text = text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DisplayBatHelperMenuAdvice() {
    var visibleText by remember { mutableIntStateOf(0) }
    val numberOfIterations = remember { mutableIntStateOf(2) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp)
            .padding(
                top = 20.dp,
                start = 40.dp,
                end = 40.dp,
                bottom = 20.dp
            )
            .fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LottieMascotHalo(
            modifier = Modifier
                .size(180.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    if (visibleText < 3) {
                        visibleText += 1
                    } else visibleText = 0
                    numberOfIterations.intValue += 1
                }
        ) {
            BatOpenMouth(
                modifier = Modifier
                    .width(100.dp)
                    .height(45.dp),
                iterations = numberOfIterations.intValue
            )
        }

        Spacer(modifier = Modifier.height(30.dp))

        AnimatedVisibility(
            visible = visibleText == 1,
            enter = fadeIn(tween(1000)),
            exit = fadeOut(tween(100)),
        ) {
            Text(
                text = stringResource(Res.string.invoice_advice_bottom_menu),
                textAlign = TextAlign.Center
            )
        }

        AnimatedVisibility(
            visible = visibleText == 2,
            enter = fadeIn(tween(1000)),
            exit = fadeOut(tween(100)),
        ) {
            Text(
                text = stringResource(Res.string.invoice_advice_bottom_menu1),
                textAlign = TextAlign.Center
            )
        }


        AnimatedVisibility(
            visible = visibleText == 3,
            enter = fadeIn(
                tween(
                    2000,
                    delayMillis = 100,
                    easing = LinearOutSlowInEasing
                )
            ),
            exit = fadeOut(tween(100)),
        ) {
            Text(
                text = stringResource(Res.string.invoice_advice_bottom_menu2),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun resetSelectedItems(
    selectedItems: MutableList<InvoiceState>,
    selectedMode: MutableState<Boolean>,
) {
    selectedItems.clear()
    selectedMode.value = false
}

