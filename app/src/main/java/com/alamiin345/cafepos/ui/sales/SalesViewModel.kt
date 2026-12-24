package com.alamiin345.cafepos.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alamiin345.cafepos.core.businessDate
import com.alamiin345.cafepos.data.Sale
import com.alamiin345.cafepos.data.SaleDao
import com.alamiin345.cafepos.data.UploadQueue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class SalesState(val day: LocalDate, val sales: List<Sale> = emptyList(), val allSales: List<Sale> = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SalesViewModel @Inject constructor(
    private val sales: SaleDao,
    private val uploads: UploadQueue,
    private val clock: Clock,
) : ViewModel() {
    private val day = MutableStateFlow(today())

    val state: StateFlow<SalesState> = day
        .flatMapLatest { day ->
            combine(sales.observeOn("$day"), sales.observeAll()) { onDay, all -> SalesState(day, onDay, all) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SalesState(day.value))

    fun show(day: LocalDate) {
        this.day.value = day
    }

    fun showToday() = show(today())

    fun retryUpload(sale: Sale) {
        viewModelScope.launch {
            sales.retryUpload(sale.id)
            uploads.uploadNow()
        }
    }

    private fun today() = clock.instant().businessDate()
}
