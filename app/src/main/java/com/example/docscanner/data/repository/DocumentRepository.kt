package com.example.docscanner.data.repository

import android.content.Context
import android.net.Uri
import com.example.docscanner.data.local.DocumentDao
import com.example.docscanner.data.local.DocumentEntity
import com.example.docscanner.ocr.OcrTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedDocumentResult(
    val id: Long,
    val pdfPath: String
)

class DocumentRepository(
    private val context: Context,
    private val dao: DocumentDao,
    private val ocrExtractor: OcrTextExtractor = OcrTextExtractor(context)
) {
    private val docsDir: File by lazy {
        File(context.filesDir, "scanned_docs").apply { mkdirs() }
    }

    fun observeFilteredDocuments(category: String?, query: String): Flow<List<DocumentEntity>> {
        return if (category == null && query.isBlank()) {
            dao.getAllDocuments()
        } else {
            dao.filterAndSearchDocuments(category, query)
        }
    }

    fun observeCategories(): Flow<List<String>> = dao.getDistinctCategories()

    suspend fun saveScannedDocument(
        tempPdfUri: Uri,
        firstPageUri: Uri?,
        pageCount: Int,
        category: String = "General",
        customTitle: String? = null
    ): SavedDocumentResult = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val title = customTitle?.takeIf { it.isNotBlank() } ?: "Scan_$timestamp"
        val cleanCategory = category.trim().ifBlank { "General" }

        val pdfFile = File(docsDir, "$title.pdf")
        context.contentResolver.openInputStream(tempPdfUri)?.use { input ->
            pdfFile.outputStream().use { output -> input.copyTo(output) }
        }

        val thumbFile = firstPageUri?.let { uri ->
            val file = File(docsDir, "${title}_thumb.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            file
        }

        val id = dao.insertDocument(
            DocumentEntity(
                title = title,
                category = cleanCategory,
                pdfPath = pdfFile.absolutePath,
                thumbnailPath = thumbFile?.absolutePath,
                pageCount = pageCount
            )
        )
        SavedDocumentResult(id = id, pdfPath = pdfFile.absolutePath)
    }

    suspend fun runOcrForDocument(
        documentId: Long,
        pageUris: List<Uri>,
        pdfPath: String
    ) = withContext(Dispatchers.IO) {
        val text = ocrExtractor.extractTextFromPages(
            pageUris = pageUris,
            fallbackPdfPath = pdfPath
        )
        dao.updateExtractedText(documentId, text.ifBlank { null })
    }

    suspend fun renameDocument(id: Long, newTitle: String) {
        dao.renameDocument(id, newTitle.trim())
    }

    suspend fun updateCategory(id: Long, newCategory: String) {
        dao.updateCategory(id, newCategory.trim().ifBlank { "General" })
    }

    suspend fun deleteDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        File(doc.pdfPath).delete()
        doc.thumbnailPath?.let { File(it).delete() }
        dao.deleteDocument(doc)
    }
}
