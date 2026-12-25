package com.gamebooster.app.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "network_diagnostics")
data class DiagnosticLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val serverId: String,
    val serverName: String,
    val serverHost: String,
    val serverRegion: String,
    val pingMs: Long?,
    val minPingMs: Long?,
    val maxPingMs: Long?,
    val jitterMs: Float?,
    val packetLossPercent: Float,
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val stability: String,
    val errorMessage: String?
)
