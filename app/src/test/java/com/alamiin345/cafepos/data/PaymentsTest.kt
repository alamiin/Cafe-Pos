package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentsTest {
    private val time = dhaka("2026-11-20T15:30:00")
    private val latte = Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1, "vanilla" to 1))
    private val order = priceOrder(
        listOf(OrderLine(latte, 2), OrderLine(Selection("croissant"), 2), OrderLine(Selection("brownie"), 2)),
        catalog, "DEVS10", time,
    )
    private val sales = FakeSaleDao()
    private val terminal = FakeTerminal()
    private val payments by lazy { startApp(terminal) }

    private fun startApp(terminal: CardTerminal) =
        Payments(sales, terminal, Clock.fixed(time, ZoneOffset.UTC), CoroutineScope(UnconfinedTestDispatcher()))

    private val checkout get() = payments.state.value.checkout
    private val sale get() = payments.state.value.finishedSale

    private fun charge(bdt: Long) = CoroutineScope(UnconfinedTestDispatcher()).launch { payments.chargeCard(order, bdt * 100) }

    @Test fun `TC-10 card 600 and cash 500 give change 6 and one sale with two payments`() = runTest {
        charge(600)
        terminal.answers(CardState.APPROVED)
        assertEquals(49_400L, checkout?.remainingPoisha)

        assertTrue(payments.payCash(order, 50_000))
        assertEquals(listOf(PaymentType.CARD, PaymentType.CASH), sale?.payments?.map { it.type })
        assertEquals(600L, sale?.payments?.last()?.changePoisha)
        assertEquals(1, sales.saved.size)
        assertNull(sales.checkout)
    }

    @Test fun `TC-11 a declined card leaves the order unpaid and cash still works`() = runTest {
        charge(1_094)
        terminal.answers(CardState.DECLINED)
        assertEquals(109_400L, checkout?.remainingPoisha)
        assertEquals(0, sales.saved.size)

        assertTrue(payments.payCash(order, 109_400))
        assertEquals(PaymentType.CASH, sale?.payments?.single()?.type)
    }

    @Test fun `nothing else can be paid while a card is waiting`() = runTest {
        charge(600)
        charge(600)
        assertFalse(payments.payCash(order, 200_000))
        assertFalse(payments.cancel())
        assertEquals(1, terminal.charged.size)
    }

    @Test fun `TC-17 after a restart the terminal is asked and never charged again`() = runTest {
        charge(1_094)
        assertEquals(CardState.PENDING, sales.checkout?.cards?.single()?.state)

        val afterRestart = FakeTerminal(status = CardState.APPROVED)
        val restarted = startApp(afterRestart)
        assertEquals(109_400L, restarted.state.value.finishedSale?.payments?.single()?.amountPoisha)
        assertEquals(0, afterRestart.charged.size)
        assertEquals(1, sales.saved.size)
    }

    @Test fun `TC-17 a charge the terminal forgot waits for the cashier`() = runTest {
        charge(600)
        val restarted = startApp(FakeTerminal(status = CardState.UNKNOWN))
        val card = restarted.state.value.checkout!!.unsettled!!
        assertEquals(CardState.UNKNOWN, card.state)
        assertFalse(restarted.payCash(order, 200_000))

        restarted.resolve(card.ref, charged = false)
        assertTrue(restarted.payCash(order, 109_400))
    }

    @Test fun `a cashier can confirm a charge and the order can then not be cancelled`() = runTest {
        charge(600)
        terminal.answers(CardState.UNKNOWN)
        payments.resolve(checkout!!.unsettled!!.ref, charged = true)
        assertEquals(49_400L, checkout?.remainingPoisha)
        assertFalse(payments.cancel())
    }

    @Test fun `every new try uses a new reference`() = runTest {
        repeat(2) {
            charge(600)
            terminal.answers(CardState.DECLINED)
        }
        assertEquals(2, terminal.charged.toSet().size)
    }

    @Test fun `a card cannot take more than is due`() = runTest {
        charge(1_095)
        assertEquals(0, terminal.charged.size)
        assertNull(checkout)
    }

    @Test fun `a finished sale cannot be paid again until a new sale starts`() = runTest {
        assertTrue(payments.payCash(order, 109_400))
        assertFalse(payments.payCash(order, 109_400))
        charge(600)
        assertEquals(1, sales.saved.size)
        assertEquals(0, terminal.charged.size)

        payments.newSale()
        assertTrue(payments.payCash(order, 109_400))
    }
}
