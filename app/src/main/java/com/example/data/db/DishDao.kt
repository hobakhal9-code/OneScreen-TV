package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ChannelEntity
import com.example.data.model.ProgramEntity
import com.example.data.model.RecordingEntity
import com.example.data.model.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY channelNumber ASC")
    fun getAllChannels(): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)

    @Query("DELETE FROM channels WHERE id >= 301")
    suspend fun clearImportedChannels()

    @Query("DELETE FROM channels")
    suspend fun clearAllChannels()
}

@Dao
interface ProgramDao {
    @Query("SELECT * FROM programs ORDER BY startTime ASC")
    fun getAllPrograms(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM programs WHERE channelId = :channelId ORDER BY startTime ASC")
    fun getProgramsForChannel(channelId: Int): Flow<List<ProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrograms(programs: List<ProgramEntity>)

    @Query("DELETE FROM programs WHERE channelId >= 301")
    suspend fun clearImportedPrograms()

    @Query("DELETE FROM programs")
    suspend fun clearAllPrograms()
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY startTime DESC")
    fun getAllRecordings(): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE programId = :programId LIMIT 1")
    fun getRecordingByProgramId(programId: Int): Flow<RecordingEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Query("UPDATE recordings SET status = :status, progress = :progress, fileSizeMb = :fileSizeMb WHERE id = :id")
    suspend fun updateRecordingStatus(id: Int, status: String, progress: Float, fileSizeMb: Double)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecording(id: Int)

    @Query("DELETE FROM recordings WHERE programId = :programId")
    suspend fun deleteRecordingByProgramId(programId: Int)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY startTime ASC")
    fun getAllReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: Int)

    @Query("SELECT * FROM reminders WHERE id = :programId LIMIT 1")
    fun getReminderByProgramId(programId: Int): Flow<ReminderEntity?>

    @Query("UPDATE reminders SET isSent = :isSent WHERE id = :id")
    suspend fun updateReminderSent(id: Int, isSent: Boolean)
}
