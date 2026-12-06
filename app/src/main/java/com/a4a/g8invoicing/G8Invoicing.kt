package com.a4a.g8invoicing

import android.app.Application
import androidx.annotation.StringRes
import com.a4a.g8invoicing.data.RestoreManager
import com.a4a.g8invoicing.di.appModule
import com.a4a.g8invoicing.pdf.PdfFolderRepository
import com.a4a.g8invoicing.ui.shared.AndroidPdfContext
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class G8Invoicing : Application() {
    companion object {
        lateinit var instance: G8Invoicing private set
    }

    override fun onCreate() {
        // Snapshot the raw system region BEFORE anything (Koin, LocaleManager)
        // can call Locale.setDefault(). On Android 13+ Locale.Category.FORMAT
        // reflects Settings → System → Languages → Regional preferences → Region,
        // which is what we want to gate on (independent of the UI language the
        // user picked). Resources.getSystem().configuration.locales only carries
        // the Language picker choice — not the Region setting.
        SystemRegionSnapshot.formatCountry =
            java.util.Locale.getDefault(java.util.Locale.Category.FORMAT).country

        super.onCreate()
        instance = this

        // Pending-import must run BEFORE startKoin: SQLDelight opens the DB
        // lazily via the driver, but any code that reaches for the file after
        // this point would race the swap. Running here means Koin/SQLDelight
        // sees whatever landed post-restore as the sole reality.
        RestoreManager.applyPendingRestoreIfAny(this)

        startKoin {
            androidLogger()
            androidContext(this@G8Invoicing)
            modules(appModule)
        }

        // Seed the KMP-side Context holder once, with the application context.
        // Historically ExportPdfPlatform / ExportCiiPlatform set this lazily
        // from a LaunchedEffect — fine for the invoice/BL export flows that
        // only need the file manager AFTER landing on those screens, but the
        // Dashboard's CSV export fires on a direct button tap without ever
        // routing through a PDF composable, which left the holder null and
        // crashed on first click. Application context is safe to hold here —
        // no activity leak, lives as long as the process.
        AndroidPdfContext.context = applicationContext

        // Wire the custom-PDF-folder provider to the Koin-injected
        // PdfFolderRepository. PdfFileManager can't take a Koin dep via
        // its no-arg actual constructor, so we route through this
        // thunk — null return means "no custom folder, use MediaStore".
        val pdfFolderRepo: PdfFolderRepository = GlobalContext.get().get()
        AndroidPdfContext.customPdfFolderUriProvider = { pdfFolderRepo.getFolderUri() }
    }
}

/** Frozen at Application.onCreate — see [G8Invoicing.onCreate]. */
object SystemRegionSnapshot {
    var formatCountry: String = ""
        internal set
}

// Used to access R.strings from any class
object Strings {
    fun get(@StringRes stringRes: Int, vararg formatArgs: Any = emptyArray()): String {
        return G8Invoicing.instance.getString(stringRes, *formatArgs)
    }
}
