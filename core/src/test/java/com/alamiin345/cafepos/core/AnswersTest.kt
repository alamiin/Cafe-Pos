package com.alamiin345.cafepos.core

import org.junit.Test

/** Prints the numbers quoted in ANSWERS.md. Run: ./gradlew :core:test --tests '*AnswersTest*' -i */
class AnswersTest {
    private fun order(at: String, coupon: String?, vararg lines: OrderLine) =
        priceOrder(lines.toList(), catalog, coupon, dhaka("2026-11-20T$at"))

    private fun show(name: String, o: PricedOrder) {
        println("ANSWER $name")
        o.lines.forEach {
            println("  ${it.productName} ${it.sizeName.orEmpty()} ${it.options.joinToString { o -> "${o.name}x${o.quantity}" }}" +
                " unit=${Money.format(it.unitPricePoisha)} qty=${it.quantity} total=${Money.format(it.lineTotalPoisha)}")
        }
        o.promotions.forEach { println("  ${it.id} ${Money.format(it.amountPoisha)}") }
        println("  subtotal=${Money.format(o.subtotalPoisha)} discount=${o.orderDiscount?.id} ${Money.format(o.orderDiscount?.amountPoisha ?: 0)}" +
            " coupon=${o.coupon?.status} vat=${Money.format(o.vatPoisha)} rounding=${Money.format(o.roundingPoisha)} payable=${Money.format(o.payablePoisha)}")
    }

    @Test fun print() {
        val o1 = order("08:40:00", null, OrderLine(select("americano", "regular"), 1), OrderLine(select("croissant"), 1))
        val o2 = order("15:10:00", null, OrderLine(select("latte", "large", "oat" to 1), 2), OrderLine(select("brownie"), 3))
        val o3 = order("16:59:00", "DEVS10", OrderLine(select("iced-tea", "large"), 3), OrderLine(select("chicken-sandwich"), 2))
        val o4 = order("17:00:00", null,
            OrderLine(select("americano", "large", "oat" to 1, "extra-shot" to 2, "hazelnut" to 1), 1),
            OrderLine(select("veg-wrap"), 2), OrderLine(select("brownie"), 1), OrderLine(select("croissant"), 2))
        val o5 = order("11:20:00", "DEVS10", OrderLine(select("latte", "regular", "almond" to 1), 1), OrderLine(select("veg-wrap"), 1))
        val o6 = order("15:45:00", null, OrderLine(select("croissant"), 6), OrderLine(select("americano", "regular"), 2))
        listOf("Q1 O1" to o1, "Q1 O2" to o2, "Q1 O3" to o3, "Q1 O4" to o4, "Q1 O5" to o5, "Q1 O6" to o6).forEach { show(it.first, it.second) }
        println("ANSWER Q1 total=" + Money.format(listOf(o1, o2, o3, o4, o5, o6).sumOf { it.payablePoisha }))
        show("Q6 TC-06 +1 brownie", priceOrder(tc06Lines(3), catalog, "DEVS10", dhaka("2026-11-20T15:30:00")))
    }
}
