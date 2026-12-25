package com.gamebooster.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.gamebooster.app.data.database.dao.GameDao
import com.gamebooster.app.data.database.entity.GameEntity
import com.gamebooster.app.domain.model.DiscoveredApp
import com.gamebooster.app.domain.model.GameEntry
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.repository.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class GameRepositoryImpl(
    private val context: Context,
    private val gameDao: GameDao
) : GameRepository {

    override fun observeLibrary(): Flow<List<GameEntry>> =
        gameDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    @Suppress("DEPRECATION")
    override suspend fun discoverInstalledApps(): List<DiscoveredApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val existingPackages = gameDao.observeAll().first().map { it.packageName }.toSet()

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(launcherIntent, 0)
        }

        resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val appInfo = info.activityInfo.applicationInfo
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                val isGame = appInfo.category == ApplicationInfo.CATEGORY_GAME ||
                    (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                DiscoveredApp(
                    packageName = pkg,
                    appName = label,
                    isDetectedGame = isGame,
                    isInLibrary = pkg in existingPackages
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<DiscoveredApp> { it.isDetectedGame }.thenBy { it.appName.lowercase() })
    }

    override suspend fun addGame(entry: GameEntry) {
        gameDao.upsert(GameEntity.fromDomain(entry))
    }

    override suspend fun removeGame(packageName: String) {
        gameDao.deleteByPackage(packageName)
    }

    override suspend fun updateGameMode(packageName: String, mode: GamingMode) {
        gameDao.updateMode(packageName, mode.name)
    }

    override suspend fun updateAutoHud(packageName: String, enabled: Boolean) {
        gameDao.updateAutoHud(packageName, enabled)
    }

    override suspend fun recordLaunch(packageName: String) {
        gameDao.recordLaunch(packageName, System.currentTimeMillis())
    }

    override suspend fun getGame(packageName: String): GameEntry? =
        gameDao.getByPackage(packageName)?.toDomain()
}
