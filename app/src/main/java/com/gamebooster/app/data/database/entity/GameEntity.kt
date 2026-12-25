package com.gamebooster.app.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.gamebooster.app.domain.model.GameEntry
import com.gamebooster.app.domain.model.GamingMode

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val assignedMode: String,
    val isAutoDetectedGame: Boolean,
    val autoLaunchHud: Boolean,
    val addedAtMs: Long,
    val lastLaunchedMs: Long?,
    val launchCount: Int
) {
    fun toDomain(): GameEntry = GameEntry(
        packageName = packageName,
        appName = appName,
        assignedMode = GamingMode.fromName(assignedMode),
        isAutoDetectedGame = isAutoDetectedGame,
        autoLaunchHud = autoLaunchHud,
        addedAtMs = addedAtMs,
        lastLaunchedMs = lastLaunchedMs,
        launchCount = launchCount
    )

    companion object {
        fun fromDomain(entry: GameEntry): GameEntity = GameEntity(
            packageName = entry.packageName,
            appName = entry.appName,
            assignedMode = entry.assignedMode.name,
            isAutoDetectedGame = entry.isAutoDetectedGame,
            autoLaunchHud = entry.autoLaunchHud,
            addedAtMs = entry.addedAtMs,
            lastLaunchedMs = entry.lastLaunchedMs,
            launchCount = entry.launchCount
        )
    }
}
