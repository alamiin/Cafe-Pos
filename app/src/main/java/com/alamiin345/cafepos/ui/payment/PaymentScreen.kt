package com.alamiin345.cafepos.ui.payment

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.core.Money
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.data.CardCharge
import com.alamiin345.cafepos.data.CardState
import com.alamiin345.cafepos.data.Checkout
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.MainButton
import com.alamiin345.cafepos.ui.common.OtherButton
import com.alamiin345.cafepos.ui.common.ScreenColumn
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.GreenTint
import com.alamiin345.cafepos.ui.theme.InkMuted

@Composable
fun PaymentScreen(
    checkout: Checkout,
    saving: Boolean,
    error: String?,
    onCash: (receivedPoisha: Long) -> Unit,
    onCard: (amountPoisha: Long) -> Unit,
    onCheckAgain: (ref: String) -> Unit,
    onResolve: (ref: String, charged: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val canLeave = checkout.canCancel && !saving
    BackHandler { if (canLeave) onBack() }
    ScreenColumn {
        ScreenTitle("Payment") { if (canLeave) TextButton(onBack) { Text("Back to order") } }
        Column {
            Text("Left to pay", color = InkMuted)
            Text(taka(checkout.remainingPoisha), style = MaterialTheme.typography.displayLarge)
            if (checkout.approved.isNotEmpty()) Text("of ${taka(checkout.order.payablePoisha)}", color = InkMuted)
        }
        checkout.approved.forEach { AppCard(color = GreenTint) { AmountRow("Card approved", taka(it.amountPoisha)) } }
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)

        val lastCard = checkout.cards.lastOrNull()
        when (lastCard?.state) {
            CardState.PENDING -> WaitingForCard(lastCard)
            CardState.UNKNOWN -> CardNotKnown(lastCard, { onCheckAgain(lastCard.ref) }, { onResolve(lastCard.ref, it) })
            else -> {
                if (lastCard?.state == CardState.DECLINED) CardDeclined(lastCard)
                Tender(checkout.remainingPoisha, saving, onCash, onCard)
            }
        }
    }
}

@Composable
private fun Tender(duePoisha: Long, saving: Boolean, onCash: (Long) -> Unit, onCard: (Long) -> Unit) {
    val due = duePoisha / Money.POISHA_PER_BDT
    var byCard by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable(due, byCard) { mutableStateOf(if (byCard) "$due" else "") }
    val amount = Money.bdt(text.toLongOrNull() ?: 0)
    val focus = LocalFocusManager.current

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!byCard, { byCard = false }, label = { Text("Cash") })
        FilterChip(byCard, { byCard = true }, label = { Text("Card") })
    }
    OutlinedTextField(
        text, { new -> text = new.filter { it in '0'..'9' }.take(7) }, Modifier.fillMaxWidth(),
        label = { Text(if (byCard) "Card amount" else "Cash received") }, singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    if (byCard) {
        Text("Enter less than ${taka(duePoisha)} to split the payment.", color = InkMuted)
        MainButton("Charge card", enabled = amount in 1..duePoisha && !saving) {
            focus.clearFocus()
            onCard(amount)
        }
    } else {
        CashHelp(text, amount, duePoisha) { text = it }
        MainButton("Complete sale", enabled = text.isNotEmpty() && amount >= duePoisha && !saving) {
            focus.clearFocus()
            onCash(amount)
        }
    }
}

@Composable
private fun CashHelp(text: String, receivedPoisha: Long, duePoisha: Long, onPick: (String) -> Unit) {
    val due = duePoisha / Money.POISHA_PER_BDT
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OtherButton("Exact ${bdtText(due)}") { onPick("$due") }
        likelyCash(due).forEach { note -> OtherButton(bdtText(note)) { onPick("$note") } }
    }
    when {
        text.isEmpty() -> Text("Cash comes last. To split the payment, charge the card first.", color = InkMuted)
        receivedPoisha < duePoisha -> Text("Cash must cover ${taka(duePoisha)}", color = MaterialTheme.colorScheme.error)
        else -> AmountRow("Change to give", taka(receivedPoisha - duePoisha), style = MaterialTheme.typography.headlineSmall)
    }
}

private fun bdtText(bdt: Long) = taka(Money.bdt(bdt)).removePrefix("৳ ")

private fun likelyCash(due: Long): List<Long> = listOf(100L, 500L, 1_000L)
    .map { note -> (due + note - 1) / note * note }
    .filter { it > due }
    .distinct()
    .take(2)

@Composable
private fun PaymentWith(vararg cards: CardState) = CafePosTheme {
    val order = priceOrder(listOf(OrderLine(Selection("croissant"), 3)), catalog, coupon = null, serverTime = dhaka("2026-11-20T09:00:00"))
    val charges = cards.mapIndexed { index, state -> CardCharge("C$index", amountPoisha = 10_000, state = state) }
    PaymentScreen(Checkout("1", order, charges), saving = false, error = null, {}, {}, {}, { _, _ -> }, {})
}

@Preview(name = "Cash", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun CashPreview() = PaymentWith()

@Preview(name = "Waiting", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun WaitingPreview() = PaymentWith(CardState.PENDING)

@Preview(name = "Approved, then declined", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun DeclinedPreview() = PaymentWith(CardState.APPROVED, CardState.DECLINED)

@Preview(name = "Not known", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun NotKnownPreview() = PaymentWith(CardState.UNKNOWN)
