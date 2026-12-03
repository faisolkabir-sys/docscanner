package com.example.docscanner.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

class OcrTextExtractor(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractTextFromPages(
        pageUris: List<Uri>,
        fallbackPdfPath: String? = null
    ): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()

        if (pageUris.isNotEmpty()) {
            pageUris.forEachIndexed { index, uri ->
                val pageText = recognizeFromUri(uri)
                if (pageText.isNotBlank()) {
                    if (sb.isNotEmpty()) sb.append("\n\n")
                    sb.append("--- Page ${index + 1} ---\n").append(pageText.trim())
                }
            }
        } else if (fallbackPdfPath != null) {
            renderAndRecognizePdf(fallbackPdfPath, sb)
        }

        sb.toString().trim()
    }

    private suspend fun recognizeFromUri(uri: Uri): String {
        return try {
            val image = InputImage.fromFilePath(context, uri)
            val result = recognizer.process(image).await()
            result.text
        } catch (_: Exception) {
            ""
        }
    }

    private suspend fun renderAndRecognizePdf(pdfPath: String, out: StringBuilder) {
        val file = File(pdfPath)
        if (!file.exists()) return

        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)

        renderer.use { pdf ->
            for (i in 0 until pdf.pageCount) {
                pdf.openPage(i).use { page ->
                    val targetWidth = (page.width * 2).coerceIn(1000, 2048)
                    val aspect = page.height.toFloat() / page.width.toFloat()
                    val targetHeight = (targetWidth * aspect).toInt().coerceAtLeast(1)

                    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val pageText = try {
                        val image = InputImage.fromBitmap(bitmap, 0)
                        recognizer.process(image).await().text
                    } catch (_: Exception) {
                        ""
                    } finally {
                        bitmap.recycle()
                    }

                    if (pageText.isNotBlank()) {
                        if (out.isNotEmpty()) out.append("\n\n")
                        out.append("--- Page ${i + 1} ---\n").append(pageText.trim())
                    }
                }
            }
        }
        pfd.close()
    }

    fun close() {
        recognizer.close()
    }
}
