package com.alamiin345.cafepos.ui.sell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.PricedLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.Bill
import com.alamiin345.cafepos.ui.common.MainButton
import com.alamiin345.cafepos.ui.common.ScreenColumn
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.Stepper
import com.alamiin345.cafepos.ui.common.amount
import com.alamiin345.cafepos.ui.common.optionsText
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.InkMuted

@Composable
fun OrderScreen(state: SellState, onQuantity: (line: Int, delta: Int) -> Unit, onCoupon: (String) -> Unit, onPay: () -> Unit, onBack: () -> Unit) {
    val order = state.quote ?: return
    BackHandler(onBack = onBack)
    ScreenColumn(bottom = { MainButton("Take payment", Modifier.padding(16.dp), onClick = onPay) }) {
        ScreenTitle("Current order") { TextButton(onBack) { Text("Add items") } }
        AppCard {
            order.lines.forEachIndexed { index, line ->
                if (index > 0) HorizontalDivider()
                Line(line) { onQuantity(index, it) }
            }
        }
        CouponField(state.coupon, onCoupon)
        Bill(order, vatLabel = "VAT ${percentText(state.catalog.vatBasisPoints)}")
    }
}

@Composable
private fun Line(line: PricedLine, onChange: (Int) -> Unit) {
    val name = listOfNotNull(line.productName, line.sizeName).joinToString(", ")
    val details = listOf(line.optionsText(), "${amount(line.unitPricePoisha)} each").filter { it.isNotEmpty() }
    AmountRow(name, amount(line.lineTotalPoisha), style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(details.joinToString(". "), Modifier.weight(1f), color = InkMuted, style = MaterialTheme.typography.bodySmall)
        Stepper(name, line.quantity, onChange)
    }
}

@Composable
private fun CouponField(applied: String, onApply: (String) -> Unit) {
    var text by rememberSaveable(applied) { mutableStateOf(applied) }
    val focus = LocalFocusManager.current
    val canRemove = applied.isNotEmpty() && text == applied
    val apply = { code: String ->
        focus.clearFocus()
        onApply(code)
    }
    OutlinedTextField(
        text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Coupon") }, singleLine = true,
        keyboardActions = KeyboardActions(onDone = { apply(text) }),
        trailingIcon = {
            TextButton({ apply(if (canRemove) "" else text) }) { Text(if (canRemove) "Remove" else "Apply") }
        },
    )
}

private fun percentText(basisPoints: Int): String = (basisPoints / 100.0).toString().removeSuffix(".0") + "%"

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun OrderScreenPreview() = CafePosTheme {
    val lines = listOf(
        OrderLine(Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1, "vanilla" to 1)), 2),
        OrderLine(Selection("croissant"), 2),
        OrderLine(Selection("brownie"), 2),
    )
    val quote = priceOrder(lines, catalog, "DEVS10", dhaka("2026-11-20T15:30:00"))
    OrderScreen(SellState(catalog, lines, quote, coupon = "DEVS10"), { _, _ -> }, {}, {}, {})
}
