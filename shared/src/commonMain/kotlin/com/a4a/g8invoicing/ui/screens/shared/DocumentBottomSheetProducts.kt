package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import com.a4a.g8invoicing.data.models.ClientOrIssuerType
import com.a4a.g8invoicing.ui.shared.PlatformBackHandler
import com.a4a.g8invoicing.ui.shared.ScreenElement
import com.a4a.g8invoicing.ui.states.DocumentProductState
import com.a4a.g8invoicing.ui.states.DocumentState
import com.a4a.g8invoicing.ui.states.InvoiceState
import com.a4a.g8invoicing.ui.states.CreditNoteState
import com.a4a.g8invoicing.ui.states.ProductState
import com.a4a.g8invoicing.ui.states.RetentionState
import com.ionspin.kotlin.bignum.decimal.BigDecimal

// Bottom sheet with "New product" and "Choose in list" buttons
// And the list of chosen products
@Composable
fun DocumentBottomSheetProducts(
    document: DocumentState,
    onDismissBottomSheet: () -> Unit,
    sheetContentHeight: Dp,
    isSheetExpanded: Boolean,
    onCollapseToHalf: () -> Unit,
    documentProductUiState: DocumentProductState,
    products: MutableList<ProductState>,
    taxRates: List<BigDecimal>,
    taxRatesWithIds: List<Pair<Long, BigDecimal>> = emptyList(),
    onClickProduct: (ProductState) -> Unit,
    onClickNewProduct: () -> Unit,
    onClickDocumentProduct: (DocumentProductState) -> Unit,
    onClickDeleteDocumentProduct: (Int) -> Unit,
    bottomFormOnValueChange: (ScreenElement, Any, ClientOrIssuerType?) -> Unit,
    bottomFormPlaceCursor: (ScreenElement, ClientOrIssuerType?) -> Unit,
    onClickDoneForm: (DocumentBottomSheetTypeOfForm, syncToMaster: Boolean) -> Unit,
    onClickCancelForm: () -> Unit,
    onSelectTaxRate: (BigDecimal?) -> Unit,
    onSaveTaxRates: (List<Pair<Long?, BigDecimal>>) -> Unit = {},
    showDocumentForm: Boolean = false,
    onShowDocumentForm: (Boolean) -> Unit,
    onOrderChange: (List<DocumentProductState>) -> Unit,
    showProductType: Boolean = false,
    hideLinkedSourceHeaders: Boolean = false,
    onToggleHideLinkedSourceHeaders: (() -> Unit)? = null,
    hideOtherLinesHeader: Boolean = false,
    onToggleHideOtherLinesHeader: (() -> Unit)? = null,
    otherLinesLabelOverride: String? = null,
    onClickEditOtherLinesLabel: (() -> Unit)? = null,
    // Retentions: only Invoice + CreditNote wire non-noop callbacks (delivery
    // notes and quotes don't carry withholding).
    onSaveRetention: (Int, RetentionState) -> Unit = { _, _ -> },
    onToggleRetentionHidden: (Int) -> Unit = {},
    // #45 free-text block. Both null → the UI hides the add-text button and
    // routes free-text row clicks through the normal product form (fallback).
    onAddFreeText: ((text: String, preserveOnNext: Boolean) -> Unit)? = null,
    onUpdateFreeText: ((id: Int, text: String, preserveOnNext: Boolean) -> Unit)? = null,
) {
    // NSC: at fullscreen, downward leftover from the LazyList → collapse to
    // half instead of dismissing. See DocumentBottomSheetTextElements for
    // the full rationale.
    val collapseOnFullscreenScrollDown = remember(isSheetExpanded) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (isSheetExpanded && source == NestedScrollSource.UserInput &&
                    available.y > 0f
                ) {
                    onCollapseToHalf()
                    return available
                }
                return Offset.Zero
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(sheetContentHeight)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .nestedScroll(collapseOnFullscreenScrollDown)
    ) {
    Box(modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
    ) {
        var isProductListVisible by remember { mutableStateOf(false) }
        var typeOfCreation: DocumentBottomSheetTypeOfForm by remember {
            mutableStateOf(
                DocumentBottomSheetTypeOfForm.ADD_EXISTING_PRODUCT
            )
        }
        // Picker filter hoisted here so it survives picker close/reopen
        // cycles within the same document edit session. Lives as long as
        // this composable (one edit session); drops when the parent dismounts.
        var pickerFilterCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }

        // Back inside the products picker goes back to the chosen list
        // rather than dismissing the whole sheet.
        PlatformBackHandler(enabled = isProductListVisible) {
            isProductListVisible = false
        }

        val parameters = Pair(
            document.documentProducts,
            products
        )

        val params = parameters as Pair<List<DocumentProductState>?, List<ProductState>?>

        val retentions = when (document) {
            is InvoiceState -> document.retentions
            is CreditNoteState -> document.retentions
            is com.a4a.g8invoicing.ui.states.QuoteState -> document.retentions
            else -> emptyList()
        }
        // Which retention row is being edited (null when the form is not in
        // EDIT_RETENTION mode). Tap on a row sets this + flips the shared
        // DocumentBottomSheetForm to EDIT_RETENTION.
        var editingRetentionIndex: Int? by remember { mutableStateOf(null) }
        val editingRetention = editingRetentionIndex?.let { retentions.getOrNull(it) }

        // #45 free-text modal. null = closed; non-null = open. The payload holds
        // the current block (editing) or a null-id block (creating).
        var freeTextEditing: FreeTextBlock? by remember { mutableStateOf(null) }
        var freeTextModalOpen by remember { mutableStateOf(false) }

        // List of selected products
        DocumentBottomSheetProductsChosen(
            list = params.first ?: emptyList(),
            onClickChooseExisting = {
                isProductListVisible = true
            },
            onClickDocumentProduct = { product ->
                if (product.freeText != null && onUpdateFreeText != null) {
                    freeTextEditing = FreeTextBlock(
                        id = product.id,
                        text = product.freeText?.text.orEmpty(),
                        preserveOnNext = product.preserveOnNext,
                    )
                    freeTextModalOpen = true
                } else {
                    onClickDocumentProduct(product)
                    typeOfCreation = DocumentBottomSheetTypeOfForm.EDIT_PRODUCT
                    onShowDocumentForm(true)
                }
            },
            onClickDelete = onClickDeleteDocumentProduct,
            onOrderChange = onOrderChange,
            hideLinkedSourceHeaders = hideLinkedSourceHeaders,
            onToggleHideLinkedSourceHeaders = onToggleHideLinkedSourceHeaders,
            hideOtherLinesHeader = hideOtherLinesHeader,
            onToggleHideOtherLinesHeader = onToggleHideOtherLinesHeader,
            otherLinesLabelOverride = otherLinesLabelOverride,
            onClickEditOtherLinesLabel = onClickEditOtherLinesLabel,
            retentions = retentions,
            onClickRetention = { idx ->
                editingRetentionIndex = idx
                typeOfCreation = DocumentBottomSheetTypeOfForm.EDIT_RETENTION
                onShowDocumentForm(true)
            },
            onToggleRetentionHidden = onToggleRetentionHidden,
        )
        if (freeTextModalOpen) {
            DocumentBottomSheetFreeTextEdit(
                initial = freeTextEditing,
                onDismiss = { freeTextModalOpen = false },
                onValidate = { text, preserve ->
                    val editingId = freeTextEditing?.id
                    if (editingId != null) {
                        onUpdateFreeText?.invoke(editingId, text, preserve)
                    } else {
                        onAddFreeText?.invoke(text, preserve)
                    }
                    freeTextModalOpen = false
                    // Also close the picker: when the user came through the
                    // picker's "Texte" row, validation should bring them back
                    // to the main items sheet without leaving an empty picker
                    // layered underneath. Harmless when the modal was opened
                    // from a row-edit path (picker wasn't open).
                    isProductListVisible = false
                },
            )
        }
        // List of all products to chose from
        if (isProductListVisible) {
            ProductPickerBottomSheet(
                products = params.second ?: emptyList(),
                clientId = document.documentClient?.originalClientOrIssuerId,
                onDismiss = { isProductListVisible = false },
                filterCategoryId = pickerFilterCategoryId,
                onFilterCategoryIdChange = { pickerFilterCategoryId = it },
                onClickAddFreeText = if (onAddFreeText != null) {
                    {
                        freeTextEditing = null
                        freeTextModalOpen = true
                    }
                } else null,
                onSelect = {
                    onClickProduct(it)
                    typeOfCreation = DocumentBottomSheetTypeOfForm.ADD_EXISTING_PRODUCT
                    isProductListVisible = false
                    onShowDocumentForm(true)
                },
                onClickNew = {
                    typeOfCreation = DocumentBottomSheetTypeOfForm.NEW_PRODUCT
                    onShowDocumentForm(true)
                    onClickNewProduct()
                },
            )
        }
        // Add new product / edit chosen product / edit retention
        if (showDocumentForm) {
            DocumentBottomSheetForm(
                typeOfCreation = typeOfCreation,
                documentProduct = documentProductUiState,
                taxRates = taxRates,
                taxRatesWithIds = taxRatesWithIds,
                bottomFormOnValueChange = bottomFormOnValueChange,
                bottomFormPlaceCursor = bottomFormPlaceCursor,
                onClickCancel = {
                    onClickCancelForm()
                    onShowDocumentForm(false)
                    editingRetentionIndex = null
                },
                onClickDone = { syncToMaster ->
                    onClickDoneForm(typeOfCreation, syncToMaster)
                    isProductListVisible = false
                },
                onSelectTaxRate = onSelectTaxRate,
                onSaveTaxRates = onSaveTaxRates,
                showProductType = showProductType,
                retention = editingRetention,
                onRetentionSave = { updated ->
                    editingRetentionIndex?.let { idx ->
                        onSaveRetention(idx, updated)
                    }
                    editingRetentionIndex = null
                    onShowDocumentForm(false)
                },
            )
        }
    }
    }
}

