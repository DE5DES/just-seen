package com.de5des.justseen.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.de5des.justseen.model.AppJson
import com.de5des.justseen.model.BackupBundle
import com.de5des.justseen.model.MovieEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File

class BackupManager(
    private val context: Context,
) {
    suspend fun writeBackupFiles(movies: List<MovieEntry>, filename: String): File = withContext(Dispatchers.IO) {
        val bundle = BackupBundle(
            version = 2,
            exportedAt = System.currentTimeMillis(),
            movies = movies,
        )
        val jsonText = AppJson.encodeToString(bundle)
        val safeName = filename.ifBlank { "just-seen-backup.json" }
        val cacheFile = File(context.cacheDir, safeName)
        cacheFile.writeText(jsonText, Charsets.UTF_8)

        val docCopy = File(context.filesDir, "just-seen-latest-backup.json")
        docCopy.writeText(jsonText, Charsets.UTF_8)

        cacheFile
    }

    fun buildShareIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "导出观影记录备份 (JSON)")
    }

    suspend fun readTextFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("无法读取所选文件")
    }
}
