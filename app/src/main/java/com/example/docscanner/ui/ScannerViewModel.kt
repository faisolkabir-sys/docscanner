package com.example.docscanner.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.local.AppDatabase
import com.example.docscanner.data.local.DocumentEntity
import com.example.docscanner.data.repository.DocumentRepository
import com.example.docscanner.util.ExportFormat
import com.example.docscanner.util.MetadataExportUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DocumentRepository(
        application,
        AppDatabase.getInstance(application).documentDao()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _viewingDocument = MutableStateFlow<DocumentEntity?>(null)
    val viewingDocument: StateFlow<DocumentEntity?> = _viewingDocument.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val categories: StateFlow<List<String>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<DocumentEntity>> = combine(_selectedCategory, _searchQuery) { category, query ->
        category to query
    }.flatMapLatest { (category, query) ->
        repository.observeFilteredDocuments(category, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: String?) {
        _selectedCategory.value = category
    }

    fun openDocument(doc: DocumentEntity) {
        _viewingDocument.value = doc
    }

    fun closeDocumentViewer() {
        _viewingDocument.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun onScanCompleted(
        pdfUri: Uri,
        pageUris: List<Uri>,
        pageCount: Int,
        category: String? = null
    ) {
        val targetCategory = category ?: _selectedCategory.value ?: "General"
        val firstPageUri = pageUris.firstOrNull()

        viewModelScope.launch {
            val saved = repository.saveScannedDocument(
                tempPdfUri = pdfUri,
                firstPageUri = firstPageUri,
                pageCount = pageCount,
                category = targetCategory
            )
            repository.runOcrForDocument(
                documentId = saved.id,
                pageUris = pageUris,
                pdfPath = saved.pdfPath
            )
        }
    }

    fun renameDocument(id: Long, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameDocument(id, newTitle)
        }
    }

    fun updateCategory(id: Long, newCategory: String) {
        viewModelScope.launch {
            repository.updateCategory(id, newCategory)
        }
    }

    fun deleteDocument(doc: DocumentEntity) {
        if (_viewingDocument.value?.id == doc.id) {
            _viewingDocument.value = null
        }
        viewModelScope.launch {
            repository.deleteDocument(doc)
        }
    }

    fun exportDocuments(format: ExportFormat) {
        val currentDocs = documents.value
        if (currentDocs.isEmpty()) {
            _statusMessage.value = "No documents to export."
            return
        }
        viewModelScope.launch {
            MetadataExportUtils.exportAndShare(
                context = getApplication(),
                documents = currentDocs,
                format = format
            ).onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Export failed."
            }
        }
    }
}
