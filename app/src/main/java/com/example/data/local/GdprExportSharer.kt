package com.example.data.local

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shares the GDPR JSON export as a real file through the app's FileProvider. Passing the JSON as
 * EXTRA_TEXT (as before) crashes with TransactionTooLargeException once the export grows.
 */
object GdprExportSharer {
    fun share(context: Context, json: String) {
        val dir = File(context.cacheDir, "gdpr").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // keep only the latest export
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val file = File(dir, "allenamente-dati-$stamp.json").apply { writeText(json, Charsets.UTF_8) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "AllenaMente • Esportazione dati (GDPR)")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Esporta i tuoi dati AllenaMente"))
    }
}
