package id.pribadi.keuanganv2

import android.app.Application
import androidx.room.Room
import id.pribadi.keuanganv2.data.AttachmentRepository
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.LoanRepository
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.WalletRepository
import id.pribadi.keuanganv2.data.local.FinanceDatabase

/**
 * DI paling sederhana tanpa pustaka tambahan: satu instance database dan
 * repository untuk seluruh app. Ganti ke Hilt/Koin kalau proyek membesar.
 */
class KeuanganApplication : Application() {

    val database: FinanceDatabase by lazy {
        Room.databaseBuilder(this, FinanceDatabase::class.java, FinanceDatabase.NAME)
            .addMigrations(
                FinanceDatabase.MIGRATION_1_2,
                FinanceDatabase.MIGRATION_2_3,
                FinanceDatabase.MIGRATION_3_4,
                FinanceDatabase.MIGRATION_4_5,
                FinanceDatabase.MIGRATION_5_6,
            )
            .addCallback(FinanceDatabase.SeedCallback)
            .build()
    }

    val attachmentRepository: AttachmentRepository by lazy {
        AttachmentRepository(this, database)
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(database, attachmentRepository)
    }

    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository(database)
    }

    val backupRepository: id.pribadi.keuanganv2.backup.BackupRepository by lazy {
        id.pribadi.keuanganv2.backup.BackupRepository(this, database)
    }

    val walletRepository: WalletRepository by lazy {
        WalletRepository(database)
    }

    val loanRepository: LoanRepository by lazy {
        LoanRepository(database)
    }
}
