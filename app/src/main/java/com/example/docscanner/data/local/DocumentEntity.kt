package com.example.docscanner.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "General",
    val pdfPath: String,
    val thumbnailPath: String?,
    val pageCount: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val extractedText: String? = null
)
