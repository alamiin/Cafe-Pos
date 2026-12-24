package com.alamiin345.cafepos.ui.sell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alamiin345.cafepos.core.Catalog
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.PricedOrder
import com.alamiin345.cafepos.core.Product
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.Violation
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.core.unitPrice
import com.alamiin345.cafepos.core.validate
import com.alamiin345.cafepos.data.CurrentOrder
import com.alamiin345.cafepos.data.CurrentOrderDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

data class ItemEditor(
    val product: Product,
    val selection: Selection,
    val pricePoisha: Long?,
    val violations: List<Violation>,
)

data class SellState(
    val catalog: Catalog,
    val lines: List<OrderLine> = emptyList(),
    val quote: PricedOrder? = null,
    val editor: ItemEditor? = null,
    val coupon: String = "",
    val orderOpen: Boolean = false,
    val loading: Boolean = false,
)

@HiltViewModel
class SellViewModel @Inject constructor(
    private val clock: Clock,
    private val savedOrder: CurrentOrderDao,
) : ViewModel() {
    private val _state = MutableStateFlow(SellState(catalog, loading = true))
    val state: StateFlow<SellState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            restore()
            state.map { CurrentOrder(it.lines, it.coupon) }.distinctUntilChanged().collect { savedOrder.save(it) }
        }
    }

    private suspend fun restore() {
        val saved = savedOrder.load()
        val lines = saved?.lines.orEmpty().filter { canBeSold(it.selection) }
        show(_state.value.copy(lines = lines, coupon = saved?.coupon.orEmpty(), loading = false))
    }

    private fun canBeSold(selection: Selection): Boolean {
        val product = catalog.product(selection.productId) ?: return false
        return validate(selection, product, catalog).isEmpty()
    }

    fun pick(product: Product) {
        val selection = Selection(product.id)
        val nothingToChoose = product.sizes.isEmpty() && product.groupIds.isEmpty()
        if (nothingToChoose) updateLines { it.add(selection) } else edit(selection)
    }

    fun edit(selection: Selection) {
        val current = _state.value
        val product = current.catalog.product(selection.productId) ?: return
        val editor = ItemEditor(
            product = product,
            selection = selection,
            pricePoisha = unitPrice(selection, current.catalog),
            violations = validate(selection, product, current.catalog),
        )
        _state.value = current.copy(editor = editor)
    }

    fun closeEditor() {
        _state.value = _state.value.copy(editor = null)
    }

    fun addToOrder() {
        val editor = _state.value.editor ?: return
        if (editor.violations.isNotEmpty()) return
        updateLines { it.add(editor.selection) }
        closeEditor()
    }

    fun openOrder() = show(_state.value.copy(orderOpen = true))

    fun closeOrder() = show(_state.value.copy(orderOpen = false))

    fun changeQuantity(line: Int, delta: Int) = updateLines { lines ->
        lines.mapIndexed { index, it -> if (index == line) it.copy(quantity = it.quantity + delta) else it }
            .filter { it.quantity > 0 }
    }

    fun applyCoupon(code: String) = show(_state.value.copy(coupon = code.trim()))

    private fun updateLines(change: (List<OrderLine>) -> List<OrderLine>) =
        show(_state.value.copy(lines = change(_state.value.lines)))

    private fun show(state: SellState) {
        _state.value = if (state.lines.isEmpty()) state.copy(quote = null, coupon = "", orderOpen = false)
        else state.copy(quote = priceOrder(state.lines, state.catalog, state.coupon, clock.instant()))
    }

    private fun List<OrderLine>.add(selection: Selection): List<OrderLine> =
        if (none { it.selection == selection }) this + OrderLine(selection, 1)
        else map { if (it.selection == selection) it.copy(quantity = it.quantity + 1) else it }
}
