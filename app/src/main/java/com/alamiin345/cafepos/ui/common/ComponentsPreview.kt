package com.alamiin345.cafepos.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alamiin345.cafepos.ui.theme.CafePosTheme

@Preview(showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun ComponentsPreview() = CafePosTheme {
    ScreenColumn {
        ScreenTitle("Current order") { OtherButton("Add items") {} }
        AppCard {
            AmountRow("Latte, Large", amount(82_000))
            Stepper("Latte", quantity = 2) {}
        }
        AmountRow("Payable", taka(109_400))
        MainButton("Take payment") {}
        MainButton("Not ready", enabled = false) {}
    }
}
