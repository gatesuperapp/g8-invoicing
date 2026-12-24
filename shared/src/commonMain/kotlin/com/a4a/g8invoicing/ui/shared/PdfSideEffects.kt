package com.a4a.g8invoicing.ui.shared

import com.a4a.g8invoicing.ui.states.ClientOrIssuerState
import com.a4a.g8invoicing.ui.states.DocumentState

/**
 * Minimal side-effects contract for PDFs sitting on the file system alongside
 * the DB docs. Only the Android custom-SAF-folder path has real work to do:
 * users pick a sync folder they don't want silently cleared when the backing
 * docs are deleted (see #52). Other platforms (iOS, Desktop) and Android's
 * MediaStore default folder are out of scope; actuals there return 0 so the
 * calling UI gracefully skips the modal.
 */
expect object PdfSideEffects {
    fun countMatchingPdfs(documents: List<DocumentState>): Int
    fun deleteMatchingPdfs(documents: List<DocumentState>): Int
}

// Stem of the PDF filename for a given document — the `{number}-{yyyy.mm.dd}-{CLIENT}`
// prefix that both plain and Factur-X exports share (jvmMain PdfGeneratorImpl
// appends `.pdf` and `-facturx.pdf` respectively). Duplicated here so
// commonMain callers can match files without pulling in iText.
fun pdfBaseStemFor(document: DocumentState): String {
    val docNumber = sanitizeForPdfFileName(document.documentNumber.text).ifBlank { "document" }
    val date = formatPdfFileDate(document.documentDate)
    val client = buildPdfClientSegment(document.documentClient)
    return listOfNotNull(docNumber, date, client).joinToString("-")
}

// Regex matching every PDF filename tied to a given stem:
// `{stem}.pdf`, `{stem}-facturx.pdf`, plus each `_N` keep-both variant (our
// convention) or ` (N)` MediaStore-auto-suffix variant (legacy exports on
// Downloads/g8 before #51 landed).
fun pdfVariantsRegexForStem(stem: String): Regex =
    Regex("^${Regex.escape(stem)}(?:-facturx)?(?:_\\d+| \\(\\d+\\))?\\.pdf$")

private fun sanitizeForPdfFileName(value: String): String =
    value.trim()
        .replace(Regex("""[/\\:*?"<>|]"""), "")
        .replace(Regex("""\s+"""), "-")

private fun formatPdfFileDate(rawDate: String): String? {
    val parts = rawDate.substringBefore(" ").split("/")
    if (parts.size != 3) return null
    val (dd, mm, yyyy) = parts
    if (dd.length != 2 || mm.length != 2 || yyyy.length != 4) return null
    return "$yyyy.$mm.$dd"
}

private fun buildPdfClientSegment(client: ClientOrIssuerState?): String? {
    if (client == null) return null
    val first = client.firstName?.text?.trim().orEmpty()
    val last = client.name.text.trim()
    val display: String = when {
        last.length > 30 -> last.take(30)
        first.isNotEmpty() && last.isNotEmpty() -> "$last ${first.take(1)}"
        last.isNotEmpty() -> last
        else -> first
    }
    return sanitizeForPdfFileName(display.uppercase()).ifEmpty { null }
}
