package com.alamiin345.cafepos.ui.sell

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.ui.theme.CafePosTheme

private val lines = listOf(
    OrderLine(Selection("croissant"), 3),
    OrderLine(Selection("chicken-sandwich"), 1),
)

@Preview(name = "Empty order", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun EmptyOrderPreview() = CafePosTheme {
    SellScreen(SellState(catalog), onPick = {}, onViewOrder = {})
}

@Preview(name = "With items", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Preview(name = "With items, large text", showBackground = true, backgroundColor = 0xFFF3F6F4, fontScale = 1.5f)
@Composable
private fun WithItemsPreview() = CafePosTheme {
    val quote = priceOrder(lines, catalog, coupon = null, serverTime = dhaka("2026-11-20T09:00:00"))
    SellScreen(SellState(catalog, lines, quote), onPick = {}, onViewOrder = {})
}
