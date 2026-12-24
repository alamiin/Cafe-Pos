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
    OrderLine(Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1, "vanilla" to 1)), 2),
    OrderLine(Selection("croissant"), 2),
    OrderLine(Selection("brownie"), 2),
)

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun OrderScreenPreview() = CafePosTheme {
    val quote = priceOrder(lines, catalog, "DEVS10", dhaka("2026-11-20T15:30:00"))
    OrderScreen(SellState(catalog, lines, quote, coupon = "DEVS10"), { _, _ -> }, {}, {})
}
