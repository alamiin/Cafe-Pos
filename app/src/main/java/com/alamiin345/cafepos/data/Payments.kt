package com.alamiin345.cafepos.data

import android.database.SQLException
import com.alamiin345.cafepos.core.PricedOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

@Singleton
class Payments @Inject constructor(
    private val sales: SaleDao,
    private val terminal: CardTerminal,
    private val clock: TrustedClock,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PaymentState())
    val state: StateFlow<PaymentState> = _state.asStateFlow()

    private val restored = scope.launch { _state.value = PaymentState(checkout = sales.loadCheckout()) }

    init {
        scope.launch {
            restored.join()
            _state.value.checkout?.unsettled?.let { settle(it.ref, terminal.check(it.ref)) }
        }
    }

    suspend fun awaitRestored() = restored.join()

    suspend fun chargeCard(order: PricedOrder, amountPoisha: Long) = scope.async {
        restored.join()
        if (_state.value.finishedSale != null) return@async
        val checkout = sales.reserveCard(order, amountPoisha) ?: return@async
        _state.value = PaymentState(checkout)
        val ref = checkout.cards.last().ref
        settle(ref, terminal.charge(amountPoisha, ref))
    }.await()

    fun checkAgain(ref: String) = scope.launch { settle(ref, terminal.check(ref)) }

    fun resolve(ref: String, charged: Boolean) = scope.launch {
        settle(ref, if (charged) CardResult(CardState.APPROVED, authCode = "CONFIRMED-BY-CASHIER") else CardResult(CardState.NOT_CHARGED))
    }

    suspend fun payCash(order: PricedOrder, receivedPoisha: Long): Boolean {
        if (_state.value.finishedSale != null) return false
        val sale = sales.payCash(order, receivedPoisha, clock.instant(), clock.isEstimated) ?: return false
        _state.value = PaymentState(finishedSale = sale)
        return true
    }

    suspend fun cancel(): Boolean {
        if (!sales.cancelCheckout()) return false
        _state.value = PaymentState()
        return true
    }

    fun newSale() {
        _state.value = PaymentState()
    }

    private suspend fun settle(ref: String, result: CardResult) {
        while (true) {
            try {
                sales.settleCard(ref, result, clock.instant(), clock.isEstimated)?.let { _state.value = it }
                return
            } catch (_: SQLException) {
                delay(2.seconds)
            }
        }
    }
}
