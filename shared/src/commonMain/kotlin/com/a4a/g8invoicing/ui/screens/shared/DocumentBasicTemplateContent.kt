package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.img_paid
import com.a4a.g8invoicing.shared.resources.invoice_paid
import com.a4a.g8invoicing.ui.shared.ScreenElement
import com.a4a.g8invoicing.ui.states.DocumentProductState
import com.a4a.g8invoicing.ui.states.DocumentState
import com.a4a.g8invoicing.ui.states.InvoiceState
import com.a4a.g8invoicing.ui.theme.AppColors
import org.jetbrains.compose.resources.painterResource


@Composable
fun DocumentBasicTemplateContent(
    document: DocumentState,
    onClickElement: (ScreenElement) -> Unit,
    onClickRestOfThePage: () -> Unit,
    screenWidth: Dp,
    productArray: List<DocumentProductState>?,
    prices: List<String>,
    selectedItem: ScreenElement? = null,
) {
    val pagePadding = 24.dp
    // Labels frozen at the document's creation locale. null = legacy doc → fallback
    // to current locale via `stringResource` inside each child template.
    val labels = rememberDocumentLabels(document.labelsSnapshot)

    // Avoid a one-frame flash where the template renders with the app's current locale
    // before the actual document state (with its frozen labels) arrives from the DB.
    // We keep an empty white page of the same dimensions so layout doesn't jump.
    // Paper background is `documentPaper` (fixed white in both themes) so what the
    // user sees on screen matches what the PDF exports, dark mode or not.
    if (document.documentId == null) {
        Box(
            modifier = Modifier
                .width(screenWidth)
                .padding(pagePadding)
                .background(AppColors.documentPaper)
                .heightIn(min = screenWidth * 1.28f)
        )
        return
    }

    // Force dark ink on the white paper regardless of the surrounding theme.
    // Without this, text styles that inherit LocalContentColor (Typography's
    // textForDocuments* families set no color) would render off-white in dark
    // mode and disappear against the fixed-white paper.
    CompositionLocalProvider(LocalContentColor provides AppColors.documentInk) {
        Box(
            modifier = Modifier
                .width(screenWidth)
                .padding(
                    start = pagePadding,
                    top = pagePadding,
                    bottom = pagePadding,
                    end = pagePadding
                )
                .background(AppColors.documentPaper)
                .heightIn(min = screenWidth * 1.28f)
                .customCombinedClickable(
                    onClick = {
                        onClickRestOfThePage()
                    }
                )
            //.aspectRatio(1f / 1.414f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        top = 30.dp,
                        bottom = 20.dp,
                        end = 20.dp
                    )
                    .background(AppColors.documentPaper)
            ) {

            DocumentBasicTemplateHeader(document, onClickElement, selectedItem, labels)

            if (!document.reference?.text.isNullOrEmpty()) {
                document.reference?.let {
                    Spacer(Modifier.height(26.dp))
                    if (it.text.isNotEmpty())
                        DocumentBasicTemplateReference(
                            it.text,
                            onClickElement,
                            selectedItem,
                            labels,
                        )
                }
            }
            if (!document.freeField?.text.isNullOrEmpty()) {
                document.freeField?.let {
                    if (!document.reference?.text.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                    } else Spacer(Modifier.height(10.dp))
                    if (it.text.isNotEmpty())
                        DocumentBasicTemplateFreeField(
                            it.text,
                            onClickElement,
                            selectedItem
                        )
                }
            }

            if (document.freeField?.text.isNullOrEmpty() && document.reference?.text.isNullOrEmpty())
                Spacer(Modifier.height(20.dp))
            else Spacer(Modifier.height(10.dp))

            Box(
            ) {
                Column(
                    Modifier
                        .getBorder(ScreenElement.DOCUMENT_PRODUCT, selectedItem) // for selection
                        .customCombinedClickable(
                            onClick = {
                                onClickElement(ScreenElement.DOCUMENT_PRODUCT)
                            },
                            onLongClick = {
                            }
                        )
                        .fillMaxWidth()
                ) {
                    if (!productArray.isNullOrEmpty()) {
                        // For docs created before 1.8 (showCurrencyAndAutoTaxColumn = false),
                        // keep the historical always-visible tax column so an
                        // existing invoice re-opened after the update looks
                        // identical to when it was issued. Post-1.8 docs
                        // dynamically hide the column when no line has a rate.
                        val displayTaxColumn = !document.showCurrencyAndAutoTaxColumn ||
                            productArray.any { it.taxRate != null }
                        DocumentBasicTemplateProductsTable(
                            productArray,
                            currencyCode = document.currency.text.ifEmpty { "EUR" },
                            formatLocale = document.formatLocale,
                            displayTaxColumn = displayTaxColumn,
                            labels = labels,
                            hideLinkedSourceHeaders =
                                (document as? InvoiceState)?.hideLinkedSourceHeaders == true,
                            hideOtherLinesHeader =
                                (document as? InvoiceState)?.hideOtherLinesHeader == true,
                            otherLinesLabelOverride =
                                (document as? InvoiceState)?.otherLinesLabel,
                        )
                    }
                }
                if (document is InvoiceState && document.paymentStatus == 2) {
                    Image(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(100.dp),
                        painter = painterResource(Res.drawable.img_paid),
                        contentDescription = documentLabel(labels, "invoice_paid", Res.string.invoice_paid),
                    )
                }
            }
            DocumentBasicTemplateTotalPrices(document, prices, labels)

            DocumentBasicTemplateFooter(
                document,
                onClickElement = { onClickElement(ScreenElement.DOCUMENT_FOOTER) },
                labels = labels,
            )
            }
        }
    }
}
