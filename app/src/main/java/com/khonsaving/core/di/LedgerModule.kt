package com.khonsaving.core.di

import android.content.Context
import androidx.room.Room
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.MIGRATION_1_2
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.LedgerRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.data.ledger.repository.CategoryRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.domain.ledger.repository.CategoryRepository
import com.khonsaving.data.ledger.repository.ReportRepositoryImpl
import com.khonsaving.domain.ledger.repository.LedgerRepository
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.HistoryRepository
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.ReportRepository
import com.khonsaving.domain.ledger.usecase.ObserveLedgerOverviewUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

/**
 * Tệp cơ sở dữ liệu của sổ. Chỉ bộ chạy test trên thiết bị đổi [name], trước khi app dựng kết nối,
 * để các test không đọc hay xoá dữ liệu trong sổ thật của máy.
 */
internal object LedgerDatabaseFile {
    const val DEFAULT_NAME = "khon-ledger.db"

    @Volatile
    var name: String = DEFAULT_NAME

    fun path(context: Context): String = File(context.noBackupFilesDir, name).absolutePath
}

@Module
@InstallIn(SingletonComponent::class)
internal object LedgerModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): LedgerDatabase =
        Room.databaseBuilder(
            context,
            LedgerDatabase::class.java,
            LedgerDatabaseFile.path(context),
        ).addMigrations(MIGRATION_1_2).build()

    @Provides
    @Singleton
    fun ledgerRepository(database: LedgerDatabase): LedgerRepository = LedgerRepositoryImpl(database)

    @Provides
    @Singleton
    fun manualEntryRepository(database: LedgerDatabase): ManualEntryRepository = ManualEntryRepositoryImpl(database)

    @Provides
    @Singleton
    fun pendingRepository(database: LedgerDatabase): PendingRepository = PendingRepositoryImpl(database)

    @Provides
    @Singleton
    fun categoryRepository(database: LedgerDatabase): CategoryRepository = CategoryRepositoryImpl(database)

    @Provides
    @Singleton
    fun historyRepository(database: LedgerDatabase): HistoryRepository = HistoryRepositoryImpl(database)

    @Provides
    @Singleton
    fun reportRepository(database: LedgerDatabase): ReportRepository = ReportRepositoryImpl(database)

    @Provides
    fun observeLedgerOverview(repository: LedgerRepository): ObserveLedgerOverviewUseCase =
        ObserveLedgerOverviewUseCase(repository)
}
