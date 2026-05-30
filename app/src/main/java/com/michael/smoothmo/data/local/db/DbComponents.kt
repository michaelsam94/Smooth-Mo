package com.michael.smoothmo.data.local.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.michael.smoothmo.domain.model.InterpolationConfig
import com.michael.smoothmo.domain.model.JobStatus
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "video_jobs")
data class VideoJobEntity(
    @PrimaryKey val id: String,
    val inputUri: String,
    val outputUri: String?,
    val config: InterpolationConfig,
    val status: JobStatus,
    val progress: Float,
    val timestamp: Long
)

@Dao
interface VideoJobDao {
    @Query("SELECT * FROM video_jobs ORDER BY timestamp DESC")
    fun getAllJobs(): Flow<List<VideoJobEntity>>

    @Query("SELECT * FROM video_jobs WHERE id = :id LIMIT 1")
    suspend fun getJobById(id: String): VideoJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: VideoJobEntity)

    @Query("UPDATE video_jobs SET status = :status, progress = :progress WHERE id = :id")
    suspend fun updateJobStatus(id: String, status: JobStatus, progress: Float)

    @Query("UPDATE video_jobs SET outputUri = :outputUri WHERE id = :id")
    suspend fun updateJobOutputUri(id: String, outputUri: String)

    @Query("DELETE FROM video_jobs WHERE id = :id")
    suspend fun deleteJobById(id: String)
}

class Converters {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val configAdapter = moshi.adapter(InterpolationConfig::class.java)

    @TypeConverter
    fun fromConfig(config: InterpolationConfig): String {
        return configAdapter.toJson(config)
    }

    @TypeConverter
    fun toConfig(json: String): InterpolationConfig {
        return configAdapter.fromJson(json) ?: InterpolationConfig()
    }

    @TypeConverter
    fun fromStatus(status: JobStatus): String {
        return when (status) {
            is JobStatus.Queued -> "QUEUED"
            is JobStatus.Processing -> "PROCESSING:${status.progress}:${status.stage}"
            is JobStatus.Done -> "DONE"
            is JobStatus.Failed -> "FAILED:${status.error}"
        }
    }

    @TypeConverter
    fun toStatus(value: String): JobStatus {
        return when {
            value == "QUEUED" -> JobStatus.Queued
            value == "DONE" -> JobStatus.Done
            value.startsWith("PROCESSING:") -> {
                val parts = value.split(":")
                val progress = parts.getOrNull(1)?.toFloatOrNull() ?: 0f
                val stage = parts.getOrNull(2) ?: "Processing"
                JobStatus.Processing(progress, stage)
            }
            value.startsWith("FAILED:") -> {
                val error = value.removePrefix("FAILED:")
                JobStatus.Failed(error)
            }
            else -> JobStatus.Queued
        }
    }
}

@Database(entities = [VideoJobEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun videoJobDao(): VideoJobDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smoothmo_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
