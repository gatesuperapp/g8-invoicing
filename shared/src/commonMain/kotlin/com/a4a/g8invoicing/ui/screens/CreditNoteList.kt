package com.a4a.g8invoicing.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.navigation.NavController
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.appbar_credit_notes
import com.a4a.g8invoicing.shared.resources.credit_note_empty_cta
import com.a4a.g8invoicing.ui.navigation.Category
import com.a4a.g8invoicing.ui.navigation.DocumentTag
import com.a4a.g8invoicing.ui.navigation.TopBar
import com.a4a.g8invoicing.ui.screens.shared.ScaffoldWithDimmedOverlay
import com.a4a.g8invoicing.ui.screens.shared.filterByQuery
import com.a4a.g8invoicing.ui.shared.AlertDialogDeleteDocument
import com.a4a.g8invoicing.ui.shared.GeneralBottomBar
import com.a4a.g8invoicing.ui.shared.PdfCompanionDeletionPrompt
import com.a4a.g8invoicing.ui.shared.PendingPdfDeletion
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.resolvePdfDeletion
import com.a4a.g8invoicing.ui.states.CreditNoteState
import com.a4a.g8invoicing.ui.states.CreditNotesUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun CreditNoteList(
    navController: NavController,
    documentsUiState: CreditNotesUiState,
    onClickDelete: (List<CreditNoteState>) -> Unit,
    onClickDuplicate: (List<CreditNoteState>) -> Unit,
    onClickTag: (List<CreditNoteState>, DocumentTag) -> Unit,
    onClickNew: () -> Unit,
    onClickCategory: (Category) -> Unit,
    onClickListItem: (Int) -> Unit,
    onClickBack: () -> Unit,
    // Callbacks for platform-specific back handling
    isCategoriesMenuOpen: Boolean = false,
    onCategoriesMenuOpenChange: (Boolean) -> Unit = {},
    showCategoryButton: Boolean = true,
) {
    // Main list to handle actions with selected items
    val selectedItems = remember { mutableStateListOf<CreditNoteState>() }

    // Will recompose the BottomBar (only) when an item is selected, or when all items are unselected
    val selectedMode = remember { mutableStateOf(false) }

    // Alert dialogs
    val openAlertDialog = remember { mutableStateOf(false) }
    val checkIfAutoSaveDialogMustBeOpened = remember { mutableStateOf(false) }
    // Pending companion-PDF deletion secondary modal — see #52.
    var pendingPdfDelete by remember { mutableStateOf<PendingPdfDeletion<CreditNoteState>?>(null) }
    val pdfDeletionScope = rememberCoroutineScope()

    // Add background when bottom menu expanded
    val isDimActive = remember { mutableStateOf(false) }

    // Search state — lives at the screen level so the query survives item
    // taps + list recompositions but resets when leaving the tab.
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }

    // System back closes the search bar first if it's open.
    PlatformBackHandler(enabled = searchExpanded) {
        searchQuery = TextFieldValue("")
        searchExpanded = false
    }

    // System back clears selection before navigating.
    PlatformBackHandler(enabled = selectedItems.isNotEmpty()) {
        resetSelectedItems(selectedItems, selectedMode)
    }

    ScaffoldWithDimmedOverlay(
        isDimmed = isDimActive.value,
        onDismissDim = { isDimActive.value = false },
        topBar = {
            TopBar(
                title = stringResource(Res.string.appbar_credit_notes),
                navController = navController,
                onClickBackArrow = {
                    if (selectedItems.isNotEmpty()) {
                        resetSelectedItems(selectedItems, selectedMode)
                    } else {
                        onClickBack()
                    }
                },
                isCancelCtaDisplayed = false,
                searchEnabled = selectedItems.isEmpty(),
                searchExpanded = searchExpanded,
                searchQuery = searchQuery,
                onSearchToggle = { searchExpanded = !searchExpanded },
                onSearchQueryChange = { searchQuery = it },
            )
        },
        bottomBar = {
            GeneralBottomBar(
                navController = navController,
                numberOfItemsSelected = selectedItems.size,
                onClickDelete = {
                    isDimActive.value = !isDimActive.value
                    openAlertDialog.value = true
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
                onClickNew = { onClickNew() },
                onClickCategory = onClickCategory,
                onChangeBackground = {
                    isDimActive.value = !isDimActive.value
                },
                isCategoriesMenuOpen = isCategoriesMenuOpen,
                onCategoriesMenuOpenChange = onCategoriesMenuOpenChange,
                showCategoryButton = showCategoryButton
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(
                    padding
                )
                .fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                val filteredDocuments = remember(documentsUiState.documentStates, searchQuery.text) {
                    documentsUiState.documentStates.filterByQuery(searchQuery.text)
                }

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
                        buttonLabel = stringResource(Res.string.credit_note_empty_cta),
                        onCreate = onClickNew,
                    )
                } else if (documentsUiState.documentStates.isNotEmpty()) {
                    // No need to have pull to refresh because it's a flow,
                    // thus the list is updated when anything changes in db
                    DocumentListContent(
                        documents = filteredDocuments,
                        onItemClick = onClickListItem,
                        addDocumentToSelectedList = {
                            selectedItems.add(it as CreditNoteState)
                            selectedMode.value = true
                        },
                        removeDocumentFromSelectedList = {
                            selectedItems.remove(it as CreditNoteState)
                            if (selectedItems.isEmpty()) {
                                selectedMode.value = false
                            }
                        },
                        selectedIds = selectedItems.mapNotNull { it.documentId }.toSet(),
                        // Credit notes ship no gStore tagging module and no
                        // draft/sent workflow — every row shows the neutral
                        // undefined pill (white + grey border) with no status
                        // label under the price. Matches the "module off"
                        // treatment used by Quote / DeliveryNote.
                        tagsEnabled = false,
                    )
                }
            }
        }

        when {
            openAlertDialog.value -> {
                AlertDialogDeleteDocument(
                    onDismissRequest = {
                        openAlertDialog.value = false
                        isDimActive.value = !isDimActive.value
                    },
                    onConfirmation = {
                        openAlertDialog.value = false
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
                    }
                )
            }
        }

        PdfCompanionDeletionPrompt(pendingPdfDelete) { docs, _ ->
            onClickDelete(docs)
            selectedItems.clear()
            selectedMode.value = false
            isDimActive.value = !isDimActive.value
            pendingPdfDelete = null
        }
    }
}

private fun resetSelectedItems(
    selectedItems: MutableList<CreditNoteState>,
    selectedMode: MutableState<Boolean>,
) {
    selectedItems.clear()
    selectedMode.value = false
}
