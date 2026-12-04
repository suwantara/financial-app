package id.pribadi.keuanganv2.ui.subscription

import id.pribadi.keuanganv2.data.annualOccurrences
import id.pribadi.keuanganv2.domain.parseRate
import id.pribadi.keuanganv2.domain.toRupiah
import java.math.BigDecimal
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubscriptionsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val categoriesById: Map<String, String> = emptyMap(),
    val activeCount: Int = 0,
    /** Setara bulanan: paket tahunan dibagi 12, seperti versi React Native. */
    val annualProjectedRupiah: Long = 0,
    val missingRates: Boolean = false,
)

class SubscriptionsViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    app: KeuanganApplication,
) : ViewModel() {

    fun setActive(id: String, isActive: Boolean) {
        viewModelScope.launch { subscriptionRepository.setSubscriptionActive(id, isActive) }
    }

    val uiState: StateFlow<SubscriptionsUiState> =
        combine(
            subscriptionRepository.observeSubscriptions(),
            app.repository.observeCategories("expense"),
            app.walletRepository.observeRates(),
        ) { subscriptions, categories, rates ->
            val active = subscriptions.filter { it.isActive }
            val ratesByCode = rates.associate { it.currency to parseRate(it.rate) }
            val annual = active.mapNotNull { item ->
                val rate = if (item.currencyCode == "IDR") BigDecimal.ONE else ratesByCode[item.currencyCode]
                rate?.let { toRupiah(Math.multiplyExact(item.amountRupiah, annualOccurrences(item.cycle).toLong()), item.currencyCode, it) }
            }
            SubscriptionsUiState(
                isLoading = false,
                subscriptions = subscriptions,
                categoriesById = categories.associateBy({ it.id }, { it.name }),
                activeCount = active.size,
                annualProjectedRupiah = annual.sum(),
                missingRates = annual.size < active.size,
            )
        }
        .catch { emit(SubscriptionsUiState(isLoading = false, error = "Daftar langganan belum dapat dimuat.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SubscriptionsUiState(isLoading = true),
        )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as KeuanganApplication
                SubscriptionsViewModel(app.subscriptionRepository, app)
            }
        }
    }
}
