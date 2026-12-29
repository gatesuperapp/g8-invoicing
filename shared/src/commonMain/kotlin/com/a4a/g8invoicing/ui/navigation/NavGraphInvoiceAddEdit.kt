package com.a4a.g8invoicing.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.a4a.g8invoicing.ui.theme.textCta
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.a4a.g8invoicing.data.auth.ActivatedModulesRepository
import com.a4a.g8invoicing.data.models.ClientOrIssuerType
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.document_products_other_lines
import com.a4a.g8invoicing.shared.resources.version_mismatch_client_message
import com.a4a.g8invoicing.shared.resources.version_mismatch_client_title
import com.a4a.g8invoicing.shared.resources.version_mismatch_keep_current
import com.a4a.g8invoicing.shared.resources.version_mismatch_load_latest
import com.a4a.g8invoicing.shared.resources.version_mismatch_message
import com.a4a.g8invoicing.shared.resources.version_mismatch_title
import com.a4a.g8invoicing.ui.screens.shared.DocumentAddEditPlatform
import com.a4a.g8invoicing.ui.screens.shared.DocumentBottomSheetTypeOfForm
import com.a4a.g8invoicing.ui.shared.FormValidationDialogHost
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.ScreenElement
import com.a4a.g8invoicing.ui.shared.rememberFormValidationDialogState
import com.a4a.g8invoicing.ui.states.ClientOrIssuerState
import com.a4a.g8invoicing.ui.states.DocumentState
import com.a4a.g8invoicing.ui.viewmodels.ClientOrIssuerAddEditViewModel
import com.a4a.g8invoicing.ui.viewmodels.ClientOrIssuerListViewModel
import com.a4a.g8invoicing.ui.viewmodels.InvoiceAddEditViewModel
import com.a4a.g8invoicing.ui.viewmodels.ProductAddEditViewModel
import com.a4a.g8invoicing.ui.viewmodels.ProductListViewModel
import com.a4a.g8invoicing.ui.viewmodels.ProductType
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun NavGraphBuilder.invoiceAddEdit(
    navController: NavController,
    onClickBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    exportPdfContent: @Composable (DocumentState, () -> Unit) -> Unit = { _, _ -> },
) {
    composable(
        route = Screen.InvoiceAddEdit.name + "?itemId={itemId}",
        enterTransition = { fadeIn(animationSpec = tween(500)) },
        exitTransition = { fadeOut(animationSpec = tween(500)) },
        arguments = listOf(
            navArgument("itemId") { nullable = true },
        )
    ) { backStackEntry ->
        val scope = rememberCoroutineScope()
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val itemId = backStackEntry.arguments?.getString("itemId")

        val invoiceViewModel: InvoiceAddEditViewModel = koinViewModel(
            parameters = { parametersOf(itemId) }
        )
        val document by invoiceViewModel.documentUiState.collectAsState()

        val clientOrIssuerListViewModel: ClientOrIssuerListViewModel = koinViewModel()
        val clientListUiState by clientOrIssuerListViewModel.clientsUiState.collectAsState()
        val issuerListUiState by clientOrIssuerListViewModel.issuersUiState.collectAsState()

        val clientOrIssuerAddEditViewModel: ClientOrIssuerAddEditViewModel = koinViewModel()
        val documentClientUiState by clientOrIssuerAddEditViewModel.documentClientUiState.collectAsState()
        val documentIssuerUiState by clientOrIssuerAddEditViewModel.documentIssuerUiState.collectAsState()

        val productListViewModel: ProductListViewModel = koinViewModel()
        val productListUiState by productListViewModel.productsUiState.collectAsState()

        val productAddEditViewModel: ProductAddEditViewModel = koinViewModel()
        val documentProduct by productAddEditViewModel.documentProductUiState.collectAsState()
        // Product.type visibility follows the CURRENT document's issuer. Read from
        // document.documentIssuer (the picked issuer for this invoice) — NOT from
        // clientOrIssuerAddEditViewModel.documentIssuerUiState, which is only
        // populated when the user opens the issuer-edit sub-form. The pick flow
        // (onSelectClientOrIssuer above) writes to invoiceViewModel via
        // saveDocumentClientOrIssuerInUiState, so that's the authoritative source.
        val showProductType = document.documentIssuer?.intraEuSales == true
        LaunchedEffect(showProductType) {
            productAddEditViewModel.setShowProductType(showProductType)
        }

        // #45 (2.7) — free-text block entry point is gated by the gStore
        // module. Existing blocks on prior invoices still render + remain
        // editable / deletable regardless (the row-click + update + delete
        // paths are always wired).
        val activatedModules = koinInject<ActivatedModulesRepository>()
        val activatedSet by activatedModules.state.collectAsState()
        val freeTextModuleOn = ActivatedModulesRepository.MODULE_FREE_TEXT_BLOCK in activatedSet

        var showDocumentForm by remember { mutableStateOf(false) }

        // Pre-save error recap modal for the client/issuer sub-form hosted
        // in the bottom sheet. Populated with the fresh state.errors when
        // validateInputs returns false; dismissed via its own confirm button.
        val errorDialog = rememberFormValidationDialogState()

        // When the bottom-sheet form is open, system back closes it instead
        // of popping back to the doc list.
        PlatformBackHandler(enabled = showDocumentForm) {
            showDocumentForm = false
        }

        var showVersionMismatchDialog by remember { mutableStateOf(false) }
        var pendingIssuerToEdit by remember { mutableStateOf<ClientOrIssuerState?>(null) }
        // Fires when the user tries to save an issuer edit with the sync-to-
        // master switch OFF AND they've modified banks. Banks are a master-
        // owned resource — nothing to persist them doc-side, so we prompt to
        // force-sync (whole fiche syncs, banks included) or cancel and let
        // the user reconsider. See TaskCreate #12.
        var showBankChangesModal by remember { mutableStateOf(false) }
        var pendingForceSyncSave by remember { mutableStateOf<(() -> Unit)?>(null) }
        // Whether the pending dialog was triggered by the edit-link flow (open
        // the form after the user's choice) or by the refresh-from-master icon
        // (don't open the form — refresh is a standalone action).
        var pendingIssuerOpensForm by remember { mutableStateOf(false) }
        var showClientVersionMismatchDialog by remember { mutableStateOf(false) }
        var pendingClientToEdit by remember { mutableStateOf<ClientOrIssuerState?>(null) }
        var pendingClientOpensForm by remember { mutableStateOf(false) }
        // #45 (2.7) — rename-the-"Autres lignes"-header bottom sheet state.
        var showOtherLinesLabelEdit by remember { mutableStateOf(false) }

        // Version mismatch dialog for issuer
        if (showVersionMismatchDialog && pendingIssuerToEdit != null) {
            com.a4a.g8invoicing.ui.shared.AppConfirmDialog(
                title = stringResource(Res.string.version_mismatch_title),
                body = stringResource(Res.string.version_mismatch_message),
                confirmText = stringResource(Res.string.version_mismatch_load_latest),
                cancelText = stringResource(Res.string.version_mismatch_keep_current),
                onConfirm = {
                    // Dismiss the dialog synchronously so the bottom-sheet form
                    // takes over immediately; the master fetch keeps running in
                    // the background and updates the state when it lands.
                    val opensForm = pendingIssuerOpensForm
                    showVersionMismatchDialog = false
                    pendingIssuerToEdit = null
                    pendingIssuerOpensForm = false
                    if (opensForm) showDocumentForm = true
                    scope.launch {
                        val updated = clientOrIssuerAddEditViewModel.loadLatestMasterVersion(
                            ClientOrIssuerType.DOCUMENT_ISSUER
                        )
                        if (updated != null) {
                            // Retention toggle transition: write DB rows synchronously
                            // before saveDocumentClientOrIssuerInLocalDb reloads state.
                            // saveDocumentClientOrIssuerInUiState only seeds in state
                            // (async), which the subsequent reload wipes out — the
                            // refresh flow would then look silent until the user runs
                            // through EDIT_ISSUER.
                            val hadRetentions = invoiceViewModel.documentUiState.value.retentions.isNotEmpty()
                            if (updated.taxWithholdingEnabled && !hadRetentions) {
                                invoiceViewModel.seedDefaultRetentionsInDb(updated)
                            } else if (!updated.taxWithholdingEnabled && hadRetentions) {
                                invoiceViewModel.clearRetentionsInDb()
                            }
                            val hadExemptionText = invoiceViewModel.documentUiState.value.vatExemptionText?.text?.isNotBlank() == true
                            if (updated.vatExempt && !hadExemptionText) {
                                invoiceViewModel.seedDefaultVatExemptionTextInDb(updated)
                            }
                            invoiceViewModel.saveDocumentClientOrIssuerInUiState(updated)
                            // Persist via UPDATE (id-preserving) instead of the
                            // delete + reinsert saveDocumentClientOrIssuerInLocalDb
                            // does. That destructive path was invalidating the
                            // doc-issuer id, which then caused the subsequent
                            // form-validate → sync-to-master → updateOriginalVersion
                            // to miss its target row: master.version bumped by +1,
                            // doc.originalVersion stayed behind, the mismatch
                            // dialog re-fired on next open. syncToMaster=false
                            // here because we're syncing master DOWN to the doc,
                            // not the other way round.
                            clientOrIssuerAddEditViewModel.updateClientOrIssuerInLocalDb(
                                ClientOrIssuerType.DOCUMENT_ISSUER,
                                updated,
                                syncToMaster = false,
                            )
                            invoiceViewModel.reloadDocument()
                        }
                    }
                },
                onDismiss = {
                    // "Keep current" — bump the doc snapshot's originalVersion
                    // to master so the dialog stops re-firing on every reopen.
                    // Same behavior for scrim tap / back gesture: the master
                    // fetch has landed, keeping the frozen data is a valid
                    // final choice, not an abort.
                    val opensForm = pendingIssuerOpensForm
                    val issuerToAck = pendingIssuerToEdit
                    showVersionMismatchDialog = false
                    pendingIssuerToEdit = null
                    pendingIssuerOpensForm = false
                    if (opensForm) showDocumentForm = true
                    issuerToAck?.let { issuer ->
                        scope.launch {
                            clientOrIssuerAddEditViewModel
                                .acknowledgeMasterVersion(issuer)
                                ?.let { invoiceViewModel.saveDocumentClientOrIssuerInUiState(it) }
                        }
                    }
                },
            )
        }

        // Version mismatch dialog for client
        if (showClientVersionMismatchDialog && pendingClientToEdit != null) {
            com.a4a.g8invoicing.ui.shared.AppConfirmDialog(
                title = stringResource(Res.string.version_mismatch_client_title),
                body = stringResource(Res.string.version_mismatch_client_message),
                confirmText = stringResource(Res.string.version_mismatch_load_latest),
                cancelText = stringResource(Res.string.version_mismatch_keep_current),
                onConfirm = {
                    // Dismiss the dialog synchronously so a back tap on the
                    // bottom-sheet form doesn't slip the dialog back on top
                    // while loadLatestMasterVersion is still suspended.
                    val opensForm = pendingClientOpensForm
                    showClientVersionMismatchDialog = false
                    pendingClientToEdit = null
                    pendingClientOpensForm = false
                    if (opensForm) showDocumentForm = true
                    scope.launch {
                        val updated = clientOrIssuerAddEditViewModel.loadLatestMasterVersion(
                            ClientOrIssuerType.DOCUMENT_CLIENT
                        )
                        if (updated != null) {
                            invoiceViewModel.saveDocumentClientOrIssuerInUiState(updated)
                            // See the issuer path above — UPDATE (id-preserving)
                            // instead of delete + reinsert, and syncToMaster=false
                            // so the follow-up form validate doesn't bump the
                            // master and desynchronise originalVersion.
                            clientOrIssuerAddEditViewModel.updateClientOrIssuerInLocalDb(
                                ClientOrIssuerType.DOCUMENT_CLIENT,
                                updated,
                                syncToMaster = false,
                            )
                            invoiceViewModel.reloadDocument()
                        }
                    }
                },
                onDismiss = {
                    val opensForm = pendingClientOpensForm
                    val clientToAck = pendingClientToEdit
                    showClientVersionMismatchDialog = false
                    pendingClientToEdit = null
                    pendingClientOpensForm = false
                    if (opensForm) showDocumentForm = true
                    clientToAck?.let { client ->
                        scope.launch {
                            clientOrIssuerAddEditViewModel
                                .acknowledgeMasterVersion(client)
                                ?.let { invoiceViewModel.saveDocumentClientOrIssuerInUiState(it) }
                        }
                    }
                },
            )
        }

        // Observe the counter so validating the doc-product tax edit dialog
        // triggers a recomposition and the picker re-reads the fresh list.
        val taxRatesRefreshCounter by productAddEditViewModel.taxRatesRefreshCounter.collectAsState()

        // Resolved up here so the onSaveOtherLinesLabel lambda below can
        // compare against the default without needing a composable scope.
        val otherLinesDefaultLabel = stringResource(Res.string.document_products_other_lines)

        DocumentAddEditPlatform(
            navController = navController,
            document = document,
            onClickBack = onClickBack,
            clientList = clientListUiState.clientsOrIssuerList.toMutableList(),
            issuerList = issuerListUiState.clientsOrIssuerList.toMutableList(),
            documentClientUiState = documentClientUiState,
            documentIssuerUiState = documentIssuerUiState,
            documentProductUiState = documentProduct,
            taxRates = remember(taxRatesRefreshCounter) { productAddEditViewModel.fetchTaxRatesFromLocalDb() },
            taxRatesWithIds = remember(taxRatesRefreshCounter) { productAddEditViewModel.fetchTaxRatesWithIdsFromLocalDb() },
            products = productListUiState.products.toMutableList(),
            onValueChange = { pageElement, value ->
                invoiceViewModel.updateUiState(pageElement, value)
            },
            onSelectProduct = { product, clientId ->
                productAddEditViewModel.setDocumentProductUiStateWithProduct(product, clientId)
            },
            onClickNewDocumentProduct = {
                productAddEditViewModel.clearProductNameAndDescription()
            },
            onClickEditDocumentProduct = {
                productAddEditViewModel.setDocumentProductUiState(it)
            },
            onClickDeleteDocumentProduct = {
                invoiceViewModel.removeDocumentProductFromUiState(it)
                invoiceViewModel.removeDocumentProductFromLocalDb(it)
            },
            onSelectClientOrIssuer = { clientOrIssuer ->
                // Copy instead of mutating: clientOrIssuer is the live item from the
                // master client list; mutating its id to null poisons that list and
                // makes the item disappear from the picker on the next open.
                val newType = if (clientOrIssuer.type == ClientOrIssuerType.CLIENT) {
                    documentClientUiState.type = ClientOrIssuerType.DOCUMENT_CLIENT
                    ClientOrIssuerType.DOCUMENT_CLIENT
                } else {
                    documentIssuerUiState.type = ClientOrIssuerType.DOCUMENT_ISSUER
                    ClientOrIssuerType.DOCUMENT_ISSUER
                }
                val documentClientOrIssuer = clientOrIssuer.copy(
                    id = null,
                    originalClientOrIssuerId = clientOrIssuer.id,
                    originalVersion = clientOrIssuer.version ?: 1,
                    type = newType,
                )
                invoiceViewModel.saveDocumentClientOrIssuerInLocalDb(documentClientOrIssuer)
                invoiceViewModel.saveDocumentClientOrIssuerInUiState(documentClientOrIssuer)
            },
            onClickNewDocumentClientOrIssuer = {
                clientOrIssuerAddEditViewModel.clearClientOrIssuerUiState(it)
            },
            onClickDocumentClientOrIssuer = { clientOrIssuer, openFormOnCompletion ->
                clientOrIssuerAddEditViewModel.setDocumentClientOrIssuerUiState(clientOrIssuer)
                // Version-mismatch check gates the form opening: if a mismatch
                // fires, defer showDocumentForm to the dialog's confirm/dismiss
                // buttons; otherwise open the form immediately when the caller
                // asked for it. Refresh-from-master (openFormOnCompletion=false)
                // never opens the form here.
                if (clientOrIssuer.type == ClientOrIssuerType.DOCUMENT_ISSUER ||
                    clientOrIssuer.type == ClientOrIssuerType.ISSUER) {
                    scope.launch {
                        if (clientOrIssuerAddEditViewModel.checkVersionMismatch(clientOrIssuer)) {
                            pendingIssuerToEdit = clientOrIssuer
                            pendingIssuerOpensForm = openFormOnCompletion
                            showVersionMismatchDialog = true
                        } else if (openFormOnCompletion) {
                            showDocumentForm = true
                        }
                    }
                }
                if (clientOrIssuer.type == ClientOrIssuerType.DOCUMENT_CLIENT ||
                    clientOrIssuer.type == ClientOrIssuerType.CLIENT) {
                    scope.launch {
                        if (clientOrIssuerAddEditViewModel.checkVersionMismatch(clientOrIssuer)) {
                            pendingClientToEdit = clientOrIssuer
                            pendingClientOpensForm = openFormOnCompletion
                            showClientVersionMismatchDialog = true
                        } else if (openFormOnCompletion) {
                            showDocumentForm = true
                        }
                    }
                }
            },
            onClickDeleteDocumentClientOrIssuer = { type ->
                invoiceViewModel.removeDocumentClientOrIssuerFromUiState(type)
                invoiceViewModel.removeDocumentClientOrIssuerFromLocalDb(type)
            },
            placeCursorAtTheEndOfText = { pageElement ->
                if (pageElement == ScreenElement.DOCUMENT_NUMBER ||
                    pageElement == ScreenElement.DOCUMENT_REFERENCE
                ) {
                    invoiceViewModel.updateTextFieldCursorOfInvoiceState(pageElement)
                }
            },
            bottomFormOnValueChange = { pageElement, value, type ->
                if (pageElement.name.contains("PRODUCT")) {
                    productAddEditViewModel.updateProductState(
                        pageElement, value, ProductType.DOCUMENT_PRODUCT
                    )
                } else {
                    type?.let {
                        clientOrIssuerAddEditViewModel.updateClientOrIssuerState(
                            pageElement, value, it
                        )
                    }
                }
            },
            bottomFormPlaceCursor = { pageElement, clientOrIssuer ->
                if (pageElement.name.contains(ProductType.DOCUMENT_PRODUCT.name)) {
                    productAddEditViewModel.updateCursor(pageElement, ProductType.DOCUMENT_PRODUCT)
                } else if (clientOrIssuer == ClientOrIssuerType.DOCUMENT_ISSUER) {
                    clientOrIssuerAddEditViewModel.updateCursor(
                        pageElement, ClientOrIssuerType.DOCUMENT_ISSUER
                    )
                } else if (clientOrIssuer == ClientOrIssuerType.DOCUMENT_CLIENT) {
                    clientOrIssuerAddEditViewModel.updateCursor(
                        pageElement, ClientOrIssuerType.DOCUMENT_CLIENT
                    )
                }
            },
            onClickDoneForm = { typeOfCreation, syncToMaster ->
                scope.launch {
                    // Mirror the standalone-form flow: clear focus + hide the
                    // keyboard before validating so the email field's
                    // onFocusChanged fires — that's how tryAddEmail commits a
                    // pending value and sets _pendingEmailIsValid. Without
                    // this, a user who types an invalid email and clicks
                    // Valider without leaving the field would sneak past
                    // validation entirely.
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    when (typeOfCreation) {
                        DocumentBottomSheetTypeOfForm.NEW_CLIENT -> {
                            if (clientOrIssuerAddEditViewModel.validateInputs(ClientOrIssuerType.DOCUMENT_CLIENT)) {
                                val masterId = createNewClientOrIssuer(
                                    clientOrIssuerAddEditViewModel,
                                    ClientOrIssuerType.DOCUMENT_CLIENT
                                )
                                documentClientUiState.type = ClientOrIssuerType.DOCUMENT_CLIENT
                                documentClientUiState.originalClientOrIssuerId = masterId?.toInt()
                                invoiceViewModel.saveDocumentClientOrIssuerInUiState(documentClientUiState)
                                invoiceViewModel.saveDocumentClientOrIssuerInLocalDb(documentClientUiState)
                                showDocumentForm = false
                            } else {
                                errorDialog.showFrom(clientOrIssuerAddEditViewModel.documentClientUiState.value.errors)
                            }
                        }
                        DocumentBottomSheetTypeOfForm.EDIT_CLIENT -> {
                            documentClientUiState.type = ClientOrIssuerType.DOCUMENT_CLIENT
                            if (clientOrIssuerAddEditViewModel.validateInputs(ClientOrIssuerType.DOCUMENT_CLIENT)) {
                                // Re-read from the ViewModel's StateFlow directly
                                // instead of relying on the collectAsState delegate:
                                // validateInputs() above just mutated
                                // _documentClientUiState.value via
                                // cleanFieldsForClientType(), and the Compose snapshot
                                // exposed by `documentClientUiState` may not have
                                // caught up in this same synchronous block. The
                                // stale snapshot was silently dropping the just-
                                // picked clientType (Professionnel / Particulier)
                                // on save.
                                val freshClient = clientOrIssuerAddEditViewModel
                                    .documentClientUiState.value
                                clientOrIssuerAddEditViewModel.updateClientOrIssuerInLocalDb(
                                    ClientOrIssuerType.DOCUMENT_CLIENT, freshClient, syncToMaster = syncToMaster
                                )
                                invoiceViewModel.reloadDocument()
                                showDocumentForm = false
                            } else {
                                errorDialog.showFrom(clientOrIssuerAddEditViewModel.documentClientUiState.value.errors)
                            }
                        }
                        DocumentBottomSheetTypeOfForm.NEW_ISSUER -> {
                            if (clientOrIssuerAddEditViewModel.validateInputs(ClientOrIssuerType.DOCUMENT_ISSUER)) {
                                val masterId = createNewClientOrIssuer(
                                    clientOrIssuerAddEditViewModel,
                                    ClientOrIssuerType.DOCUMENT_ISSUER
                                )
                                documentIssuerUiState.type = ClientOrIssuerType.DOCUMENT_ISSUER
                                documentIssuerUiState.originalClientOrIssuerId = masterId?.toInt()
                                invoiceViewModel.saveDocumentClientOrIssuerInUiState(documentIssuerUiState)
                                invoiceViewModel.saveDocumentClientOrIssuerInLocalDb(documentIssuerUiState)
                                showDocumentForm = false
                            } else {
                                errorDialog.showFrom(clientOrIssuerAddEditViewModel.documentIssuerUiState.value.errors)
                            }
                        }
                        DocumentBottomSheetTypeOfForm.EDIT_ISSUER -> {
                            if (clientOrIssuerAddEditViewModel.validateInputs(ClientOrIssuerType.DOCUMENT_ISSUER)) {
                                val originalBanks = invoiceViewModel.documentUiState.value
                                    .documentIssuer?.banks.orEmpty()
                                val banksChanged = !banksSemanticallyEqual(
                                    originalBanks,
                                    documentIssuerUiState.banks,
                                )
                                // doIssuerSave captures everything the save needs so both
                                // the direct path and the modal's confirm path can call
                                // the same closure with the effective syncToMaster value.
                                // reloadDocumentAwait (suspending) — not the fire-and-
                                // forget reloadDocument — so document.documentIssuer.banks
                                // is guaranteed fresh before the sheet closes; without
                                // the await, tapping the issuer picker again immediately
                                // after save reads a stale banks list.
                                val doIssuerSave: suspend (Boolean) -> Unit = { effectiveSync ->
                                    val hadRetentions = invoiceViewModel.documentUiState.value.retentions.isNotEmpty()
                                    val turnedOffRetention = !documentIssuerUiState.taxWithholdingEnabled && hadRetentions
                                    val turnedOnRetention = documentIssuerUiState.taxWithholdingEnabled && !hadRetentions
                                    val hadExemptionText = invoiceViewModel.documentUiState.value.vatExemptionText?.text?.isNotBlank() == true
                                    val needsExemptionSeed = documentIssuerUiState.vatExempt && !hadExemptionText
                                    clientOrIssuerAddEditViewModel.updateClientOrIssuerInLocalDb(
                                        ClientOrIssuerType.DOCUMENT_ISSUER, documentIssuerUiState, syncToMaster = effectiveSync
                                    )
                                    if (turnedOffRetention) {
                                        invoiceViewModel.clearRetentionsInDb()
                                    } else if (turnedOnRetention) {
                                        invoiceViewModel.seedDefaultRetentionsInDb(documentIssuerUiState)
                                    }
                                    if (needsExemptionSeed) {
                                        invoiceViewModel.seedDefaultVatExemptionTextInDb(documentIssuerUiState)
                                    }
                                    invoiceViewModel.reloadDocumentAwait()
                                    showDocumentForm = false
                                }
                                if (!syncToMaster && banksChanged) {
                                    // Stash the confirm action for the modal to invoke
                                    // with syncToMaster forced ON — banks can't persist
                                    // without hitting the master IssuerBank table.
                                    pendingForceSyncSave = {
                                        scope.launch { doIssuerSave(true) }
                                    }
                                    showBankChangesModal = true
                                } else {
                                    doIssuerSave(syncToMaster)
                                }
                            } else {
                                errorDialog.showFrom(clientOrIssuerAddEditViewModel.documentIssuerUiState.value.errors)
                            }
                        }
                        DocumentBottomSheetTypeOfForm.ADD_EXISTING_PRODUCT -> {
                            if (productAddEditViewModel.validateInputs(ProductType.DOCUMENT_PRODUCT)) {
                                val documentProductId = invoiceViewModel.saveDocumentProductInLocalDbAndGetId(documentProduct)
                                if (documentProductId != null) {
                                    invoiceViewModel.saveDocumentProductInUiState(documentProduct.copy(id = documentProductId))
                                    if (syncToMaster) productAddEditViewModel.syncDocumentProductToMaster()
                                    showDocumentForm = false
                                }
                            }
                        }
                        DocumentBottomSheetTypeOfForm.NEW_PRODUCT -> {
                            if (productAddEditViewModel.validateInputs(ProductType.DOCUMENT_PRODUCT)) {
                                productAddEditViewModel.setProductUiState()
                                val masterProductId = productAddEditViewModel.saveProductInLocalDbAndGetId()
                                val docProductWithLink = documentProduct.copy(productId = masterProductId?.toInt())
                                val documentProductId = invoiceViewModel.saveDocumentProductInLocalDbAndGetId(docProductWithLink)
                                if (documentProductId != null) {
                                    invoiceViewModel.saveDocumentProductInUiState(docProductWithLink.copy(id = documentProductId))
                                    productAddEditViewModel.clearProductUiState()
                                    showDocumentForm = false
                                }
                            }
                        }
                        DocumentBottomSheetTypeOfForm.EDIT_PRODUCT -> {
                            if (productAddEditViewModel.validateInputs(ProductType.DOCUMENT_PRODUCT)) {
                                invoiceViewModel.updateUiState(ScreenElement.DOCUMENT_PRODUCT, documentProduct)
                                productAddEditViewModel.updateInLocalDb(ProductType.DOCUMENT_PRODUCT)
                                if (syncToMaster) productAddEditViewModel.syncDocumentProductToMaster()
                                productAddEditViewModel.clearProductUiState()
                                showDocumentForm = false
                            }
                        }
                        // Retention save routes through the form's onRetentionSave
                        // callback below, not through this when. Kept exhaustive.
                        DocumentBottomSheetTypeOfForm.EDIT_RETENTION -> {}
                    }
                }
            },
            onClickCancelForm = {},
            onSelectTaxRate = {
                productAddEditViewModel.updateTaxRate(it, ProductType.DOCUMENT_PRODUCT)
            },
            onSaveTaxRates = { rates ->
                productAddEditViewModel.saveTaxRates(rates)
            },
            showDocumentForm = showDocumentForm,
            onShowDocumentForm = { showDocumentForm = it },
            onClickDeleteAddress = {
                clientOrIssuerAddEditViewModel.removeAddressFromClientOrIssuerState(it)
            },
            onClickDeleteEmail = { type, index ->
                clientOrIssuerAddEditViewModel.removeEmailFromClientOrIssuerState(type, index)
            },
            onAddEmail = { type, email ->
                clientOrIssuerAddEditViewModel.addEmailToClientOrIssuerState(type, email)
            },
            onPendingEmailValidationResult = { _, isValid ->
                clientOrIssuerAddEditViewModel.setPendingEmailValidationResult(isValid)
            },
            onOrderChange = invoiceViewModel::updateDocumentProductsOrderInUiStateAndDb,
            onShowMessage = onShowMessage,
            exportPdfContent = exportPdfContent,
            showProductType = showProductType,
            hideLinkedSourceHeaders = document.hideLinkedSourceHeaders,
            onToggleHideLinkedSourceHeaders = invoiceViewModel::toggleHideLinkedSourceHeaders,
            onSaveRetention = { idx, updated ->
                invoiceViewModel.updateRetentionAt(idx, updated)
            },
            onToggleRetentionHidden = { idx ->
                invoiceViewModel.toggleRetentionHiddenAt(idx)
            },
            onFontSelect = { font ->
                invoiceViewModel.setDocumentFont(font.id)
            },
            // Gated by the gStore module. When off, the "Ajouter un texte"
            // button is hidden in the items sheet but existing blocks on this
            // doc keep rendering (and onUpdateFreeText below stays wired).
            onAddFreeText = if (freeTextModuleOn) {
                { text, preserve ->
                    scope.launch { invoiceViewModel.addFreeTextBlock(text, preserve) }
                }
            } else null,
            onUpdateFreeText = { id, text, preserve ->
                invoiceViewModel.updateFreeTextBlock(id, text, preserve)
            },
            hideOtherLinesHeader = document.hideOtherLinesHeader,
            onToggleHideOtherLinesHeader = invoiceViewModel::toggleHideOtherLinesHeader,
            otherLinesLabelOverride = document.otherLinesLabel,
            onClickEditOtherLinesLabel = { showOtherLinesLabelEdit = true },
        )

        if (showOtherLinesLabelEdit) {
            // Same shell as the footer editor — DocumentBottomSheetFormSimple
            // with a DocumentBottomSheetLargeText body. Buffered locally; on
            // Done the value is normalised (empty / default → NULL) before
            // the view model writes it.
            var buffer by remember {
                mutableStateOf(
                    androidx.compose.ui.text.input.TextFieldValue(
                        document.otherLinesLabel ?: otherLinesDefaultLabel,
                    ),
                )
            }
            com.a4a.g8invoicing.ui.screens.shared.DocumentBottomSheetFormSimple(
                onClickCancel = { showOtherLinesLabelEdit = false },
                onClickDone = {
                    val trimmed = buffer.text.trim()
                    val next = if (trimmed.isEmpty() || trimmed == otherLinesDefaultLabel) null
                               else trimmed
                    invoiceViewModel.setOtherLinesLabel(next)
                    showOtherLinesLabelEdit = false
                },
                bottomSheetTitle = otherLinesDefaultLabel,
                content = {
                    // Inside the sheet content so the handler registers on
                    // the ModalBottomSheet's Dialog window dispatcher (which
                    // the Dialog absorbs before the Activity dispatcher).
                    PlatformBackHandler(onBack = { showOtherLinesLabelEdit = false })
                    com.a4a.g8invoicing.ui.screens.shared.DocumentBottomSheetLargeText(
                        text = buffer,
                        onValueChange = { buffer = it },
                    )
                },
                screenElement = ScreenElement.DOCUMENT_FOOTER,
            )
        }

        FormValidationDialogHost(errorDialog)

        if (showBankChangesModal) {
            com.a4a.g8invoicing.ui.shared.AppConfirmDialog(
                title = "Modification des comptes bancaires",
                body = "Tu as modifié les comptes bancaires. Pour les enregistrer, la fiche entreprise doit être mise à jour. Confirmer ?",
                confirmText = "Mettre à jour",
                cancelText = "Annuler",
                onConfirm = {
                    val action = pendingForceSyncSave
                    showBankChangesModal = false
                    pendingForceSyncSave = null
                    action?.invoke()
                },
                onDismiss = {
                    showBankChangesModal = false
                    pendingForceSyncSave = null
                },
            )
        }
    }
}

// True when two bank lists carry the same payload (identifier / bic / label /
// country) in the same order. Ignores DB ids and sort_order — those aren't
// user-visible edits.
private fun banksSemanticallyEqual(
    a: List<com.a4a.g8invoicing.ui.states.IssuerBankState>,
    b: List<com.a4a.g8invoicing.ui.states.IssuerBankState>,
): Boolean {
    if (a.size != b.size) return false
    a.forEachIndexed { i, left ->
        val right = b[i]
        if (left.identifier.text.trim() != right.identifier.text.trim()) return false
        if (left.bic.text.trim() != right.bic.text.trim()) return false
        if ((left.label?.text?.trim().orEmpty()) != (right.label?.text?.trim().orEmpty())) return false
        if ((left.countryCode?.trim().orEmpty()) != (right.countryCode?.trim().orEmpty())) return false
    }
    return true
}

suspend fun createNewClientOrIssuer(
    clientOrIssuerAddEditViewModel: ClientOrIssuerAddEditViewModel,
    type: ClientOrIssuerType,
): Long? {
    clientOrIssuerAddEditViewModel.setClientOrIssuerUiState(type)
    val saveType = when (type) {
        ClientOrIssuerType.DOCUMENT_CLIENT -> ClientOrIssuerType.CLIENT
        ClientOrIssuerType.DOCUMENT_ISSUER -> ClientOrIssuerType.ISSUER
        else -> type
    }
    return clientOrIssuerAddEditViewModel.createNew(saveType)
}
