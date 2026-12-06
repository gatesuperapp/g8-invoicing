package com.a4a.g8invoicing.ui.shared

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.a4a.g8invoicing.ui.states.DocumentState
import java.io.File

/**
 * Android Context holder for PDF operations. Also carries an optional
 * [customPdfFolderUriProvider] — when non-null and the provider returns a
 * Uri, PDFs are written into that SAF tree via ContentResolver instead of
 * the default MediaStore Download/g8 insert. Wired at application
 * startup by G8Invoicing.onCreate; falls back to the system default when
 * either the provider is null or the user hasn't picked a custom folder.
 */
object AndroidPdfContext {
    var context: Context? = null
    var customPdfFolderUriProvider: (() -> Uri?)? = null

    // Cache for last exported PDF URI (Android 10+)
    var lastExportedPdfUri: Uri? = null
    var lastExportedPdfFileName: String? = null
}

actual class PdfFileManager actual constructor() {
    private val context: Context
        get() = AndroidPdfContext.context ?: throw IllegalStateException("AndroidPdfContext.context must be set before using PdfFileManager")

    actual fun getTempFilePath(fileName: String): String {
        val cacheDir = File(context.cacheDir, "pdf_temp")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        return File(cacheDir, fileName).absolutePath
    }

    actual fun getFinalFilePath(fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+: return temp path, actual save happens in saveToFinalLocation
            getTempFilePath(fileName)
        } else {
            // Android 9 and below: use Downloads/g8
            val folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
            val directory = File(folder, "g8")
            if (!directory.exists()) directory.mkdirs()
            File(directory, fileName).absolutePath
        }
    }

    actual fun saveToFinalLocation(tempFilePath: String, finalFileName: String): String {
        val tempFile = File(tempFilePath)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val customUri = AndroidPdfContext.customPdfFolderUriProvider?.invoke()
            val targetUri = if (customUri != null) {
                writeToCustomFolder(customUri, tempFile, finalFileName)
            } else {
                writeToMediaStoreDownloads(tempFile, finalFileName)
            }
            AndroidPdfContext.lastExportedPdfUri = targetUri
            AndroidPdfContext.lastExportedPdfFileName = finalFileName
            tempFile.delete()
            finalFileName
        } else {
            // Android 9 and below: copy to Downloads/g8
            val destPath = getFinalFilePath(finalFileName)
            val destFile = File(destPath)
            if (destFile.exists()) destFile.delete()
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()
            destPath
        }
    }

    // Android 10+ writer — original path when the user hasn't picked a
    // custom folder. MediaStore auto-suffixes on name collision (e.g.
    // "F001 (1).pdf") so re-exporting doesn't clobber the previous PDF.
    private fun writeToMediaStoreDownloads(tempFile: File, finalFileName: String): Uri {
        val contentValues = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, finalFileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/g8")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IllegalStateException("MediaStore.insert returned null for $finalFileName")
        resolver.openOutputStream(uri)?.use { outputStream ->
            tempFile.inputStream().use { it.copyTo(outputStream) }
        }
        return uri
    }

    // Android 10+ writer — user picked a custom SAF folder. We overwrite
    // on same name (`findFile` + delete) so the behaviour matches the
    // MediaStore path's "replace the file for that invoice" when the user
    // re-exports. MediaStore would have auto-suffixed, but inside a user
    // folder they probably expect the newer PDF to replace the older one
    // for the same invoice number.
    private fun writeToCustomFolder(
        treeUri: Uri,
        tempFile: File,
        finalFileName: String,
    ): Uri {
        val tree = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalStateException("Custom PDF folder inaccessible: $treeUri")
        if (!tree.canWrite()) {
            throw IllegalStateException("No write permission on PDF folder (permission lost?)")
        }
        tree.findFile(finalFileName)?.delete()
        val target = tree.createFile("application/pdf", finalFileName)
            ?: throw IllegalStateException("Could not create $finalFileName in custom folder")
        context.contentResolver.openOutputStream(target.uri, "wt")?.use { outputStream ->
            tempFile.inputStream().use { it.copyTo(outputStream) }
        } ?: throw IllegalStateException("Could not open $finalFileName for writing")
        return target.uri
    }

    actual fun deleteTempFile(filePath: String) {
        File(filePath).delete()
    }

    actual fun loadAssetBytes(assetName: String): ByteArray? {
        return try {
            context.assets.open(assetName).use { it.readBytes() }
        } catch (_: Throwable) {
            null
        }
    }

    actual fun listSystemFontFiles(): List<String> {
        // Android bundles all system fonts under /system/fonts. We take every
        // Noto*/Roboto*/DroidSans* text face and rely on iText's FontSelector
        // to pick the one whose cmap covers each glyph — this mirrors what
        // Compose does on-device via the Android font fallback chain, so
        // preview and PDF end up drawing the same glyphs. Arabic lives under
        // NotoNaskh/NotoKufi/NotoNastaliq (not NotoSans*), Devanagari lives
        // under NotoSansDevanagari, Bengali under NotoSansBengali, etc.
        //
        // The denylist blocks faces that would either crash iText's parser
        // (COLR/CBDT colour glyphs) or hijack ordinary code points to draw
        // icons (Symbol* and vendor emoji faces map e.g. U+20BE Georgian
        // Lari to ϕ, which is how the wrong glyph reached the PDF earlier).
        return try {
            File("/system/fonts").listFiles { f ->
                if (!f.isFile || !f.canRead()) return@listFiles false
                val name = f.name
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext !in setOf("ttf", "otf", "ttc")) return@listFiles false
                val allowed = listOf("Noto", "Roboto", "DroidSans")
                if (!allowed.any { name.startsWith(it, ignoreCase = true) }) return@listFiles false
                val denied = listOf(
                    "NotoColorEmoji", "NotoEmoji",
                    "NotoSansSymbols", "NotoSansSymbols2",
                )
                if (denied.any { name.startsWith(it, ignoreCase = true) }) return@listFiles false
                true
            }?.map { it.absolutePath } ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    actual fun openOrShare(filePath: String) {
        val fileName = File(filePath).name
        val uri = getFileUri(fileName)

        uri?.let {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(it, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e("PdfFileManager", "Error opening PDF: ${e.message}")
            }
        }
    }

    fun getFileUri(fileName: String): Uri? {
        // Android 10+: use cached URI or search MediaStore
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (AndroidPdfContext.lastExportedPdfFileName == fileName && AndroidPdfContext.lastExportedPdfUri != null) {
                return AndroidPdfContext.lastExportedPdfUri
            }
            findMediaStoreUri(fileName)?.let { return it }
        }

        // Fallback: FileProvider for local files
        val file = File(getTempFilePath(fileName))
        if (file.exists()) {
            return try {
                FileProvider.getUriForFile(
                    context,
                    context.applicationContext.packageName + ".provider",
                    file
                )
            } catch (e: Exception) {
                Log.e("PdfFileManager", "Error getting FileProvider URI: ${e.message}")
                null
            }
        }
        return null
    }

    private fun findMediaStoreUri(fileName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null

        val projection = arrayOf(MediaStore.Downloads._ID)
        val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ?"
        val selectionArgs = arrayOf(fileName)

        context.contentResolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                return android.content.ContentUris.withAppendedId(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    id
                )
            }
        }
        return null
    }

    private fun deleteFromMediaStore(fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false

        val uri = findMediaStoreUri(fileName) ?: return false
        return try {
            context.contentResolver.delete(uri, null, null) > 0
        } catch (e: Exception) {
            Log.e("PdfFileManager", "Error deleting from MediaStore: ${e.message}")
            false
        }
    }
}

/**
 * Android implementation of PdfGenerator.
 * Delegates to shared PdfGeneratorImpl in jvmMain.
 */
actual class PdfGenerator actual constructor(
    private val strings: PdfStrings,
    private val fileManager: PdfFileManager
) {
    private val imageStorage = ImageStorage()
    private val impl = PdfGeneratorImpl(strings, fileManager, imageStorage)

    actual fun generatePdf(document: DocumentState): String {
        return impl.generatePdf(document)
    }

    actual fun generateFacturX(document: DocumentState, xmlBytes: ByteArray): String {
        return impl.generateFacturX(document, xmlBytes)
    }
}
