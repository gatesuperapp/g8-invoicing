package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.a4a.g8invoicing.data.models.ClientOrIssuerType
import com.a4a.g8invoicing.ui.shared.ScreenElement
import com.a4a.g8invoicing.ui.states.ClientOrIssuerState
import com.a4a.g8invoicing.ui.states.DocumentProductState
import com.a4a.g8invoicing.ui.states.DocumentState
import com.a4a.g8invoicing.ui.states.ProductState
import com.ionspin.kotlin.bignum.decimal.BigDecimal

// iOS placeholder — the Android implementation (`DocumentAddEdit`) is a
// 1000-line bottom-sheet-heavy UI that doesn't port cleanly without a
// dedicated SwiftUI / iOS-native treatment. Until that's wired up, we show
// a short "not available on iOS yet" blurb instead of letting the build
// fail with an unresolved actual.
//
// All parameters are intentionally ignored here; the screen is non-
// functional on iOS for now. Every callback stays wired at the NavGraph
// level in common code, so re-pointing to a real actual later is a
// drop-in replacement.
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
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "L'édition de document arrive bientôt sur iOS.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}
