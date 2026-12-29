package com.a4a.g8invoicing.ui.screens.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.a4a.g8invoicing.shared.resources.Res
import com.a4a.g8invoicing.shared.resources.document_products_other_lines
import com.a4a.g8invoicing.shared.resources.document_table_description
import com.a4a.g8invoicing.shared.resources.document_table_quantity
import com.a4a.g8invoicing.shared.resources.document_table_tax_rate
import com.a4a.g8invoicing.shared.resources.document_table_total_price_without_tax
import com.a4a.g8invoicing.shared.resources.document_table_unit
import com.a4a.g8invoicing.shared.resources.document_table_unit_price_without_tax
import com.a4a.g8invoicing.ui.states.DocumentProductState
import com.a4a.g8invoicing.ui.theme.textForDocuments
import com.a4a.g8invoicing.ui.theme.textForDocumentsBold
import com.a4a.g8invoicing.data.formatAmount
import com.a4a.g8invoicing.data.setScale
import com.a4a.g8invoicing.data.stripTrailingZeros
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import org.jetbrains.compose.resources.stringResource

// We use leftBorder, rightBorder, BottomBorder & TopBorder, because if we used simple "border"
// and apply it to the rows, borders would be doubled (except on top, left and right)
// It would give a thicker border in the table middle, we don't want that

val borderWidth = 0.7.dp

@Composable
fun DocumentBasicTemplateProductsTable(
    products: List<DocumentProductState>,
    currencyCode: String = "EUR",
    formatLocale: String? = null,
    displayTaxColumn: Boolean = true,
    labels: Map<String, String>? = null,
    // Invoice-level toggle: when true, skip every "BL001 - date" grouping row
    // but keep every product row.
    hideLinkedSourceHeaders: Boolean = false,
    // Independent toggle for the "Autres lignes" header on grouped invoices
    // (free-standing rows alongside BL groups). Separate from the BL headers
    // so the two can be hidden independently.
    hideOtherLinesHeader: Boolean = false,
    // Per-invoice override for the "Autres lignes" label (null → strings.xml
    // default).
    otherLinesLabelOverride: String? = null,
) {
    val displayUnitColumn = products.any { !it.unit?.text.isNullOrEmpty() }

    // Fixed column weights that sum to the same total regardless of which
    // optional columns (unit, tax) are shown. The description column soaks
    // up whatever the hidden columns would have taken.
    val quantityColumnWeight = .16f
    val unitColumnWeight = .23f
    val taxColumnWeight = .15f
    val unitPriceColumnWeight = .25f
    val totalPriceColumnWeight = .275f
    val descriptionColumnWeight =
        (if (displayUnitColumn) .625f else .855f) +
        (if (displayTaxColumn) 0f else taxColumnWeight)
    val linkedNoteColumnWeight = 1f

    TitleRows(
        descriptionColumnWeight,
        quantityColumnWeight,
        unitColumnWeight,
        taxColumnWeight,
        unitPriceColumnWeight,
        totalPriceColumnWeight,
        displayUnitColumn,
        displayTaxColumn,
        labels,
    )

    val linkedDeliveryNotes = getLinkedDeliveryNotes(products)

    if (linkedDeliveryNotes.isNotEmpty()) {
        linkedDeliveryNotes.forEach { docNumberAndDate ->
            val isOtherLines = docNumberAndDate.first.isNullOrEmpty()
            val hideThisHeader = if (isOtherLines) hideOtherLinesHeader else hideLinkedSourceHeaders
            if (!hideThisHeader) {
                LinkedDeliveryNoteRow(
                    linkedNoteColumnWeight = linkedNoteColumnWeight,
                    docNumberAndDate = docNumberAndDate,
                    otherLinesLabelOverride = otherLinesLabelOverride,
                )
            }
            DocumentProductsRows(
                products.filter { it.linkedDocNumber == docNumberAndDate.first },
                descriptionColumnWeight,
                quantityColumnWeight,
                unitColumnWeight,
                taxColumnWeight,
                unitPriceColumnWeight,
                totalPriceColumnWeight,
                displayUnitColumn,
                displayTaxColumn,
                currencyCode,
                formatLocale,
            )
        }
    } else {
        DocumentProductsRows(
            products,
            descriptionColumnWeight,
            quantityColumnWeight,
            unitColumnWeight,
            taxColumnWeight,
            unitPriceColumnWeight,
            totalPriceColumnWeight,
            displayUnitColumn,
            displayTaxColumn,
            currencyCode,
            formatLocale,
        )
    }
}

@Composable
fun TitleRows(
    descriptionColumnWeight: Float,
    quantityColumnWeight: Float,
    unitColumnWeight: Float,
    taxColumnWeight: Float,
    unitPriceColumnWeight: Float,
    totalPriceColumnWeight: Float,
    displayUnitColumn: Boolean,
    displayTaxColumn: Boolean = true,
    labels: Map<String, String>? = null,
) {
    Row(
        Modifier
            .topBorder(borderWidth, Color.LightGray)
            .fillMaxWidth()
            .height(IntrinsicSize.Min), // without it we can't add fillMaxHeight to columns
        horizontalArrangement = Arrangement.End
    ) {
        TableCell(
            text = documentLabel(labels, "document_table_description", Res.string.document_table_description),
            weight = descriptionColumnWeight,
            alignEnd = false,
            isBold = true
        )
        TableCell(
            text = documentLabel(labels, "document_table_quantity", Res.string.document_table_quantity),
            weight = quantityColumnWeight,
            alignEnd = true,
            isBold = true
        )
        if (displayUnitColumn) {
            TableCell(
                text = documentLabel(labels, "document_table_unit", Res.string.document_table_unit),
                weight = unitColumnWeight,
                alignEnd = true,
                isBold = true
            )
        }

        if (displayTaxColumn) {
            TableCell(
                text = documentLabel(labels, "document_table_tax_rate", Res.string.document_table_tax_rate),
                weight = taxColumnWeight,
                alignEnd = true,
                isBold = true
            )
        }
        TableCell(
            text = documentLabel(labels, "document_table_unit_price_without_tax", Res.string.document_table_unit_price_without_tax),
            weight = unitPriceColumnWeight,
            alignEnd = true,
            isBold = true
        )
        TableCell(
            text = documentLabel(labels, "document_table_total_price_without_tax", Res.string.document_table_total_price_without_tax),
            weight = totalPriceColumnWeight,
            alignEnd = true,
            isBold = true
        )
    }
}

fun getLinkedDeliveryNotes(products: List<DocumentProductState>): MutableList<Pair<String?, String?>> {
    val linkedDeliveryNotes: MutableList<Pair<String?, String?>> = mutableListOf()

    if (products.any { !it.linkedDocNumber.isNullOrEmpty() }) {
        products.map { it.linkedDocNumber }.distinct().forEach { docNumber ->
            linkedDeliveryNotes.add(
                Pair(
                    docNumber,
                    products.firstOrNull { it.linkedDocNumber == docNumber }?.linkedDate
                )
            )
        }
    }
    return linkedDeliveryNotes
}

@Composable
fun LinkedDeliveryNoteRow(
    linkedNoteColumnWeight: Float,
    docNumberAndDate: Pair<String?, String?>,
    otherLinesLabelOverride: String? = null,
) {
    val docNumber = docNumberAndDate.first
    val text = if (docNumber.isNullOrEmpty()) {
        otherLinesLabelOverride?.takeIf { it.isNotEmpty() }
            ?: stringResource(Res.string.document_products_other_lines)
    } else {
        docNumber + " - " + docNumberAndDate.second?.substringBefore(" ")
    }
    Row(
        Modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        TableCell(
            text = text,
            weight = linkedNoteColumnWeight,
            alignEnd = false,
            isBold = true
        )
    }
}


@Composable
fun DocumentProductsRows(
    tableData: List<DocumentProductState>,
    descriptionColumnWeight: Float,
    quantityColumnWeight: Float,
    unitColumnWeight: Float,
    taxColumnWeight: Float,
    unitPriceColumnWeight: Float,
    totalPriceColumnWeight: Float,
    displayUnitColumn: Boolean,
    displayTaxColumn: Boolean = true,
    currencyCode: String = "EUR",
    formatLocale: String? = null,
) {
    tableData.forEach { data ->
        if (data.freeText != null) {
            // Free-text block: one row that merges every column and renders
            // the text left-aligned, matching the "FACT0001 - BL001" linked
            // row visual. An empty string still renders as a merged (blank)
            // row so clearing the text in the editor doesn't fall back to
            // the regular product columns.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TableCell(
                    text = data.freeText?.text.orEmpty(),
                    weight = 1f,
                    alignEnd = false,
                )
            }
            return@forEach
        }

        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),// without it we can't add fillMaxHeight to columns
            horizontalArrangement = Arrangement.End
        ) {
            TableCell(
                text = data.name.text,
                weight = descriptionColumnWeight,
                alignEnd = false,
                subText = data.description?.text
            )
            TableCell(
                text = data.quantity.stripTrailingZeros().toPlainString().replace(".", ",") + " ",
                weight = quantityColumnWeight,
                alignEnd = true
            )

            if (displayUnitColumn) {
                TableCell(
                    text = if (!data.unit?.text.isNullOrEmpty()) data.unit?.text!! else " - ",
                    weight = unitColumnWeight,
                    alignEnd = true
                )
            }

            if (displayTaxColumn) {
                TableCell(
                    text = data.taxRate?.let { "${it.stripTrailingZeros().toPlainString().replace(".", ",")}%" }
                        ?: " - ",
                    weight = taxColumnWeight,
                    alignEnd = true
                )
            }
            TableCell(
                text = data.priceWithoutTax?.let { formatAmount(it, currencyCode, formatLocale) } ?: "",
                weight = unitPriceColumnWeight,
                alignEnd = true
            )
            TableCell(
                text = data.priceWithoutTax?.let { formatAmount(it * data.quantity, currencyCode, formatLocale) } ?: "",
                weight = totalPriceColumnWeight,
                alignEnd = true
            )

            Spacer(Modifier.padding(bottom = 2.dp))
        }
    }
}


@Composable
fun RowScope.TableCell(
    text: String,
    weight: Float = .22f, // Width of all the cells except the first row ones
    alignEnd: Boolean,
    subText: String? = null,
    isBold: Boolean = false,
) {
    Column(
        modifier = Modifier
            .bottomBorder(borderWidth, Color.LightGray)
            .rightBorder(borderWidth, Color.LightGray)
            .leftBorder(borderWidth, Color.LightGray)
            .weight(weight)
            .padding(
                top = if (isBold) 4.dp else 2.dp,
                bottom = if (isBold) 4.dp else 2.dp,
                start = 4.dp,
                end = 4.dp
            )
            .fillMaxHeight(),
        horizontalAlignment = if (alignEnd) {
            Alignment.End
        } else Alignment.Start
    ) {
        Text(
            text = text,
            style = if (isBold) MaterialTheme.typography.textForDocumentsBold
            else MaterialTheme.typography.textForDocuments,
            // have to specify it (in addition to column alignment)
            // because without it, multilines text aren't aligned
            textAlign = if (alignEnd) TextAlign.Right else TextAlign.Start,
        )
        if (!subText.isNullOrEmpty()) {
            Text(
                modifier = Modifier.padding(top = 2.dp),
                text = subText,
                style = MaterialTheme.typography.textForDocuments,
                fontStyle = FontStyle.Italic
                // maxLines = 1
            )
        }
        //  Spacer(Modifier.padding(2.dp))
        // Spacer avoids subtext to be cut in half horizontally (due to column weight, don't know why)
    }
}

fun Modifier.topBorder(strokeWidth: Dp, color: Color) = composed(
    factory = {
        val density = LocalDensity.current
        val strokeWidthPx = density.run { strokeWidth.toPx() }

        Modifier.drawBehind {
            val width = size.width

            drawLine(
                color = color,
                start = Offset(x = 0f, y = 0f),
                end = Offset(x = width, y = 0f),
                strokeWidth = strokeWidthPx
            )
        }
    }
)

fun Modifier.bottomBorder(strokeWidth: Dp, color: Color) = composed(
    factory = {
        val density = LocalDensity.current
        val strokeWidthPx = density.run { strokeWidth.toPx() }

        Modifier.drawBehind {
            val width = size.width
            val height = size.height - strokeWidthPx / 2

            drawLine(
                color = color,
                start = Offset(x = 0f, y = height),
                end = Offset(x = width, y = height),
                strokeWidth = strokeWidthPx
            )
        }
    }
)

fun Modifier.rightBorder(strokeWidth: Dp, color: Color) = composed(
    factory = {
        val density = LocalDensity.current
        val strokeWidthPx = density.run { strokeWidth.toPx() }

        Modifier.drawBehind {
            val width = size.width
            val height = size.height - strokeWidthPx / 2

            drawLine(
                color = color,
                start = Offset(x = width, y = 0f),
                end = Offset(x = width, y = height),
                strokeWidth = strokeWidthPx
            )
        }
    }
)

fun Modifier.leftBorder(strokeWidth: Dp, color: Color) = composed(
    factory = {
        val density = LocalDensity.current
        val strokeWidthPx = density.run { strokeWidth.toPx() }

        Modifier.drawBehind {
            val height = size.height - strokeWidthPx / 2

            drawLine(
                color = color,
                start = Offset(x = 0f, y = 0f),
                end = Offset(x = 0f, y = height),
                strokeWidth = strokeWidthPx
            )
        }
    }
)
