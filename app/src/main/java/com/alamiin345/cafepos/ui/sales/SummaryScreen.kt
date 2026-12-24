package com.alamiin345.cafepos.ui.sales

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alamiin345.cafepos.data.DaySummary
import com.alamiin345.cafepos.data.TopItem
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.ScreenColumn
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.InkMuted
import java.time.LocalDate

@Composable
fun SummaryScreen(day: LocalDate, summary: DaySummary, onDay: (LocalDate) -> Unit, onToday: () -> Unit) {
    val title = MaterialTheme.typography.titleMedium
    ScreenColumn {
        ScreenTitle("Sales summary") { DayButton(day, onDay, onToday) }
        AppCard {
            Text("Total sales", color = InkMuted)
            Text(taka(summary.totalPoisha), style = MaterialTheme.typography.displayMedium)
            Text(if (summary.orders == 1) "1 order" else "${summary.orders} orders", color = InkMuted)
            HorizontalDivider()
            AmountRow("Cash", taka(summary.cashPoisha), style = title)
            AmountRow("Card", taka(summary.cardPoisha), style = title)
        }
        AppCard {
            Text("Top item", color = InkMuted)
            AmountRow(summary.topItem?.name ?: "None yet", summary.topItem?.let { "${it.units} sold" }.orEmpty(), style = title)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun SummaryScreenPreview() = CafePosTheme {
    val summary = DaySummary(orders = 6, totalPoisha = 491_400, cashPoisha = 232_500, cardPoisha = 258_900, TopItem("Croissant", 9))
    SummaryScreen(LocalDate.of(2026, 11, 20), summary, onDay = {}, onToday = {})
}
