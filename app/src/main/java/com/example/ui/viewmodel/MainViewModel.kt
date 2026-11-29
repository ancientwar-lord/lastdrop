package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaEntity
import com.example.data.model.VisibilityState
import com.example.data.repository.SubscriptionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = SubscriptionRepository(db.subscriptionDao())

    // Live Second Ticker
    private val _currentTimeMs = MutableStateFlow(System.currentTimeMillis())
    val currentTimeMs: StateFlow<Long> = _currentTimeMs.asStateFlow()

    // Active Provider Hierarchy Stream
    val providerHierarchy: StateFlow<List<ProviderWithPlans>> = combine(
        _currentTimeMs,
        repository.allProviders,
        repository.allPlans,
        repository.allServices,
        repository.allQuotas
    ) { now, _, _, _, _ ->
        repository.getFullHierarchyStream(now).first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val existingProviders = repository.allProviders.first()
            if (existingProviders.isEmpty()) {
                repository.seedInitialDataIfEmpty()
            }
            repository.autoResetExpiredQuotas(System.currentTimeMillis())
        }

        // Ticker loop
        viewModelScope.launch {
            var counter = 0
            while (true) {
                val now = System.currentTimeMillis()
                _currentTimeMs.value = now
                counter++
                if (counter % 2 == 0) {
                    repository.autoResetExpiredQuotas(now)
                }
                delay(1000L)
            }
        }
    }

    fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState) {
        viewModelScope.launch {
            repository.updateServiceVisibility(serviceId, visibility)
        }
    }

    fun toggleQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean) {
        viewModelScope.launch {
            repository.toggleQuotaMarkedUsed(quotaId, isMarkedUsed)
        }
    }

    fun updateQuota(quota: QuotaEntity) {
        viewModelScope.launch {
            repository.updateQuota(quota)
        }
    }
}
