package com.example.docscanner.ui

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.docscanner.data.local.DocumentEntity
import com.example.docscanner.util.ShareUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    document: DocumentEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var pages by remember(document.pdfPath) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember(document.pdfPath) { mutableStateOf(true) }
    var errorMessage by remember(document.pdfPath) { mutableStateOf<String?>(null) }
    var showTextDialog by remember { mutableStateOf(false) }

    LaunchedEffect(document.pdfPath) {
        isLoading = true
        errorMessage = null
        pages = emptyList()

        try {
            val renderedBitmaps = withContext(Dispatchers.IO) {
                val file = File(document.pdfPath)
                require(file.exists()) { "PDF file not found on device." }

                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                val bitmaps = mutableListOf<Bitmap>()

                renderer.use { pdf ->
                    for (i in 0 until pdf.pageCount) {
                        pdf.openPage(i).use { page ->
                            val width = (page.width * 2).coerceAtMost(2048)
                            val aspect = page.height.toFloat() / page.width.toFloat()
                            val height = (width * aspect).toInt().coerceAtLeast(1)

                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bitmap)
                        }
                    }
                }
                pfd.close()
                bitmaps
            }
            pages = renderedBitmaps
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: "Failed to render PDF"
        } finally {
            isLoading = false
        }
    }

    DisposableEffect(document.pdfPath) {
        onDispose {
            pages.forEach { it.recycle() }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(document.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTextDialog = true }) {
                        Icon(Icons.Default.Description, contentDescription = "Extracted Text")
                    }
                    IconButton(onClick = { ShareUtils.sharePdf(context, document.pdfPath, document.title) }) {
                        Icon(Icons.Default.Share, contentDescription = "Share PDF")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> CircularProgressIndicator()
                errorMessage != null -> Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(pages) { index, bitmap ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Page ${index + 1}",
                                    modifier = Modifier.fillMaxWidth(),
                                    contentScale = ContentScale.FillWidth
                                )
                                Text(
                                    text = "Page ${index + 1} of ${pages.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTextDialog) {
        val contentText = document.extractedText?.takeIf { it.isNotBlank() }
            ?: "No text detected yet (or still processing in background)."
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Recognized Text") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    item {
                        Text(
                            text = contentText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboardManager.setText(AnnotatedString(contentText))
                    showTextDialog = false
                }) { Text("Copy") }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text("Close") }
            }
        )
    }
}
