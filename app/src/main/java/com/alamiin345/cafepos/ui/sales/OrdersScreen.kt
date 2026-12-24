package com.alamiin345.cafepos.ui.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.BUSINESS_ZONE
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.data.Payment
import com.alamiin345.cafepos.data.PaymentType
import com.alamiin345.cafepos.data.Sale
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.Receipt
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.InkMuted
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(BUSINESS_ZONE)

@Composable
fun OrdersScreen(state: SalesState, onDay: (LocalDate) -> Unit, onToday: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { ScreenTitle("Orders") { DayButton(state.day, onDay, onToday) } }
        if (state.sales.isEmpty()) item { Text("No orders on this day.", color = InkMuted) }
        items(state.sales, key = { it.id }) { SaleCard(it) }
    }
}

@Composable
private fun SaleCard(sale: Sale) {
    var open by rememberSaveable { mutableStateOf(false) }
    AppCard(Modifier.clickable { open = !open }) {
        AmountRow(sale.receiptNo, taka(sale.order.payablePoisha), style = MaterialTheme.typography.titleMedium)
        Text("${TIME.format(sale.paidAt)}, ${paidWith(sale)}", color = InkMuted)
        if (open) {
            HorizontalDivider()
            Receipt(sale)
        }
    }
}

private fun paidWith(sale: Sale): String {
    val types = sale.payments.map { it.type }.toSet()
    return when {
        types.size > 1 -> "Card and cash"
        PaymentType.CARD in types -> "Card"
        else -> "Cash"
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun OrdersScreenPreview() = CafePosTheme {
    val paidAt = dhaka("2026-11-20T09:00:00")
    val order = priceOrder(listOf(OrderLine(Selection("croissant"), 3)), catalog, coupon = null, serverTime = paidAt)
    val sale = Sale("1", "T1-20261120-0001", "2026-11-20", paidAt, order, listOf(Payment(PaymentType.CASH, order.payablePoisha)))
    OrdersScreen(SalesState(LocalDate.of(2026, 11, 20), listOf(sale)), onDay = {}, onToday = {})
}
