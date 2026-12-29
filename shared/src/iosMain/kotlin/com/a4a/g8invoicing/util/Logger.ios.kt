package com.a4a.g8invoicing.util

// iOS console log — picked up by the Xcode debug console. Not persisted,
// which matches the Android Log.d behaviour (DEBUG only, filtered out in
// release builds via proguard on Android; on iOS the call just no-ops in
// terms of user-visible impact).
actual fun logDebug(tag: String, message: String) {
    println("[$tag] $message")
}
