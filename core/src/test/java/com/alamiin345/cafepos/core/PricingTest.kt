package com.alamiin345.cafepos.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class PricingTest {
    private fun unit(selection: Selection) =
        priceOrder(listOf(OrderLine(selection, 1)),
            catalog, null,
            dhaka("2026-11-20T09:00:00")
        ).lines.single().unitPricePoisha

    private fun tc06(at: Instant, coupon: String? = "DEVS10") = priceOrder(
        tc06Lines(),
        catalog, coupon, at)

    @Test fun `TC-05 unit prices`() {
        assertEquals(41000, unit(X))
        assertEquals(31000, unit(Y))
        assertEquals(18000, unit(Z))
    }

    @Test fun `TC-06 happy hour with coupon`() {
        val order = tc06(dhaka("2026-11-20T15:30:00"))
        assertEquals(12000, order.promo("P1"))
        assertEquals(8200, order.promo("P2"))
        assertEquals(115800, order.subtotalPoisha)
        assertEquals("C1", order.orderDiscount?.id)
        assertEquals(11580L, order.orderDiscount?.amountPoisha)
        assertEquals(5211, order.vatPoisha)
        assertEquals(109400, order.payablePoisha)
        assertEquals(CouponStatus.APPLIED, order.coupon?.status)
        assertEquals(-31, order.roundingPoisha)
    }

    @Test fun `TC-07 no happy hour at 17-00-00 and coupon is capped`() {
        val order = tc06(dhaka("2026-11-20T17:00:00"))
        assertEquals(0, order.promo("P2"))
        assertEquals(124000, order.subtotalPoisha)
        assertEquals(12000L, order.orderDiscount?.amountPoisha)
        assertEquals(5600, order.vatPoisha)
        assertEquals(117600, order.payablePoisha)
    }

    @Test fun `TC-08 expired coupon falls back to T1`() {
        val order = tc06(dhaka("2026-12-01T15:30:00"))
        assertEquals(CouponStatus.EXPIRED, order.coupon?.status)
        assertEquals("T1", order.orderDiscount?.id)
        assertEquals(8000L, order.orderDiscount?.amountPoisha)
        assertEquals(5390, order.vatPoisha)
        assertEquals(113200, order.payablePoisha)
    }

    @Test fun `happy hour boundaries`() {
        assertEquals(0, tc06(dhaka("2026-11-20T14:59:59")).promo("P2"))
        assertEquals(8200, tc06(dhaka("2026-11-20T15:00:00")).promo("P2"))
        assertEquals(8200, tc06(dhaka("2026-11-20T16:59:59").plusMillis(999)).promo("P2"))
        assertEquals(0, tc06(dhaka("2026-11-20T17:00:00")).promo("P2"))
    }

    @Test fun `coupon is valid until the last instant of 30 November in Dhaka`() {
        assertEquals(CouponStatus.APPLIED, tc06(dhaka("2026-11-30T23:59:59")).coupon?.status)
        assertEquals(CouponStatus.EXPIRED, tc06(dhaka("2026-12-01T00:00:00")).coupon?.status)
    }

    @Test fun `unknown coupon is reported and ignored`() {
        val order = tc06(dhaka("2026-11-20T15:30:00"), "NOPE")
        assertEquals(CouponStatus.UNKNOWN, order.coupon?.status)
        assertEquals("T1", order.orderDiscount?.id)
        assertNull(tc06(dhaka("2026-11-20T15:30:00"), "  ").coupon)
    }

    @Test fun `T1 wins a tie and applies from exactly 1,000`() {
        val tied = catalog.copy(promotions = catalog.promotions.map {
            if (it is Promotion.Coupon) it.copy(capPoisha = 8000) else it
        }.reversed())
        val order = priceOrder(tc06Lines(), tied, "DEVS10", dhaka("2026-11-20T09:00:00"))
        assertEquals("T1", order.orderDiscount?.id)
        assertEquals(CouponStatus.NOT_BEST, order.coupon?.status)

        fun food(bdt: Long) = priceOrder(
            listOf(OrderLine(Selection("x"), 1)),
            catalog.copy(products = listOf(Product("x", "X", "FOOD", Money.bdt(bdt)))),
            null, dhaka("2026-11-20T09:00:00"),
        )
        assertEquals("T1", food(1000).orderDiscount?.id)
        assertNull(food(999).orderDiscount)
    }

    @Test fun `P1 frees the cheapest units across lines`() {
        val order = priceOrder(
            listOf(OrderLine(select("croissant"), 5), OrderLine(select("brownie"), 1)),
            catalog, null, dhaka("2026-11-20T09:00:00"),
        )
        assertEquals(12000 + 15000, order.promo("P1").toInt())
    }

    @Test fun `VAT half poisha rounds up`() {
        val order = priceOrder(
            listOf(OrderLine(select("iced-tea", "large"), 3), OrderLine(select("chicken-sandwich"), 2)),
            catalog, "DEVS10", dhaka("2026-11-20T16:59:00"),
        )
        assertEquals(94050, order.discountedSubtotalPoisha)
        assertEquals(4703, order.vatPoisha)
        assertEquals(98800, order.payablePoisha)
    }

    @Test fun `a replaced catalog needs no code change`() {
        val other = Catalog(
            version = 9, vatBasisPoints = 1000,
            products = listOf(Product("kebab", "Kebab", "GRILL", 10000, groupIds = listOf("sauce"))),
            groups = listOf(ModifierGroup("sauce", "Sauce", listOf(ModifierOption("hot", "Hot", 500)), max = 3)),
            promotions = listOf(Promotion.CheapestFree("G1", "Grill 2-for-1", "GRILL", 2)),
        )
        val line = OrderLine(select("kebab", null, "hot" to 3), 2)
        assertEquals(emptyList<Violation>(), validate(line.selection, other.products.single(), other))
        val order = priceOrder(listOf(line), other, null, dhaka("2026-11-20T15:30:00"))
        assertEquals(11500, order.promo("G1"))
        assertEquals(12700, order.payablePoisha)
    }

    @Test fun `unknown ids fail loudly and an empty order is zero`() {
        assertThrows(IllegalArgumentException::class.java) {
            priceOrder(listOf(OrderLine(Selection("ghost"), 1)),
                catalog, null,
                dhaka("2026-11-20T09:00:00")
            )
        }
        assertEquals(0, priceOrder(emptyList(), catalog, "DEVS10", dhaka("2026-11-20T09:00:00")).payablePoisha)
    }
}
