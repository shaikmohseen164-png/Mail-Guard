package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MailGuardDao {

    @Query("SELECT * FROM emails ORDER BY timestamp DESC")
    fun observeAllEmails(): Flow<List<EmailEntity>>

    @Query("SELECT * FROM emails ORDER BY timestamp DESC")
    suspend fun getAllEmails(): List<EmailEntity>

    @Query("SELECT * FROM emails WHERE id = :id LIMIT 1")
    suspend fun getEmailById(id: Long): EmailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmail(email: EmailEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmails(emails: List<EmailEntity>)

    @Update
    suspend fun updateEmail(email: EmailEntity)

    @Update
    suspend fun updateEmails(emails: List<EmailEntity>)

    @Query("DELETE FROM emails WHERE id = :id")
    suspend fun deleteEmailById(id: Long)

    @Query("DELETE FROM emails")
    suspend fun clearEmails()

    // Model Meta
    @Query("SELECT * FROM model_meta WHERE id = 1 LIMIT 1")
    suspend fun getModelMeta(): ModelMetaEntity?

    @Query("SELECT * FROM model_meta WHERE id = 1 LIMIT 1")
    fun observeModelMeta(): Flow<ModelMetaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModelMeta(meta: ModelMetaEntity)

    // Model Tokens
    @Query("SELECT * FROM model_tokens")
    suspend fun getAllTokens(): List<ModelTokenEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTokens(tokens: List<ModelTokenEntity>)

    @Query("DELETE FROM model_tokens")
    suspend fun clearTokens()

    // Metric Snapshots
    @Query("SELECT * FROM model_snapshots ORDER BY id ASC")
    fun observeSnapshots(): Flow<List<ModelSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: ModelSnapshotEntity)

    @Query("DELETE FROM model_snapshots")
    suspend fun clearSnapshots()

    // Feedback Events
    @Query("SELECT * FROM feedback_events ORDER BY timestamp DESC")
    fun observeFeedbackEvents(): Flow<List<FeedbackEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedbackEvent(event: FeedbackEventEntity)

    @Query("DELETE FROM feedback_events")
    suspend fun clearFeedbackEvents()
}
