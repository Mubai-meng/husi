package com.fr.husi.speedtest

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.fr.husi.repository.resolveAndroidRepository
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.parent
import kotlinx.coroutines.Dispatchers

/**
 * SpeedTestDatabase 安卓实现 —— 独立数据库文件 speedtest.db，
 * 不与 SagerDatabase 共享，避免触碰核心建库/迁移代码。
 */
internal actual object SpeedTestDatabaseProvider {
    actual fun create(): SpeedTestDatabase {
        val repository = resolveAndroidRepository()
        val dbFile = repository.resolveDatabaseFile("speedtest.db")
        dbFile.parent()?.createDirectories()
        return Room.databaseBuilder<SpeedTestDatabase>(
            context = repository.context,
            name = dbFile.absolutePath(),
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addMigrations(SpeedTestDatabase.MIGRATION_1_2)
            .build()
    }
}
