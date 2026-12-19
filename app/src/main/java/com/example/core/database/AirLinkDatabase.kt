package com.example.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "device_history")
data class DeviceHistoryEntity(
    @PrimaryKey val deviceId: String,
    val name: String,
    val platform: String,
    val androidVersion: String?,
    val lastIp: String?,
    val lastTransport: String,
    val lastSeenMillis: Long,
    val publicKeyBase64: String?
)

@Entity(tableName = "trusted_devices")
data class TrustedDeviceEntity(
    @PrimaryKey val deviceId: String,
    val name: String,
    val platform: String,
    val publicKeyBase64: String,
    val fingerprint: String,
    val pairedAtMillis: Long,
    val autoAccept: Boolean = false
)

@Entity(tableName = "transfer_records")
data class TransferRecordEntity(
    @PrimaryKey val id: String,
    val peerId: String,
    val peerName: String,
    val peerPlatform: String,
    val direction: String,
    val transport: String,
    val status: String,
    val fileCount: Int,
    val totalBytes: Long,
    val encrypted: Boolean,
    val sha256Verified: Boolean,
    val timestampMillis: Long,
    val errorMessage: String?
)

@Entity(
    tableName = "transfer_files",
    foreignKeys = [
        ForeignKey(
            entity = TransferRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["transferId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("transferId")]
)
data class TransferFileEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val transferId: String,
    val fileId: String,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long,
    val transferredBytes: Long,
    val status: String,
    val sha256: String?,
    val verified: Boolean,
    val localPathOrUri: String?,
    val errorMessage: String?
)

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val level: String,
    val tag: String,
    val message: String
)

@Dao
interface DeviceDao {
    @Query("SELECT * FROM device_history ORDER BY lastSeenMillis DESC LIMIT 50")
    fun observeRecentDevices(): Flow<List<DeviceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(entity: DeviceHistoryEntity)

    @Query("SELECT * FROM trusted_devices ORDER BY pairedAtMillis DESC")
    fun observeTrustedDevices(): Flow<List<TrustedDeviceEntity>>

    @Query("SELECT * FROM trusted_devices WHERE deviceId = :deviceId LIMIT 1")
    suspend fun getTrustedDevice(deviceId: String): TrustedDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrustedDevice(entity: TrustedDeviceEntity)

    @Query("DELETE FROM trusted_devices WHERE deviceId = :deviceId")
    suspend fun removeTrustedDevice(deviceId: String)
}

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfer_records ORDER BY timestampMillis DESC")
    fun observeAllTransfers(): Flow<List<TransferRecordEntity>>

    @Query("SELECT * FROM transfer_files WHERE transferId = :transferId ORDER BY rowId ASC")
    suspend fun getFilesForTransfer(transferId: String): List<TransferFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: TransferRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(files: List<TransferFileEntity>)

    @Query("DELETE FROM transfer_records WHERE id = :id")
    suspend fun deleteTransferById(id: String)

    @Query("DELETE FROM transfer_records")
    suspend fun clearAllHistory()
}

@Dao
interface DiagnosticDao {
    @Query("SELECT * FROM diagnostic_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeLogs(): Flow<List<DiagnosticLogEntity>>

    @Insert
    suspend fun insertLog(log: DiagnosticLogEntity)

    @Query("DELETE FROM diagnostic_logs")
    suspend fun clearLogs()
}

@Database(
    entities = [
        DeviceHistoryEntity::class,
        TrustedDeviceEntity::class,
        TransferRecordEntity::class,
        TransferFileEntity::class,
        DiagnosticLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AirLinkDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun transferDao(): TransferDao
    abstract fun diagnosticDao(): DiagnosticDao

    companion object {
        @Volatile
        private var instance: AirLinkDatabase? = null

        fun getInstance(context: Context): AirLinkDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AirLinkDatabase::class.java,
                    "airlink_database.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}
