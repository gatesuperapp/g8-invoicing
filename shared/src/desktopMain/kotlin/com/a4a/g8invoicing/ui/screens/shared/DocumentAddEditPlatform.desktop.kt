package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.a4a.g8invoicing.data.models.ClientOrIssuerType
import com.a4a.g8invoicing.ui.shared.ScreenElement
import com.a4a.g8invoicing.ui.states.ClientOrIssuerState
import com.a4a.g8invoicing.ui.states.DocumentProductState
import com.a4a.g8invoicing.ui.states.DocumentState
import com.a4a.g8invoicing.ui.states.ProductState
import com.ionspin.kotlin.bignum.decimal.BigDecimal

@Composable
actual fun DocumentAddEditPlatform(
    navController: NavController,
    document: DocumentState,
    onClickBack: () -> Unit,
    clientList: MutableList<ClientOrIssuerState>,
    issuerList: MutableList<ClientOrIssuerState>,
    documentClientUiState: ClientOrIssuerState,
    documentIssuerUiState: ClientOrIssuerState,
    documentProductUiState: DocumentProductState,
    taxRates: List<BigDecimal>,
    taxRatesWithIds: List<Pair<Long, BigDecimal>>,
    products: MutableList<ProductState>,
    onValueChange: (ScreenElement, Any) -> Unit,
    onSelectProduct: (ProductState, Int?) -> Unit,
    onClickNewDocumentProduct: () -> Unit,
    onClickEditDocumentProduct: (DocumentProductState) -> Unit,
    onClickDeleteDocumentProduct: (Int) -> Unit,
    onSelectClientOrIssuer: (ClientOrIssuerState) -> Unit,
    onClickNewDocumentClientOrIssuer: (ClientOrIssuerType) -> Unit,
    onClickDocumentClientOrIssuer: (ClientOrIssuerState, openFormOnCompletion: Boolean) -> Unit,
    onClickDeleteDocumentClientOrIssuer: (ClientOrIssuerType) -> Unit,
    placeCursorAtTheEndOfText: (ScreenElement) -> Unit,
    bottomFormOnValueChange: (ScreenElement, Any, ClientOrIssuerType?) -> Unit,
    bottomFormPlaceCursor: (ScreenElement, ClientOrIssuerType?) -> Unit,
    onClickDoneForm: (DocumentBottomSheetTypeOfForm, syncToMaster: Boolean) -> Unit,
    onClickCancelForm: () -> Unit,
    onSelectTaxRate: (BigDecimal?) -> Unit,
    onSaveTaxRates: (List<Pair<Long?, BigDecimal>>) -> Unit,
    showDocumentForm: Boolean,
    onShowDocumentForm: (Boolean) -> Unit,
    onClickDeleteAddress: (ClientOrIssuerType) -> Unit,
    onClickDeleteEmail: (ClientOrIssuerType, Int) -> Unit,
    onAddEmail: (ClientOrIssuerType, String) -> Unit,
    onPendingEmailValidationResult: (ClientOrIssuerType, Boolean) -> Unit,
    onOrderChange: (List<DocumentProductState>) -> Unit,
    onShowMessage: (String) -> Unit,
    exportPdfContent: @Composable (DocumentState, () -> Unit) -> Unit,
    showProductType: Boolean,
    hideLinkedSourceHeaders: Boolean,
    onToggleHideLinkedSourceHeaders: (() -> Unit)?,
    onSaveRetention: (Int, com.a4a.g8invoicing.ui.states.RetentionState) -> Unit,
    onToggleRetentionHidden: (Int) -> Unit,
    onFontSelect: (com.a4a.g8invoicing.ui.theme.DocumentFont) -> Unit,
    onAddFreeText: ((text: String, preserveOnNext: Boolean) -> Unit)?,
    onUpdateFreeText: ((id: Int, text: String, preserveOnNext: Boolean) -> Unit)?,
    hideOtherLinesHeader: Boolean,
    onToggleHideOtherLinesHeader: (() -> Unit)?,
    otherLinesLabelOverride: String?,
    onClickEditOtherLinesLabel: (() -> Unit)?,
) {
    // Desktop uses the desktop-specific UI with side panel
    // onFontSelect is dropped on desktop for now — the font picker lives in
    // the mobile bottom sheet; the desktop UI has no equivalent entry point
    // yet, so the callback is ignored here (persistence still works via any
    // future desktop entry that calls the VM's setDocumentFont directly).
    // hideLinkedSourceHeaders is only wired on Android; desktop's flat product
    // list has no source-header rows to hide, so the params are ignored here.
    // showProductType n'est pas encore relayé — pas de rendu Product.type côté desktop.
    DocumentAddEditDesktop(
        document = document,
        clientList = clientList,
        issuerList = issuerList,
        documentClientUiState = documentClientUiState,
        documentIssuerUiState = documentIssuerUiState,
        documentProductUiState = documentProductUiState,
        taxRates = taxRates,
        products = products,
        onClickBack = onClickBack,
        onValueChange = onValueChange,
        onSelectProduct = onSelectProduct,
        onClickNewDocumentProduct = onClickNewDocumentProduct,
        onSelectClientOrIssuer = onSelectClientOrIssuer,
        onClickEditDocumentProduct = onClickEditDocumentProduct,
        onClickNewDocumentClientOrIssuer = onClickNewDocumentClientOrIssuer,
        onClickDocumentClientOrIssuer = onClickDocumentClientOrIssuer,
        onClickDeleteDocumentProduct = onClickDeleteDocumentProduct,
        onClickDeleteDocumentClientOrIssuer = onClickDeleteDocumentClientOrIssuer,
        placeCursorAtTheEndOfText = placeCursorAtTheEndOfText,
        bottomFormOnValueChange = bottomFormOnValueChange,
        bottomFormPlaceCursor = bottomFormPlaceCursor,
        onClickDoneForm = onClickDoneForm,
        onClickCancelForm = onClickCancelForm,
        onSelectTaxRate = onSelectTaxRate,
        showDocumentForm = showDocumentForm,
        onShowDocumentForm = onShowDocumentForm,
        onClickDeleteAddress = onClickDeleteAddress,
        onOrderChange = onOrderChange,
        exportPdfContent = exportPdfContent,
    )
}
