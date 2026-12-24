package com.alamiin345.cafepos.ui.payment

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import com.alamiin345.cafepos.ui.common.MainButton
import com.alamiin345.cafepos.ui.common.Receipt
import com.alamiin345.cafepos.ui.common.ScreenColumn
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.CafePosTheme

@Composable
fun DoneScreen(sale: Sale, onNewSale: () -> Unit) {
    BackHandler(onBack = onNewSale)
    ScreenColumn(bottom = { MainButton("New sale", Modifier.padding(16.dp), onClick = onNewSale) }) {
        ScreenTitle("Sale complete")
        sale.payments.find { it.type == PaymentType.CASH }?.let {
            AmountRow("Change to give", taka(it.changePoisha), style = MaterialTheme.typography.headlineSmall)
        }
        AppCard {
            Text("Receipt ${sale.receiptNo}", style = MaterialTheme.typography.titleMedium)
            Receipt(sale)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun DoneScreenPreview() = CafePosTheme {
    val paidAt = dhaka("2026-11-20T09:00:00")
    val order = priceOrder(listOf(OrderLine(Selection("croissant"), 3)), catalog, coupon = null, serverTime = paidAt)
    val payment = Payment(PaymentType.CASH, order.payablePoisha, receivedPoisha = 50_000)
    DoneScreen(Sale("1", "T1-20261120-0001", "2026-11-20", paidAt, order, listOf(payment)), onNewSale = {})
}
