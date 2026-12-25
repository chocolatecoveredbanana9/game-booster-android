package com.gamebooster.app.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gamebooster.app.data.database.entity.DiagnosticLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticHistoryDao {
    @Query("SELECT * FROM network_diagnostics ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 10): Flow<List<DiagnosticLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DiagnosticLogEntity)

    @Query("DELETE FROM network_diagnostics WHERE id NOT IN (SELECT id FROM network_diagnostics ORDER BY timestampMs DESC LIMIT :keep)")
    suspend fun trimOld(keep: Int = 30)
}
