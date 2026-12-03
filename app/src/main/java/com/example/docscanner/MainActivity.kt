package com.example.docscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.docscanner.ui.HomeScreen
import com.example.docscanner.ui.PdfViewerScreen
import com.example.docscanner.ui.ScannerViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ScannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val viewingDoc by viewModel.viewingDocument.collectAsState()

                if (viewingDoc != null) {
                    BackHandler { viewModel.closeDocumentViewer() }
                    PdfViewerScreen(
                        document = viewingDoc!!,
                        onBack = { viewModel.closeDocumentViewer() }
                    )
                } else {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }
    }
}
