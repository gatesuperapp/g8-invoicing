package com.a4a.g8invoicing.ui.shared

import com.a4a.g8invoicing.ui.states.DocumentState

// iOS stub — #52 matching the Android custom-SAF-folder scope. No PDF export
// path lives here yet, so there's nothing on disk to match against.
actual object PdfSideEffects {
    actual fun countMatchingPdfs(documents: List<DocumentState>): Int = 0
    actual fun deleteMatchingPdfs(documents: List<DocumentState>): Int = 0
}
