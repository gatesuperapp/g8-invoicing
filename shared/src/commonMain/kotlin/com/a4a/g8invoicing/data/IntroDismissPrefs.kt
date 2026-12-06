package com.a4a.g8invoicing.data

import com.russhwolf.settings.Settings

/**
 * Per-screen "intro card dismissed?" boolean. The user closes the intro
 * header block with an X; it stops appearing until they reopen it via
 * the ⓘ action in the TopBar. Keys are intentionally opaque strings
 * (not an enum) so screens can add their own without touching this file.
 */
class IntroDismissPrefs(private val settings: Settings = Settings()) {
    fun isDismissed(key: String): Boolean =
        settings.getBoolean("intro_dismissed_$key", false)

    fun setDismissed(key: String, dismissed: Boolean) {
        settings.putBoolean("intro_dismissed_$key", dismissed)
    }

    companion object {
        const val KEY_INFO = "info"
        const val KEY_ACCOUNT = "account"
        const val KEY_GSTORE = "gstore"
        const val KEY_PREMIUM = "premium"
    }
}
