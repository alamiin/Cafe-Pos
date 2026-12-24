package com.alamiin345.cafepos.ui.sell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.Catalog
import com.alamiin345.cafepos.core.ModifierGroup
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.unitPrice
import com.alamiin345.cafepos.core.validate
import com.alamiin345.cafepos.ui.common.MainButton
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.Stepper
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.CafePosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemSheet(editor: ItemEditor, catalog: Catalog, onChange: (Selection) -> Unit, onClose: () -> Unit, onAdd: () -> Unit) {
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null) {
        ItemContent(editor, catalog, onChange, onClose, onAdd)
    }
}

@Composable
private fun ItemContent(editor: ItemEditor, catalog: Catalog, onChange: (Selection) -> Unit, onClose: () -> Unit, onAdd: () -> Unit) {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
        ScreenTitle(editor.product.name) { TextButton(onClose) { Text("Close") } }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            Sizes(editor, onChange)
            catalog.groupsOf(editor.product).forEach { Options(it, editor.selection, onChange) }
        }
        Text(editor.violations.joinToString("\n") { it.message }, color = MaterialTheme.colorScheme.error, minLines = 2)
        val price = editor.pricePoisha?.let { ", ${taka(it)}" }.orEmpty()
        MainButton("Add to order$price", enabled = editor.violations.isEmpty(), onClick = onAdd)
    }
}

@Composable
private fun Sizes(editor: ItemEditor, onChange: (Selection) -> Unit) {
    if (editor.product.sizes.isEmpty()) return
    Choices("Size, required") {
        editor.product.sizes.forEach { size ->
            Choice(size.name, size.pricePoisha, size.id == editor.selection.sizeId) {
                onChange(editor.selection.copy(sizeId = size.id))
            }
        }
    }
}

@Composable
private fun Options(group: ModifierGroup, selection: Selection, onChange: (Selection) -> Unit) {
    val onlyOneEach = group.max == 1 || group.maxPerOption == 1
    Choices("${group.name}, ${limitText(group)}") {
        group.options.forEach { option ->
            val quantity = selection.options[option.id] ?: 0
            if (onlyOneEach) {
                Choice(option.name, option.pricePoisha, quantity > 0) {
                    onChange(selection.withOption(option.id, if (quantity > 0) 0 else 1))
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${option.name} ${extra(option.pricePoisha)}", Modifier.weight(1f))
                    Stepper(option.name, quantity) { onChange(selection.withOption(option.id, quantity + it)) }
                }
            }
        }
    }
}

@Composable
private fun Choices(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Choice(name: String, pricePoisha: Long, selected: Boolean, onClick: () -> Unit) =
    FilterChip(selected, onClick, label = { Text("$name ${extra(pricePoisha)}") })

private fun Selection.withOption(id: String, quantity: Int) =
    copy(options = if (quantity > 0) options + (id to quantity) else options - id)

private fun extra(pricePoisha: Long) = "+" + taka(pricePoisha).removePrefix("৳ ")

private fun limitText(group: ModifierGroup): String = when {
    group.maxDistinct != null -> "up to ${group.maxDistinct} different"
    group.max != null -> "up to ${group.max}"
    group.maxPerOption != null -> "up to ${group.maxPerOption} of each"
    else -> "optional"
}

@Composable
private fun ItemPreview(selection: Selection) = CafePosTheme {
    val product = catalog.product(selection.productId)!!
    val editor = ItemEditor(product, selection, unitPrice(selection, catalog), validate(selection, product, catalog))
    ItemContent(editor, catalog, onChange = {}, onClose = {}, onAdd = {})
}

@Preview(name = "Ready to add", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun ItemReadyPreview() = ItemPreview(Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1)))

@Preview(name = "With problems", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun ItemProblemsPreview() = ItemPreview(Selection("latte", options = mapOf("hazelnut" to 1)))
