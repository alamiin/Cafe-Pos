package com.alamiin345.cafepos.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alamiin345.cafepos.core.businessDate
import com.alamiin345.cafepos.data.Sale
import com.alamiin345.cafepos.data.SaleDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class SalesState(val day: LocalDate, val sales: List<Sale> = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SalesViewModel @Inject constructor(sales: SaleDao, private val clock: Clock) : ViewModel() {
    private val day = MutableStateFlow(today())

    val state: StateFlow<SalesState> = day
        .flatMapLatest { day -> sales.observeOn(day.toString()).map { SalesState(day, it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SalesState(day.value))

    fun show(day: LocalDate) {
        this.day.value = day
    }

    fun showToday() = show(today())

    private fun today() = clock.instant().businessDate()
}
