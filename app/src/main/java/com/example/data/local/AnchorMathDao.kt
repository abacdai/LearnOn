package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ErrorLogEntity
import com.example.data.model.SourceDocumentEntity
import com.example.data.model.StudyCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnchorMathDao {
    @Query("SELECT * FROM study_cards ORDER BY nextReviewAt ASC, createdAt DESC")
    fun observeAllCards(): Flow<List<StudyCardEntity>>

    @Query("SELECT * FROM study_cards ORDER BY nextReviewAt ASC, createdAt DESC")
    suspend fun getAllCardsOnce(): List<StudyCardEntity>

    @Query("SELECT * FROM study_cards WHERE cardId = :cardId LIMIT 1")
    suspend fun getCardById(cardId: String): StudyCardEntity?

    @Query("SELECT * FROM study_cards WHERE bucket = :bucket ORDER BY nextReviewAt ASC")
    fun observeCardsByBucket(bucket: String): Flow<List<StudyCardEntity>>

    @Query("SELECT * FROM study_cards WHERE sourceId = :sourceId ORDER BY createdAt ASC")
    fun observeCardsBySource(sourceId: String): Flow<List<StudyCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: StudyCardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<StudyCardEntity>)

    @Update
    suspend fun updateCard(card: StudyCardEntity)

    @Query("DELETE FROM study_cards WHERE cardId = :cardId")
    suspend fun deleteCardById(cardId: String)

    @Query("DELETE FROM study_cards WHERE sourceId = :sourceId")
    suspend fun deleteCardsBySource(sourceId: String)

    @Query("SELECT * FROM source_documents ORDER BY importedAt DESC")
    fun observeAllSources(): Flow<List<SourceDocumentEntity>>

    @Query("SELECT * FROM source_documents WHERE sourceId = :sourceId LIMIT 1")
    suspend fun getSourceById(sourceId: String): SourceDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceDocumentEntity)

    @Query("DELETE FROM source_documents WHERE sourceId = :sourceId")
    suspend fun deleteSourceById(sourceId: String)

    @Query("SELECT * FROM error_logs ORDER BY createdAt DESC")
    fun observeErrorLogs(): Flow<List<ErrorLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertErrorLog(log: ErrorLogEntity)

    @Query("DELETE FROM error_logs WHERE id = :id")
    suspend fun deleteErrorLogById(id: Long)
}
