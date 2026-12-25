package com.gamebooster.app.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gamebooster.app.data.database.entity.GameEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY lastLaunchedMs DESC, appName ASC")
    fun observeAll(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): GameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GameEntity)

    @Query("DELETE FROM games WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("UPDATE games SET assignedMode = :mode WHERE packageName = :packageName")
    suspend fun updateMode(packageName: String, mode: String)

    @Query("UPDATE games SET autoLaunchHud = :enabled WHERE packageName = :packageName")
    suspend fun updateAutoHud(packageName: String, enabled: Boolean)

    @Query("UPDATE games SET lastLaunchedMs = :timestampMs, launchCount = launchCount + 1 WHERE packageName = :packageName")
    suspend fun recordLaunch(packageName: String, timestampMs: Long)
}
