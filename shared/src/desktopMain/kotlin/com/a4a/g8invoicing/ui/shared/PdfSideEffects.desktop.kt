package com.a4a.g8invoicing.ui.shared

import com.a4a.g8invoicing.ui.states.DocumentState

// Desktop stub — #52 scope stays Android-only (no SAF equivalent on JVM
// desktop; the user-side export folder concept isn't exposed there yet).
actual object PdfSideEffects {
    actual fun countMatchingPdfs(documents: List<DocumentState>): Int = 0
    actual fun deleteMatchingPdfs(documents: List<DocumentState>): Int = 0
}
