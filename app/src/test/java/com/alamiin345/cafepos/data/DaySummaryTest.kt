package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DaySummaryTest {
    private val sales = FakeSaleDao()

    private fun item(id: String, quantity: Int, size: String? = null, vararg options: Pair<String, Int>) =
        OrderLine(Selection(id, size, options.toMap()), quantity)

    private suspend fun sell(at: String, vararg lines: OrderLine, coupon: String? = null, cardBdt: Long? = null) {
        val time = dhaka(at)
        val order = priceOrder(lines.toList(), catalog, coupon, time)
        val card = cardBdt?.times(100) ?: order.payablePoisha
        var state = PaymentState()
        if (card > 0) {
            val ref = sales.reserveCard(order, card)!!.cards.last().ref
            state = sales.settleCard(ref, CardResult(CardState.APPROVED), time)!!
        }
        if (state.finishedSale == null) sales.payCash(order, order.payablePoisha, time)
    }

    @Test fun `TC-18 the six orders of 20 November`() = runTest {
        sell("2026-11-20T08:40:00", item("americano", 1, "regular"), item("croissant", 1), cardBdt = 0)
        sell("2026-11-20T11:20:00", item("latte", 1, "regular", "almond" to 1), item("veg-wrap", 1), coupon = "DEVS10", cardBdt = 0)
        sell("2026-11-20T15:10:00", item("latte", 2, "large", "oat" to 1), item("brownie", 3))
        sell("2026-11-20T15:45:00", item("croissant", 6), item("americano", 2, "regular"), cardBdt = 0)
        sell("2026-11-20T16:59:00", item("iced-tea", 3, "large"), item("chicken-sandwich", 2), coupon = "DEVS10", cardBdt = 500)
        sell(
            "2026-11-20T17:00:00", item("americano", 1, "large", "oat" to 1, "extra-shot" to 2, "hazelnut" to 1),
            item("veg-wrap", 2), item("brownie", 1), item("croissant", 2),
        )
        sell("2026-11-21T00:00:00", item("veg-wrap", 20))

        val summary = summarise(sales.observeOn("2026-11-20").first())
        assertEquals(DaySummary(6, 491_400, 232_500, 258_900, TopItem("Croissant", 9)), summary)
    }

    @Test fun `a day without sales is all zero`() {
        assertEquals(DaySummary(0, 0, 0, 0, null), summarise(emptyList()))
    }
}
