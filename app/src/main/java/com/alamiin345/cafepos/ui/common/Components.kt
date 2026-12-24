package com.alamiin345.cafepos.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.Ink

@Composable
fun ScreenColumn(bottom: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(16.dp), content = content,
        )
        bottom()
    }
}

@Composable
fun ScreenTitle(text: String, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        action()
    }
}

@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, MaterialTheme.shapes.medium) { Text(text) }
}

@Composable
fun OtherButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick, modifier, shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(12.dp, 8.dp)) { Text(text) }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, color: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.medium, color, contentColor = Ink) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Stepper(name: String, quantity: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedIconButton({ onChange(-1) }, Modifier.semantics { contentDescription = "Remove one $name" }, quantity > 0) { Text("−") }
        Text("$quantity", Modifier.widthIn(min = 32.dp), textAlign = TextAlign.Center)
        OutlinedIconButton({ onChange(+1) }, Modifier.semantics { contentDescription = "Add one $name" }) { Text("+") }
    }
}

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
