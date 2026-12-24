package com.alamiin345.cafepos.ui.sell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.Product
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.MainButton
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.InkMuted

@Composable
fun SellScreen(state: SellState, onPick: (Product) -> Unit, onViewOrder: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.weight(1f), contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { ScreenTitle("New order") }
            state.catalog.products.groupBy { it.category }.forEach { (category, products) ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(category.lowercase().replaceFirstChar { it.uppercase() }, color = InkMuted)
                }
                items(products) { product -> ProductCard(product) { onPick(product) } }
            }
        }
        OrderTotal(state, onViewOrder)
    }
}

@Composable
private fun ProductCard(product: Product, onClick: () -> Unit) {
    AppCard(Modifier.clickable(onClick = onClick)) {
        Text(product.name, style = MaterialTheme.typography.labelMedium)
        Text(taka(product.basePoisha), color = InkMuted)
    }
}

@Composable
private fun OrderTotal(state: SellState, onViewOrder: () -> Unit) {
    val items = state.lines.sumOf { it.quantity }
    val label = when (items) {
        0 -> "Tap an item to start"
        1 -> "1 item"
        else -> "$items items"
    }
    Column(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
        AmountRow(label, state.quote?.let { taka(it.payablePoisha) }.orEmpty(), style = MaterialTheme.typography.titleLarge)
        MainButton("View order", enabled = items > 0, onClick = onViewOrder)
    }
}
