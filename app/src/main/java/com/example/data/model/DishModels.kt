package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val category: String,
    val channelNumber: Int,
    val isFavorite: Boolean = false,
    val logoEmoji: String = "📺",
    val streamUrl: String = "",
    val quality: String = "1080p Ultra HD",
    val isNoiseFree: Boolean = true
)

@Entity(tableName = "programs")
data class ProgramEntity(
    @PrimaryKey val id: Int,
    val channelId: Int,
    val title: String,
    val description: String,
    val startTime: Long, // epoch millis
    val endTime: Long,   // epoch millis
    val isLive: Boolean = false
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val programId: Int,
    val channelId: Int,
    val channelName: String,
    val programTitle: String,
    val startTime: Long,
    val endTime: Long,
    val status: String, // "SCHEDULED", "RECORDING", "COMPLETED"
    val progress: Float = 0f,
    val fileSizeMb: Double = 0.0,
    val thumbnailGradientIndex: Int = 0,
    val storageType: String = "LOCAL" // "LOCAL" or "CLOUD"
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: Int, // matches programId
    val channelId: Int,
    val channelName: String,
    val programTitle: String,
    val startTime: Long,
    val minutesBefore: Int = 5,
    val isSent: Boolean = false
)
