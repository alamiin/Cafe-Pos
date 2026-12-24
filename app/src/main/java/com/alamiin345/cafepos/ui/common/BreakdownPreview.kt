package com.alamiin345.cafepos.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.ui.theme.CafePosTheme

private val lines = listOf(
    OrderLine(Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 2)), 2),
    OrderLine(Selection("croissant"), 3),
)

@Composable
private fun BillCard(coupon: String?, time: String) = CafePosTheme {
    val order = priceOrder(lines, catalog, coupon, dhaka(time))
    AppCard {
        order.lines.forEach { AmountRow(it.productName, amount(it.lineTotalPoisha)) }
        AmountRow("Options", order.lines.first().optionsText())
        Bill(order, vatLabel = "VAT 5%")
    }
}

@Preview(name = "Happy hour with coupon", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun CouponAppliedPreview() = BillCard("DEVS10", "2026-11-20T15:30:00")

@Preview(name = "Expired coupon", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun CouponExpiredPreview() = BillCard("DEVS10", "2026-12-01T09:00:00")

@Preview(name = "Unknown coupon", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun CouponUnknownPreview() = BillCard("NOPE", "2026-11-20T09:00:00")
