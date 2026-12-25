package com.gamebooster.app.domain.repository

import com.gamebooster.app.domain.model.DiscoveredApp
import com.gamebooster.app.domain.model.GameEntry
import com.gamebooster.app.domain.model.GamingMode
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    fun observeLibrary(): Flow<List<GameEntry>>
    suspend fun discoverInstalledApps(): List<DiscoveredApp>
    suspend fun addGame(entry: GameEntry)
    suspend fun removeGame(packageName: String)
    suspend fun updateGameMode(packageName: String, mode: GamingMode)
    suspend fun updateAutoHud(packageName: String, enabled: Boolean)
    suspend fun recordLaunch(packageName: String)
    suspend fun getGame(packageName: String): GameEntry?
}
