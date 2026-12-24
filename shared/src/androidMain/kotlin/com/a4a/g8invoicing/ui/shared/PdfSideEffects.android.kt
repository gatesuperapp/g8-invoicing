package com.a4a.g8invoicing.ui.shared

import com.a4a.g8invoicing.ui.states.DocumentState

/**
 * #52 — delegates to PdfFileManager's target-aware scan/delete helpers so
 * the same logic covers the SAF custom folder, MediaStore Download/g8, and
 * the legacy ≤API 28 Downloads/g8 File directory. One shared instance of
 * PdfFileManager is cheap (the real state lives in AndroidPdfContext).
 */
actual object PdfSideEffects {
    actual fun countMatchingPdfs(documents: List<DocumentState>): Int {
        val fm = PdfFileManager()
        return documents.sumOf { doc ->
            fm.listFilesInTargetMatching(pdfVariantsRegexForStem(pdfBaseStemFor(doc))).size
        }
    }

    actual fun deleteMatchingPdfs(documents: List<DocumentState>): Int {
        val fm = PdfFileManager()
        return documents.sumOf { doc ->
            fm.deleteFilesInTargetMatching(pdfVariantsRegexForStem(pdfBaseStemFor(doc)))
        }
    }
}
