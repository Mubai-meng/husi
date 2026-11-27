package com.fr.husi.speedtest

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.fr.husi.repository.resolveRepository
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.parent
import kotlinx.coroutines.Dispatchers

/**
 * SpeedTestDatabase 桌面实现 —— 独立数据库文件 speedtest.db。
 */
internal actual object SpeedTestDatabaseProvider {
    actual fun create(): SpeedTestDatabase {
        val dbFile = resolveRepository().resolveDatabaseFile("speedtest.db")
        dbFile.parent()?.createDirectories()
        return Room.databaseBuilder<SpeedTestDatabase>(name = dbFile.absolutePath())
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addMigrations(SpeedTestDatabase.MIGRATION_1_2)
            .build()
    }
}
