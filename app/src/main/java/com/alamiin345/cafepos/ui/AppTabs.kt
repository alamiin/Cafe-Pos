package com.alamiin345.cafepos.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

enum class AppTab(val title: String) { SELL("Sell"), ORDERS("Orders"), SUMMARY("Summary"), TESTS("Tests") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTabs(tabs: List<AppTab>, selected: AppTab, onSelect: (AppTab) -> Unit) {
    PrimaryTabRow(tabs.indexOf(selected)) {
        tabs.forEach { tab -> Tab(tab == selected, { onSelect(tab) }, text = { Text(tab.title) }) }
    }
}
