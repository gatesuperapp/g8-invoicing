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

    // #51/#52 — target-aware conflict detection + deletion. The "target" is
    // whichever location the next PDF write would land in:
    //   • picked SAF custom folder (any API, when the user chose one in
    //     Mon Compte → Dossier PDF),
    //   • MediaStore Download/g8 (API ≥ 29 fallback),
    //   • legacy Downloads/g8 File directory (API ≤ 28 fallback).
    // All three are scanned by the same regex; callers don't care which
    // backend holds the files. Variant regex also matches the MediaStore
    // auto-suffix format " (N)" so re-exports that pre-date this refactor
    // still get surfaced.

    fun hasCustomPdfFolder(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            AndroidPdfContext.customPdfFolderUriProvider?.invoke() != null

    // Name-based variant list for the #51 export flow. Matches `{base}.pdf`,
    // `{base}_N.pdf` (our new keep-both format), and `{base} (N).pdf`
    // (MediaStore's native auto-suffix format, left behind by past exports).
    fun listVariantsInTarget(fileName: String): List<String> {
        val base = fileName.removeSuffix(".pdf")
        return scanTarget(Regex("^${Regex.escape(base)}(?:_\\d+| \\(\\d+\\))?\\.pdf$"))
    }

    // Compute the next unused `{base}_N.pdf`. The underscore format is the
    // canonical keep-both name for the current target, picked over
    // MediaStore's `{base} (N).pdf` so file managers that sort
    // lexicographically keep siblings grouped by base.
    fun nextVariantNameInTarget(fileName: String): String {
        val base = fileName.removeSuffix(".pdf")
        val existing = listVariantsInTarget(fileName)
        val suffixRegex = Regex("^${Regex.escape(base)}(?:_(\\d+)| \\((\\d+)\\))\\.pdf$")
        val maxN = existing.mapNotNull { name ->
            suffixRegex.matchEntire(name)?.let { m ->
                (m.groupValues[1].ifEmpty { m.groupValues[2] }).toIntOrNull()
            }
        }.maxOrNull() ?: 0
        return "${base}_${maxN + 1}.pdf"
    }

    // Picks the "latest" variant to replace — the one with the highest N
    // if any `_N` / ` (N)` siblings exist, otherwise the plain base name.
    // Lets the #51 "Replace" branch overwrite the user's most-recent
    // export (likely what they were iterating on) rather than clobbering
    // the original and leaving the newer siblings behind.
    fun lastVariantNameInTarget(fileName: String): String {
        val base = fileName.removeSuffix(".pdf")
        val existing = listVariantsInTarget(fileName)
        if (existing.isEmpty()) return fileName
        val suffixRegex = Regex("^${Regex.escape(base)}(?:_(\\d+)| \\((\\d+)\\))\\.pdf$")
        val numbered = existing.mapNotNull { name ->
            suffixRegex.matchEntire(name)?.let { m ->
                val n = (m.groupValues[1].ifEmpty { m.groupValues[2] }).toIntOrNull()
                if (n != null) name to n else null
            }
        }
        return numbered.maxByOrNull { it.second }?.first ?: fileName
    }

    // Deletes the exact-name file from the current target. Used by the #51
    // "Replace" branch so a MediaStore insert() doesn't auto-suffix next to
    // the previous file. SAF writer already deletes-then-creates inside
    // writeToCustomFolder, so calling this there is harmless.
    fun deleteExactNameInTarget(fileName: String): Boolean = when {
        hasCustomPdfFolder() -> deleteExactFromCustomFolder(fileName)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> deleteExactFromMediaStore(fileName)
        else -> deleteExactFromLegacyDownloads(fileName)
    }

    // #52 helpers — regex-driven list / delete, used by PdfSideEffects to
    // sweep plain + Factur-X + keep-both variants in one pass.
    fun listFilesInTargetMatching(regex: Regex): List<String> = scanTarget(regex)

    fun deleteFilesInTargetMatching(regex: Regex): Int = when {
        hasCustomPdfFolder() -> deleteCustomFolderMatching(regex)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> deleteMediaStoreMatching(regex)
        else -> deleteLegacyDownloadsMatching(regex)
    }

    private fun scanTarget(regex: Regex): List<String> = when {
        hasCustomPdfFolder() -> scanCustomFolder(regex)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
            queryMediaStoreDownloadsG8().filter { regex.matches(it.first) }.map { it.first }
        else -> scanLegacyDownloads(regex)
    }

    private fun scanCustomFolder(regex: Regex): List<String> {
        val tree = openCustomTreeOrNull() ?: return emptyList()
        return try {
            tree.listFiles().mapNotNull { it.name }.filter { regex.matches(it) }
        } catch (e: Exception) {
            Log.e("PdfFileManager", "scanCustomFolder failed: ${e.message}")
            emptyList()
        }
    }

    private fun scanLegacyDownloads(regex: Regex): List<String> {
        val folder = legacyDownloadsG8OrNull() ?: return emptyList()
        return folder.listFiles { f -> f.isFile && regex.matches(f.name) }
            ?.map { it.name } ?: emptyList()
    }

    private fun deleteExactFromCustomFolder(fileName: String): Boolean {
        val tree = openCustomTreeOrNull() ?: return false
        return try {
            tree.findFile(fileName)?.delete() == true
        } catch (_: Exception) { false }
    }

    private fun deleteExactFromMediaStore(fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val uri = findMediaStoreUri(fileName) ?: return false
        return try {
            context.contentResolver.delete(uri, null, null) > 0
        } catch (e: Exception) {
            Log.e("PdfFileManager", "deleteExactFromMediaStore failed: ${e.message}")
            false
        }
    }

    private fun deleteExactFromLegacyDownloads(fileName: String): Boolean {
        val folder = legacyDownloadsG8OrNull() ?: return false
        val file = File(folder, fileName)
        return try {
            file.exists() && file.delete()
        } catch (_: Exception) { false }
    }

    private fun deleteCustomFolderMatching(regex: Regex): Int {
        val tree = openCustomTreeOrNull() ?: return 0
        if (!tree.canWrite()) return 0
        return try {
            tree.listFiles().count { df ->
                val name = df.name ?: return@count false
                regex.matches(name) && df.delete()
            }
        } catch (e: Exception) {
            Log.e("PdfFileManager", "deleteCustomFolderMatching failed: ${e.message}")
            0
        }
    }

    private fun deleteMediaStoreMatching(regex: Regex): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0
        var count = 0
        for ((name, uri) in queryMediaStoreDownloadsG8()) {
            if (!regex.matches(name)) continue
            try {
                if (context.contentResolver.delete(uri, null, null) > 0) count++
            } catch (e: Exception) {
                Log.e("PdfFileManager", "deleteMediaStoreMatching $name failed: ${e.message}")
            }
        }
        return count
    }

    private fun deleteLegacyDownloadsMatching(regex: Regex): Int {
        val folder = legacyDownloadsG8OrNull() ?: return 0
        return folder.listFiles { f -> f.isFile && regex.matches(f.name) }
            ?.count { it.delete() } ?: 0
    }

    private fun openCustomTreeOrNull(): DocumentFile? {
        val uri = AndroidPdfContext.customPdfFolderUriProvider?.invoke() ?: return null
        return DocumentFile.fromTreeUri(context, uri)
    }

    private fun legacyDownloadsG8OrNull(): File? {
        val folder = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "g8",
        )
        return if (folder.exists() && folder.isDirectory) folder else null
    }

    // MediaStore stores RELATIVE_PATH as either "Download/g8/" or "Download/g8"
    // depending on the Android version that originally wrote the row — match
    // both so historical exports aren't missed.
    private fun queryMediaStoreDownloadsG8(): List<Pair<String, Uri>> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val projection = arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME)
        val selection = "${MediaStore.Downloads.RELATIVE_PATH} = ? OR ${MediaStore.Downloads.RELATIVE_PATH} = ?"
        val selectionArgs = arrayOf("Download/g8/", "Download/g8")
        val results = mutableListOf<Pair<String, Uri>>()
        try {
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection, selection, selectionArgs, null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol) ?: continue
                    val id = cursor.getLong(idCol)
                    results += name to android.content.ContentUris.withAppendedId(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, id,
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("PdfFileManager", "MediaStore query failed: ${e.message}")
        }
        return results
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

    // #51 helpers — compute the intended file name without running the full
    // generation, so the export UI can scan the target folder for conflicts
    // before paying iText cost. Force a chosen file name on the next write
    // via generatePdfAs / generateFacturXAs (used by the "keep both" branch
    // of the conflict modal).
    fun buildPdfFileName(document: DocumentState): String = impl.buildFinalFileName(document)
    fun buildFacturXFileName(document: DocumentState): String = impl.buildFacturXFinalFileName(document)

    fun generatePdfAs(document: DocumentState, overrideFileName: String): String =
        impl.generatePdf(document, overrideFileName)

    fun generateFacturXAs(
        document: DocumentState,
        xmlBytes: ByteArray,
        overrideFileName: String,
    ): String = impl.generateFacturX(document, xmlBytes, overrideFileName)
}
