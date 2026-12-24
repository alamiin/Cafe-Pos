package com.alamiin345.cafepos.ui.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import com.alamiin345.cafepos.data.UploadState
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.OtherButton
import com.alamiin345.cafepos.ui.common.Receipt
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.Amber
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.Green
import com.alamiin345.cafepos.ui.theme.InkMuted
import com.alamiin345.cafepos.ui.theme.Red
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(BUSINESS_ZONE)
private val DAY = DateTimeFormatter.ofPattern("d MMMM yyyy")

@Composable
fun OrdersScreen(sales: List<Sale>, onRetry: (Sale) -> Unit) {
    val notSynced = sales.count { it.upload != UploadState.SYNCED }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { ScreenTitle("Orders") { Text(if (notSynced == 0) "All synced" else "$notSynced not synced", color = InkMuted) } }
        if (sales.isEmpty()) item { Text("No orders yet.", color = InkMuted) }
        sales.groupBy { it.businessDate }.forEach { (day, onDay) ->
            item(key = day) { Text(LocalDate.parse(day).format(DAY), color = InkMuted) }
            items(onDay, key = { it.id }) { SaleCard(it, onRetry) }
        }
    }
}

@Composable
private fun SaleCard(sale: Sale, onRetry: (Sale) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    AppCard(Modifier.clickable { open = !open }) {
        AmountRow(sale.receiptNo, taka(sale.order.payablePoisha), style = MaterialTheme.typography.titleMedium)
        Row {
            val estimated = if (sale.timeEstimated) " (estimated)" else ""
            Text("${TIME.format(sale.paidAt)}$estimated, ${paidWith(sale)}", Modifier.weight(1f), color = InkMuted)
            when (sale.upload) {
                UploadState.WAITING -> Text("Waiting", color = Amber)
                UploadState.SYNCED -> Text("Synced", color = Green)
                UploadState.FAILED -> Text("Failed", color = Red)
            }
        }
        if (sale.upload == UploadState.FAILED) {
            Text("Not uploaded after ${sale.attempts} tries: ${sale.uploadError}. The sale is saved on this phone.")
            OtherButton("Retry") { onRetry(sale) }
        }
        if (open) {
            HorizontalDivider()
            Receipt(sale)
            sale.serverOrderNo?.let { Text("Server order $it", color = InkMuted) }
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
    val failed = sale.copy(id = "2", upload = UploadState.FAILED, attempts = 5, uploadError = "HTTP 500")
    OrdersScreen(listOf(sale, failed), onRetry = {})
}
