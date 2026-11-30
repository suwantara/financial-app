package id.pribadi.keuanganv2

import android.app.Application
import androidx.room.Room
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.local.FinanceDatabase

/**
 * DI paling sederhana tanpa pustaka tambahan: satu instance database dan
 * repository untuk seluruh app. Ganti ke Hilt/Koin kalau proyek membesar.
 */
class KeuanganApplication : Application() {

    val database: FinanceDatabase by lazy {
        Room.databaseBuilder(this, FinanceDatabase::class.java, FinanceDatabase.NAME)
            .addCallback(FinanceDatabase.SeedCallback)
            .build()
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(database)
    }

    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository(database)
    }
}
