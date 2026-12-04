package id.pribadi.keuanganv2.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.pribadi.keuanganv2.backup.BackupRepository
import id.pribadi.keuanganv2.data.AttachmentRepository
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.LoanRepository
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.WalletRepository
import id.pribadi.keuanganv2.data.local.EncryptedDatabaseStorage
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object FinanceModule {
    @Provides
    @Singleton
    fun storage(@ApplicationContext context: Context) = EncryptedDatabaseStorage(context)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context, storage: EncryptedDatabaseStorage): FinanceDatabase =
        Room.databaseBuilder(context, FinanceDatabase::class.java, FinanceDatabase.NAME)
            .openHelperFactory(storage)
            .addMigrations(
                FinanceDatabase.MIGRATION_1_2,
                FinanceDatabase.MIGRATION_2_3,
                FinanceDatabase.MIGRATION_3_4,
                FinanceDatabase.MIGRATION_4_5,
                FinanceDatabase.MIGRATION_5_6,
                FinanceDatabase.MIGRATION_6_7,
                FinanceDatabase.MIGRATION_7_8,
            )
            .addCallback(FinanceDatabase.SeedCallback)
            .build()

    @Provides
    @Singleton
    fun attachments(@ApplicationContext context: Context, database: FinanceDatabase) =
        AttachmentRepository(context, database)

    @Provides
    @Singleton
    fun transactions(database: FinanceDatabase, attachments: AttachmentRepository, subscriptions: SubscriptionRepository) =
        FinanceRepository(database, attachments, subscriptions)

    @Provides
    @Singleton
    fun subscriptions(database: FinanceDatabase) = SubscriptionRepository(database)

    @Provides
    @Singleton
    fun backups(@ApplicationContext context: Context, database: FinanceDatabase, storage: EncryptedDatabaseStorage) =
        BackupRepository(context, database, storage::exportSnapshot)

    @Provides
    @Singleton
    fun wallets(database: FinanceDatabase) = WalletRepository(database)

    @Provides
    @Singleton
    fun loans(database: FinanceDatabase) = LoanRepository(database)
}
