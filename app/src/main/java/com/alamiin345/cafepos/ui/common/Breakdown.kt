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
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.CouponStatus
import com.alamiin345.cafepos.core.Money
import com.alamiin345.cafepos.core.PricedLine
import com.alamiin345.cafepos.core.PricedOrder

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
