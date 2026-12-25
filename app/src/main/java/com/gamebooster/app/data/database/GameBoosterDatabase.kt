package com.gamebooster.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.gamebooster.app.data.database.dao.DiagnosticHistoryDao
import com.gamebooster.app.data.database.dao.GameDao
import com.gamebooster.app.data.database.entity.DiagnosticLogEntity
import com.gamebooster.app.data.database.entity.GameEntity

@Database(
    entities = [GameEntity::class, DiagnosticLogEntity::class],
    version = 1,
    exportSchema = true
)
abstract class GameBoosterDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun diagnosticHistoryDao(): DiagnosticHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: GameBoosterDatabase? = null

        fun getInstance(context: Context): GameBoosterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameBoosterDatabase::class.java,
                    "game_booster.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
