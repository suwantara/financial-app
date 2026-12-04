package id.pribadi.keuanganv2

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import id.pribadi.keuanganv2.backup.BackupRepository
import id.pribadi.keuanganv2.data.AttachmentRepository
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.LoanRepository
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.WalletRepository
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.reminder.RecurringWorker
import id.pribadi.keuanganv2.reminder.CurrencyRateWorker
import javax.inject.Inject

@HiltAndroidApp
class KeuanganApplication : Application() {
    @Inject lateinit var database: FinanceDatabase
    @Inject lateinit var attachmentRepository: AttachmentRepository
    @Inject lateinit var repository: FinanceRepository
    @Inject lateinit var subscriptionRepository: SubscriptionRepository
    @Inject lateinit var backupRepository: BackupRepository
    @Inject lateinit var walletRepository: WalletRepository
    @Inject lateinit var loanRepository: LoanRepository

    override fun onCreate() {
        super.onCreate()
        RecurringWorker.schedule(this)
        CurrencyRateWorker.schedule(this)
        CurrencyRateWorker.refreshWhenOnline(this)
    }
}
