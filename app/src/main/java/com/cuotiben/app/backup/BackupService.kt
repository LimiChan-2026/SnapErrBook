package com.cuotiben.app.backup

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.cuotiben.app.AppContainer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 备份包：data.json + images/ + thumbs/。恢复为整体替换。
 */
class BackupService(
    private val context: Context,
    private val container: AppContainer,
) {

    suspend fun exportZip(): File {
        val json = container.backupManager.exportJson()
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val zip = File(dir, "snaperrbook_backup_$stamp.zip")

        ZipOutputStream(zip.outputStream().buffered()).use { out ->
            out.putNextEntry(ZipEntry("data.json"))
            out.write(json.toByteArray(Charsets.UTF_8))
            out.closeEntry()

            listOf("images", "thumbs").forEach { name ->
                val dirFile = File(context.filesDir, name)
                if (!dirFile.isDirectory) return@forEach
                dirFile.listFiles()?.forEach { file ->
                    if (!file.isFile) return@forEach
                    out.putNextEntry(ZipEntry("$name/${file.name}"))
                    file.inputStream().use { input -> input.copyTo(out) }
                    out.closeEntry()
                }
            }
        }
        return zip
    }

    suspend fun importZip(zipFile: File): Int {
        val staging = File(context.cacheDir, "restore").apply {
            deleteRecursively()
            mkdirs()
        }
        unzip(zipFile, staging)

        val dataFile = File(staging, "data.json")
        require(dataFile.exists()) { "备份包缺少 data.json" }
        container.backupManager.importJson(dataFile.readText(Charsets.UTF_8))

        listOf("images", "thumbs").forEach { name ->
            val source = File(staging, name)
            if (!source.isDirectory) return@forEach
            val target = File(context.filesDir, name).apply { mkdirs() }
            source.listFiles()?.forEach { file ->
                if (file.isFile) {
                    file.copyTo(File(target, file.name), overwrite = true)
                }
            }
        }
        staging.deleteRecursively()
        return container.questionRepository.activeCount()
    }

    fun saveToDocuments(zip: File): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, zip.name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOCUMENTS + "/" + FOLDER,
                )
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    zip.inputStream().use { it.copyTo(out) }
                }
                return "Documents/$FOLDER/${zip.name}"
            }
        }
        return runCatching {
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                FOLDER,
            ).apply { mkdirs() }
            val target = File(publicDir, zip.name)
            zip.copyTo(target, overwrite = true)
            target.absolutePath
        }.getOrElse { zip.absolutePath }
    }

    private fun unzip(zipFile: File, targetDir: File) {
        val root = targetDir.canonicalFile
        ZipInputStream(zipFile.inputStream().buffered()).use { input ->
            var entry: ZipEntry? = input.nextEntry
            while (entry != null) {
                val outFile = File(targetDir, entry.name).canonicalFile
                require(outFile.path.startsWith(root.path)) { "备份包包含非法路径" }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { out -> input.copyTo(out) }
                }
                input.closeEntry()
                entry = input.nextEntry
            }
        }
    }

    companion object {
        const val FOLDER = "SnapErrBookBackup"
    }
}
