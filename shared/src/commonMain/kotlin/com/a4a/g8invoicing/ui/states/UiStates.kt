package com.a4a.g8invoicing.ui.states

data class InvoicesUiState(
    val documentStates: List<InvoiceState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingDeliveryNotes: Boolean = false,
    val createdCreditNoteId: Long? = null,
    val createdCorrectedInvoiceId: Long? = null,
)

data class DeliveryNotesUiState(
    val deliveryNoteStates: List<DeliveryNoteState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingDeliveryNotes: Boolean = false,
    val createdInvoiceId: Long? = null
)

data class SalesOrdersUiState(
    val salesOrderStates: List<SalesOrderState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingSalesOrders: Boolean = false,
    val createdInvoiceId: Long? = null,
    val createdDeliveryNoteId: Long? = null,
)

// ---- Dashboard ---------------------------------------------------------

data class DashboardUiState(
    // True while the "core" fetch (invoices) is in flight — gates the
    // Factures and Produits tabs' overlay spinner.
    val isLoading: Boolean = true,
    // Statements-tab fetch (BL + devis + BC + avoirs) is deliberately lazy
    // so switching to the Dashboard doesn't block on data most users never
    // look at. True once the user visits the Relevé tab until the second
    // combined flow emits.
    val isStatementsLoading: Boolean = false,
    val currencyCode: String = "EUR",
    val formatLocale: String? = null,
    val invoicesTab: DashboardInvoicesUiState = DashboardInvoicesUiState(),
    val productsTab: DashboardProductsUiState = DashboardProductsUiState(),
    val statementsTab: DashboardStatementsUiState = DashboardStatementsUiState(),
)

data class DashboardInvoicesUiState(
    val totalSalesAmount: com.ionspin.kotlin.bignum.decimal.BigDecimal = com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO,
    val totalSalesCount: Int = 0,
    val paidAmount: com.ionspin.kotlin.bignum.decimal.BigDecimal = com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO,
    val paidCount: Int = 0,
    val toPayAmount: com.ionspin.kotlin.bignum.decimal.BigDecimal = com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO,
    val toPayCount: Int = 0,
    val lateAmount: com.ionspin.kotlin.bignum.decimal.BigDecimal = com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO,
    val lateCount: Int = 0,
    val monthlyRows: List<DashboardMonthRow> = emptyList(),
    // 12-point TTC-sum series across the window (oldest → newest), used by the
    // chart under the per-month list. Same shape as the Produits series so the
    // same LineChart renders both.
    val salesSeries: List<DashboardProductMonthlyAmount> = emptyList(),
    // Current window shown by the Factures tab — defaults to the rolling
    // 12-month view, overridable to a specific calendar year via the
    // dropdown that replaced the "12 derniers mois" header.
    val selectedPeriod: DashboardPeriod = DashboardPeriod.Rolling12,
    // Distinct calendar years with ≥1 invoice; drives the dropdown items.
    // Sorted newest-first.
    val availableYears: List<Int> = emptyList(),
)

sealed class DashboardPeriod {
    data object Rolling12 : DashboardPeriod()
    data class Year(val year: Int) : DashboardPeriod()
}

data class DashboardMonthRow(
    // "2026-10" — key for ordering/grouping only, not shown.
    val yearMonth: String,
    // "Octobre 2026" — localised, ready for display.
    val monthLabel: String,
    // "2026" — used to break the section header above the first row of a year.
    val yearLabel: String,
    val totalAmount: com.ionspin.kotlin.bignum.decimal.BigDecimal,
    val paidCount: Int,
    // SENT + REMINDED + LATE — anything emitted and not yet marked paid.
    val pendingCount: Int,
)

// ---- Dashboard — Produits ---------------------------------------------

// #43 — the Produits tab shows either turnover or quantity depending on the
// user's pick. Same top-list layout, same chart, just swapped series /
// column values.
enum class ProductSummaryMode { BY_AMOUNT, BY_QUANTITY }

// Compound identity for product aggregation: a name sold under two units
// (e.g. tomatoes at kg AND at piece) splits into two distinct series so
// summing quantities doesn't mix grams with kilos. Null [unit] represents
// invoices that left the field blank. Display label is computed in the UI
// so the "(unit)" suffix only shows up when the name is ambiguous across
// keys — a unique name reads as its bare value.
data class ProductKey(val name: String, val unit: String?)

data class DashboardProductsUiState(
    val isEmpty: Boolean = true,
    // Flat list used by the chart's (name, unit) picker. Includes every
    // (name, unit) pair that landed on a paid invoice in the last 12 months.
    val allProductKeys: List<ProductKey> = emptyList(),
    // Key charted by default — the top earner across the 12-month window.
    // Null when there's nothing to show.
    val defaultProductKey: ProductKey? = null,
    // Top products — ordered amount desc — for the user-picked period (month
    // or year). Each line is one (name, unit) bucket, so a product sold
    // under two units produces two lines.
    val topProducts: List<DashboardProductLine> = emptyList(),
    // Period powering the top-products list. Defaults to the current calendar
    // month at VM init; the dropdown lets the user switch to a previous
    // month or a whole year — same picker contract as the Relevé tab.
    val selectedPeriod: DashboardStatementsPeriod = DashboardStatementsPeriod.Month(1970, 1),
    val availablePeriods: List<DashboardStatementsPeriod> = emptyList(),
    // 12-point series keyed by (name, unit). Each list is 12 entries, oldest
    // first, newest last. Field name is `amount` on the row type for
    // historical reasons; in BY_QUANTITY mode the UI reads
    // [quantitySeriesByProduct] instead, which carries a quantity sum in
    // the same slot.
    val seriesByProduct: Map<ProductKey, List<DashboardProductMonthlyAmount>> = emptyMap(),
    // Parallel 12-point series — quantity sum per month per (name, unit).
    val quantitySeriesByProduct: Map<ProductKey, List<DashboardProductMonthlyAmount>> = emptyMap(),
)

data class DashboardProductLine(
    val name: String,
    val amount: com.ionspin.kotlin.bignum.decimal.BigDecimal,
    // Units sold in the picked period (see #43). Null when the invoices
    // that went into [amount] carried no quantity at all — shouldn't happen
    // in practice (quantity defaults to BigDecimal.ONE) but keeps the
    // caller honest.
    val quantity: com.ionspin.kotlin.bignum.decimal.BigDecimal =
        com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO,
    // Most-frequent unit label (`h`, `kg`, `pcs`, ...) across the invoices
    // that fed this line. Null when none of them specified a unit. Taking
    // the mode is safer than first-seen when the same product shipped
    // under different units in different invoices.
    val unit: String? = null,
)

data class DashboardProductMonthlyAmount(
    val yearMonth: String,
    val monthLabel: String,
    val amount: com.ionspin.kotlin.bignum.decimal.BigDecimal,
)

// ---- Dashboard — Relevé -----------------------------------------------

// #43 — Relevé tab can group either by client·e (default) or by date.
// Switching stays UI state: no VM round-trip, the by-date view flattens
// the existing clients list and re-buckets its rows per day/month.
enum class StatementsViewMode { BY_CLIENT, BY_DATE }

data class DashboardStatementsUiState(
    val clients: List<DashboardClientStatement> = emptyList(),
    // Period the accordion is currently filtered on. Defaults to the current
    // month at VM init; the dropdown at the top of the Relevé tab lets the
    // user switch to a previous month or a whole year.
    val selectedPeriod: DashboardStatementsPeriod = DashboardStatementsPeriod.Month(1970, 1),
    // Months + Year rolls going from today back to the first doc date,
    // oldest-first drops off the list. Drives the dropdown items.
    val availablePeriods: List<DashboardStatementsPeriod> = emptyList(),
)

data class DashboardClientStatement(
    // Display name — "Prénom Nom" or "Société" depending on the client type.
    val displayName: String,
    // First non-blank email captured across the client's docs — rendered as
    // the subtitle under the name on the card. Null when the client has no
    // email on file.
    val email: String? = null,
    val invoices: List<DashboardStatementRow> = emptyList(),
    val creditNotes: List<DashboardStatementRow> = emptyList(),
    val deliveryNotes: List<DashboardStatementRow> = emptyList(),
    val salesOrders: List<DashboardStatementRow> = emptyList(),
    val quotes: List<DashboardStatementRow> = emptyList(),
)

sealed class DashboardStatementsPeriod {
    data class Month(val year: Int, val monthNumber: Int) : DashboardStatementsPeriod()
    data class Year(val year: Int) : DashboardStatementsPeriod()
}

data class DashboardStatementRow(
    val docId: Int,
    val number: String,
    // "dd/MM/yyyy" — raw as-stored, display layer can reformat if needed.
    val date: String,
    val totalAmount: com.ionspin.kotlin.bignum.decimal.BigDecimal,
    // Lowercased tag name (e.g. "paid", "late") for colour mapping. Nullable
    // for BL/Devis rows that predate the tagging module.
    val tagName: String? = null,
)

data class QuotesUiState(
    val quoteStates: List<QuoteState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingQuotes: Boolean = false,
    val createdInvoiceId: Long? = null
)

data class CreditNotesUiState(
    val documentStates: List<CreditNoteState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingCreditNotes: Boolean = false
)

data class ProductsUiState(
    val products: List<ProductState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingProducts: Boolean = false
)

data class ClientsOrIssuerUiState(
    val clientsOrIssuerList: List<ClientOrIssuerState> = listOf(),
    val userMessages: List<Message> = listOf(),
    val isFetchingClientsOrIssuers: Boolean = false
)
