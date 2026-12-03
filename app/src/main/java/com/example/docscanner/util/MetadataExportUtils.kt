package com.example.docscanner.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.docscanner.data.local.DocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val extension: String, val mimeType: String) {
    CSV("csv", "text/csv"),
    JSON("json", "application/json")
}

object MetadataExportUtils {

    suspend fun exportAndShare(
        context: Context,
        documents: List<DocumentEntity>,
        format: ExportFormat
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.filesDir, "scanned_docs").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(exportDir, "scans_metadata_$timestamp.${format.extension}")

            val content = when (format) {
                ExportFormat.CSV -> buildCsv(documents)
                ExportFormat.JSON -> buildJson(documents)
            }
            outFile.writeText(content, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Scanned Documents (${format.extension.uppercase()})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(
                Intent.createChooser(shareIntent, "Export ${format.extension.uppercase()}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            outFile
        }
    }

    private fun buildCsv(documents: List<DocumentEntity>): String {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("id,title,category,page_count,created_at,pdf_path,extracted_text")

        for (doc in documents) {
            val createdIso = isoFormatter.format(Date(doc.createdAt))
            val row = listOf(
                doc.id.toString(),
                escapeCsv(doc.title),
                escapeCsv(doc.category),
                doc.pageCount.toString(),
                escapeCsv(createdIso),
                escapeCsv(doc.pdfPath),
                escapeCsv(doc.extractedText.orEmpty())
            )
            sb.appendLine(row.joinToString(","))
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun buildJson(documents: List<DocumentEntity>): String {
        val array = JSONArray()
        for (doc in documents) {
            val obj = JSONObject().apply {
                put("id", doc.id)
                put("title", doc.title)
                put("category", doc.category)
                put("pageCount", doc.pageCount)
                put("createdAt", doc.createdAt)
                put("pdfPath", doc.pdfPath)
                put("extractedText", doc.extractedText ?: JSONObject.NULL)
            }
            array.put(obj)
        }
        return array.toString(2)
    }
}
