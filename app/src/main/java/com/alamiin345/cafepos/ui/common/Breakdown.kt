package com.alamiin345.cafepos.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.CouponStatus
import com.alamiin345.cafepos.core.Money
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.PricedLine
import com.alamiin345.cafepos.core.PricedOrder
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.ui.theme.CafePosTheme

@Composable
fun Bill(order: PricedOrder, vatLabel: String = "VAT") {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val discounts = MaterialTheme.colorScheme.primary
        order.promotions.filter { it.amountPoisha > 0 }.forEach { AmountRow(it.name, amount(-it.amountPoisha), discounts) }
        AmountRow("Subtotal", amount(order.subtotalPoisha))
        order.orderDiscount?.let { AmountRow(it.name, amount(-it.amountPoisha), discounts) }
        order.coupon?.let { coupon ->
            val problem = when (coupon.status) {
                CouponStatus.APPLIED -> null
                CouponStatus.NOT_BEST -> "Coupon ${coupon.code}: the other discount is at least as good"
                CouponStatus.EXPIRED -> "Coupon ${coupon.code} has expired"
                CouponStatus.UNKNOWN -> "Coupon ${coupon.code} is not valid"
            }
            if (problem != null) Text(problem, color = MaterialTheme.colorScheme.error)
        }
        AmountRow(vatLabel, amount(order.vatPoisha))
        AmountRow("Rounding", amount(order.roundingPoisha))
        HorizontalDivider()
        AmountRow("Payable", taka(order.payablePoisha), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun AmountRow(label: String, value: String, color: Color = Color.Unspecified, style: TextStyle = MaterialTheme.typography.bodyMedium) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Text(label, Modifier.weight(1f).alignByBaseline(), color, style = style)
        Text(value, Modifier.alignByBaseline(), color, style = style)
    }
}

fun amount(poisha: Long): String = Money.format(poisha).replace('-', '−')

fun taka(poisha: Long): String = "৳ " + amount(poisha).removeSuffix(".00")

fun PricedLine.optionsText(): String =
    options.joinToString(", ") { it.name + if (it.quantity > 1) " x${it.quantity}" else "" }

@Composable
private fun BillCard(coupon: String, time: String) = CafePosTheme {
    val lines = listOf(OrderLine(Selection("latte", "large", mapOf("oat" to 1)), 2), OrderLine(Selection("croissant"), 3))
    AppCard { Bill(priceOrder(lines, catalog, coupon, dhaka(time)), vatLabel = "VAT 5%") }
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
