package com.alamiin345.cafepos.ui.sell

import androidx.lifecycle.ViewModel
import com.alamiin345.cafepos.core.Catalog
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.PricedOrder
import com.alamiin345.cafepos.core.Product
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.core.validate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import javax.inject.Inject

data class SellState(
    val catalog: Catalog,
    val lines: List<OrderLine> = emptyList(),
    val quote: PricedOrder? = null,
)

@HiltViewModel
class SellViewModel @Inject constructor(private val clock: Clock) : ViewModel() {
    private val _state = MutableStateFlow(SellState(catalog))
    val state: StateFlow<SellState> = _state.asStateFlow()

    fun pick(product: Product) {
        val selection = Selection(product.id)
        if (validate(selection, product, state.value.catalog).isNotEmpty()) return
        updateLines { it.add(selection) }
    }

    private fun updateLines(change: (List<OrderLine>) -> List<OrderLine>) {
        val current = _state.value
        val lines = change(current.lines)
        val quote = if (lines.isEmpty()) null
        else priceOrder(lines, current.catalog, coupon = null, serverTime = clock.instant())
        _state.value = current.copy(lines = lines, quote = quote)
    }

    private fun List<OrderLine>.add(selection: Selection): List<OrderLine> =
        if (none { it.selection == selection }) this + OrderLine(selection, 1)
        else map { if (it.selection == selection) it.copy(quantity = it.quantity + 1) else it }
}
