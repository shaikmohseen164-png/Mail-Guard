package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "emails")
data class EmailEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sender: String,
    val subject: String,
    val body: String,
    val category: String,
    val timestamp: Long,
    val predictedSpam: Boolean,
    val spamProbability: Float,
    val confidence: Float,
    val userLabel: Boolean? = null, // null = unreviewed, true = user labeled spam, false = user labeled safe
    val userConfirmed: Boolean = false,
    val isCustomScanned: Boolean = false,
    val feedbackTimestamp: Long? = null
)

@Entity(tableName = "model_tokens")
data class ModelTokenEntity(
    @PrimaryKey val token: String,
    val spamCount: Float,
    val hamCount: Float,
    val isUserTouched: Boolean
)

@Entity(tableName = "model_meta")
data class ModelMetaEntity(
    @PrimaryKey val id: Int = 1,
    val version: Int,
    val spamDocCount: Float,
    val hamDocCount: Float,
    val feedbackUpdatesCount: Int,
    val threshold: Float,
    val lastTrainedAt: Long
)

@Entity(tableName = "model_snapshots")
data class ModelSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val version: Int,
    val label: String,
    val accuracy: Float,
    val precision: Float,
    val recall: Float,
    val f1Score: Float,
    val feedbackCount: Int,
    val timestamp: Long
)

@Entity(tableName = "feedback_events")
data class FeedbackEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val emailId: Long,
    val sender: String,
    val subject: String,
    val originalPredictedSpam: Boolean,
    val correctedIsSpam: Boolean,
    val probBefore: Float,
    val probAfter: Float,
    val timestamp: Long
)
