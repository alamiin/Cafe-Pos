package com.alamiin345.cafepos.ui.sell

import android.database.SQLException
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
import com.alamiin345.cafepos.data.Checkout
import com.alamiin345.cafepos.data.CurrentOrder
import com.alamiin345.cafepos.data.CurrentOrderDao
import com.alamiin345.cafepos.data.PaymentState
import com.alamiin345.cafepos.data.Payments
import com.alamiin345.cafepos.data.Sale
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

enum class SellStep { MENU, ORDER, PAYMENT }

data class SellState(
    val catalog: Catalog,
    val lines: List<OrderLine> = emptyList(),
    val quote: PricedOrder? = null,
    val editor: ItemEditor? = null,
    val coupon: String = "",
    val step: SellStep = SellStep.MENU,
    val saving: Boolean = false,
    val paymentError: String? = null,
    val checkout: Checkout? = null,
    val finishedSale: Sale? = null,
    val loading: Boolean = false,
) {
    val atMenu: Boolean get() = step == SellStep.MENU && checkout == null && finishedSale == null
}

@HiltViewModel
class SellViewModel @Inject constructor(
    private val clock: Clock,
    private val savedOrder: CurrentOrderDao,
    private val payments: Payments,
) : ViewModel() {
    private val _state = MutableStateFlow(SellState(catalog, loading = true))
    val state: StateFlow<SellState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            restore()
            launch { payments.state.collect(::showPayment) }
            state.map { CurrentOrder(it.lines, it.coupon) }.distinctUntilChanged().collect { savedOrder.save(it) }
        }
    }

    private suspend fun restore() {
        payments.awaitRestored()
        val saved = savedOrder.load()
        val lines = saved?.lines.orEmpty().filter { canBeSold(it.selection) }
        show(_state.value.copy(lines = lines, coupon = saved?.coupon.orEmpty(), checkout = payments.state.value.checkout, loading = false))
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

    fun openMenu() = show(_state.value.copy(step = SellStep.MENU))

    fun openOrder() = show(_state.value.copy(step = SellStep.ORDER, paymentError = null))

    fun openPayment() = show(_state.value.copy(step = SellStep.PAYMENT))

    fun leavePayment() {
        viewModelScope.launch { if (payments.cancel()) openOrder() }
    }

    fun payCash(receivedPoisha: Long) = pay("The sale was not saved. Try again.") { order ->
        payments.payCash(order, receivedPoisha)
    }

    fun chargeCard(amountPoisha: Long) = pay("The card was not charged. Try again.") { order ->
        payments.chargeCard(order, amountPoisha)
    }

    fun checkCardAgain(ref: String) {
        payments.checkAgain(ref)
    }

    fun resolveCard(ref: String, charged: Boolean) {
        payments.resolve(ref, charged)
    }

    fun newSale() = payments.newSale()

    private fun pay(problem: String, work: suspend (PricedOrder) -> Unit) {
        val current = _state.value
        val order = current.checkout?.order ?: current.quote ?: return
        if (current.saving || current.finishedSale != null) return
        _state.value = current.copy(saving = true, paymentError = null)
        viewModelScope.launch {
            val error = try {
                work(order)
                null
            } catch (_: SQLException) {
                problem
            }
            _state.value = _state.value.copy(saving = false, paymentError = error)
        }
    }

    private fun showPayment(payment: PaymentState) {
        val sale = payment.finishedSale
        _state.value = if (sale != null) SellState(catalog, finishedSale = sale)
        else _state.value.copy(checkout = payment.checkout, finishedSale = null)
    }

    fun changeQuantity(line: Int, delta: Int) = updateLines { lines ->
        lines.mapIndexed { index, it -> if (index == line) it.copy(quantity = it.quantity + delta) else it }
            .filter { it.quantity > 0 }
    }

    fun applyCoupon(code: String) = show(_state.value.copy(coupon = code.trim()))

    fun reprice() {
        val current = _state.value
        if (!current.loading && current.step != SellStep.PAYMENT && current.checkout == null && current.finishedSale == null) show(current)
    }

    private fun updateLines(change: (List<OrderLine>) -> List<OrderLine>) =
        show(_state.value.copy(lines = change(_state.value.lines)))

    private fun show(state: SellState) {
        _state.value = if (state.lines.isEmpty()) state.copy(quote = null, coupon = "", step = SellStep.MENU)
        else state.copy(quote = priceOrder(state.lines, state.catalog, state.coupon, clock.instant()))
    }

    private fun List<OrderLine>.add(selection: Selection): List<OrderLine> =
        if (none { it.selection == selection }) this + OrderLine(selection, 1)
        else map { if (it.selection == selection) it.copy(quantity = it.quantity + 1) else it }
}
