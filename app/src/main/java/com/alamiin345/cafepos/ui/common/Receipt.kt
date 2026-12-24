package com.alamiin345.cafepos.ui.common

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.alamiin345.cafepos.data.PaymentType
import com.alamiin345.cafepos.data.Sale
import com.alamiin345.cafepos.ui.theme.InkMuted

@Composable
fun Receipt(sale: Sale) {
    sale.order.lines.forEach { line ->
        val name = listOfNotNull(line.productName, line.sizeName).joinToString(", ")
        AmountRow("${line.quantity} × $name", amount(line.lineTotalPoisha))
        if (line.options.isNotEmpty()) {
            Text(line.optionsText(), color = InkMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
    HorizontalDivider()
    Bill(sale.order)
    sale.payments.forEach {
        val label = if (it.type == PaymentType.CARD) listOfNotNull("Paid by card", it.authCode).joinToString(" ") else "Cash received"
        AmountRow(label, amount(it.receivedPoisha))
    }
}
