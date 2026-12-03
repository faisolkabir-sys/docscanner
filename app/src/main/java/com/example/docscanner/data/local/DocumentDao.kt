package com.example.docscanner.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE category = :category ORDER BY createdAt DESC")
    fun getDocumentsByCategory(category: String): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT * FROM documents
        WHERE (:category IS NULL OR category = :category)
        AND (title LIKE '%' || :query || '%' OR extractedText LIKE '%' || :query || '%')
        ORDER BY createdAt DESC
        """
    )
    fun filterAndSearchDocuments(category: String?, query: String): Flow<List<DocumentEntity>>

    @Query("SELECT DISTINCT category FROM documents ORDER BY category ASC")
    fun getDistinctCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: DocumentEntity): Long

    @Delete
    suspend fun deleteDocument(doc: DocumentEntity)

    @Query("UPDATE documents SET title = :newTitle WHERE id = :id")
    suspend fun renameDocument(id: Long, newTitle: String)

    @Query("UPDATE documents SET category = :newCategory WHERE id = :id")
    suspend fun updateCategory(id: Long, newCategory: String)

    @Query("UPDATE documents SET extractedText = :text WHERE id = :id")
    suspend fun updateExtractedText(id: Long, text: String?)
}
