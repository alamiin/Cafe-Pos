package com.alamiin345.cafepos.ui.sell

import android.database.SQLException
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.data.CurrentOrder
import com.alamiin345.cafepos.data.FakeAnchorStore
import com.alamiin345.cafepos.data.FakeOrderDao
import com.alamiin345.cafepos.data.FakeSaleDao
import com.alamiin345.cafepos.data.FakeTerminal
import com.alamiin345.cafepos.data.FakeTicks
import com.alamiin345.cafepos.data.Payments
import com.alamiin345.cafepos.data.TrustedClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SellViewModelTest {
    private val dao = FakeOrderDao()
    private val sales = FakeSaleDao(dao)
    private val sell by lazy { startApp() }

    private fun startApp() = Clock.fixed(Instant.parse("2026-11-20T03:00:00Z"), ZoneOffset.UTC).let { clock ->
        SellViewModel(clock, dao, Payments(sales, FakeTerminal(), clock, CoroutineScope(UnconfinedTestDispatcher())))
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun pick(id: String) = sell.pick(catalog.product(id)!!)

    @Test fun `three croissants are one line and one is free`() {
        repeat(3) { pick("croissant") }
        assertEquals(3, sell.state.value.lines.single().quantity)
        assertEquals(31_500L, sell.state.value.quote?.payablePoisha)
    }

    @Test fun `an open order follows the end of happy hour until payment opens`() {
        val ticks = FakeTicks()
        val clock = TrustedClock(ticks, FakeAnchorStore())
        clock.onServerTime(dhaka("2026-11-20T16:59:50"), ticks.elapsed, ticks.elapsed)
        val sell = SellViewModel(clock, dao, Payments(sales, FakeTerminal(), clock, CoroutineScope(UnconfinedTestDispatcher())))
        sell.edit(Selection("latte", "large"))
        sell.addToOrder()
        val happyHour = sell.state.value.quote!!.payablePoisha

        sell.openPayment()
        ticks.elapsed += 20_000
        sell.reprice()
        assertEquals(happyHour, sell.state.value.quote!!.payablePoisha)

        sell.openOrder()
        assertTrue(sell.state.value.quote!!.payablePoisha > happyHour)
    }

    @Test fun `a drink is not added before its size is chosen`() {
        pick("latte")
        assertEquals("A size is required", sell.state.value.editor?.violations?.single()?.message)
        sell.addToOrder()
        assertEquals(0, sell.state.value.lines.size)
        assertNull(sell.state.value.quote)
    }

    @Test fun `the same customised latte twice is one line`() {
        val latte = Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1, "vanilla" to 1))
        repeat(2) {
            pick("latte")
            sell.edit(latte)
            assertEquals(41_000L, sell.state.value.editor?.pricePoisha)
            sell.addToOrder()
        }
        assertNull(sell.state.value.editor)
        assertEquals(latte, sell.state.value.lines.single().selection)
        assertEquals(2, sell.state.value.lines.single().quantity)
    }

    @Test fun `the coupon and a changed quantity give a new price`() {
        sell.edit(Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1, "vanilla" to 1)))
        sell.addToOrder()
        sell.changeQuantity(line = 0, delta = 1)
        repeat(2) { pick("croissant") }
        repeat(2) { pick("brownie") }
        sell.applyCoupon(" devs10 ")
        assertEquals(117_600L, sell.state.value.quote?.payablePoisha)

        sell.applyCoupon("")
        assertEquals("T1", sell.state.value.quote?.orderDiscount?.id)
    }

    @Test fun `removing the last item closes the order and clears the coupon`() {
        pick("brownie")
        sell.openOrder()
        sell.applyCoupon("DEVS10")
        sell.changeQuantity(line = 0, delta = -1)
        assertEquals(SellState(catalog), sell.state.value)
    }

    @Test fun `the order comes back after the app is closed`() {
        repeat(2) { pick("croissant") }
        sell.applyCoupon("DEVS10")
        val before = sell.state.value

        assertEquals(before, startApp().state.value)
    }

    @Test fun `a saved item that is no longer on the menu is left out`() {
        dao.saved = CurrentOrder(listOf(OrderLine(Selection("ghost"), 1), OrderLine(Selection("brownie"), 1)), coupon = "")
        assertEquals("brownie", sell.state.value.lines.single().selection.productId)
    }

    @Test fun `cash gives change, saves the sale and starts an empty order`() {
        repeat(3) { pick("croissant") }
        sell.openPayment()
        sell.payCash(50_000)

        val sale = sell.state.value.finishedSale!!
        assertEquals("T1-20261120-0001", sale.receiptNo)
        assertEquals(31_500L, sale.order.payablePoisha)
        assertEquals(18_500L, sale.payments.single().changePoisha)
        assertEquals(emptyList<OrderLine>(), dao.saved?.lines.orEmpty())

        sell.newSale()
        assertEquals(SellState(catalog), sell.state.value)
    }

    @Test fun `too little cash is refused`() {
        pick("brownie")
        sell.openPayment()
        sell.payCash(12_500)
        assertEquals(0, sales.saved.size)
        assertEquals(SellStep.PAYMENT, sell.state.value.step)
    }

    @Test fun `a double tap saves one sale`() {
        val slowDisk = CompletableDeferred<Unit>()
        sales.beforeInsert = { slowDisk.await() }
        pick("brownie")
        sell.openPayment()
        repeat(2) { sell.payCash(20_000) }
        slowDisk.complete(Unit)
        assertEquals(1, sales.saved.size)
    }

    @Test fun `a failed save keeps the order so it can be tried again`() {
        sales.beforeInsert = { throw SQLException() }
        pick("brownie")
        sell.openPayment()
        sell.payCash(20_000)
        assertEquals("The sale was not saved. Try again.", sell.state.value.paymentError)

        sales.beforeInsert = {}
        sell.payCash(20_000)
        assertEquals(1, sales.saved.size)
    }
}
