package com.gamebooster.app.domain.model

data class GameEntry(
    val packageName: String,
    val appName: String,
    val assignedMode: GamingMode = GamingMode.PERFORMANCE,
    val isAutoDetectedGame: Boolean = false,
    val autoLaunchHud: Boolean = true,
    val addedAtMs: Long = System.currentTimeMillis(),
    val lastLaunchedMs: Long? = null,
    val launchCount: Int = 0
)

data class DiscoveredApp(
    val packageName: String,
    val appName: String,
    val isDetectedGame: Boolean,
    val isInLibrary: Boolean
)
