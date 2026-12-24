package com.alamiin345.cafepos.ui.payment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alamiin345.cafepos.data.CardCharge
import com.alamiin345.cafepos.data.CardState
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.MainButton
import com.alamiin345.cafepos.ui.common.OtherButton
import com.alamiin345.cafepos.ui.common.taka
import com.alamiin345.cafepos.ui.theme.Amber
import com.alamiin345.cafepos.ui.theme.AmberTint
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import com.alamiin345.cafepos.ui.theme.Red
import com.alamiin345.cafepos.ui.theme.RedTint

@Composable
internal fun WaitingForCard(charge: CardCharge) = AppCard {
    Text("Waiting for the card", style = MaterialTheme.typography.titleLarge)
    Text("Charging ${taka(charge.amountPoisha)}. Do not charge the card again.")
    LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
internal fun CardDeclined(charge: CardCharge) = AppCard(color = RedTint) {
    Text("Card declined", color = Red, style = MaterialTheme.typography.titleLarge)
    val reason = when (charge.reason) {
        "INSUFFICIENT_FUNDS" -> "Not enough funds on this card."
        null -> "The terminal refused this card."
        else -> "The terminal answered ${charge.reason}."
    }
    Text("$reason No money was taken. Take cash or try another card.")
}

@Composable
internal fun CardNotKnown(charge: CardCharge, onCheckAgain: () -> Unit, onResolve: (charged: Boolean) -> Unit) =
    AppCard(color = AmberTint) {
        Text("Result not known", color = Amber, style = MaterialTheme.typography.titleLarge)
        Text(
            "The card may have been charged ${taka(charge.amountPoisha)}. " +
                "Check the terminal or its slip before you take another payment.",
        )
        MainButton("Check status again", onClick = onCheckAgain)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OtherButton("It was charged", Modifier.weight(1f)) { onResolve(true) }
            OtherButton("Not charged", Modifier.weight(1f)) { onResolve(false) }
        }
    }

@Preview(name = "Waiting", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun WaitingForCardPreview() = CafePosTheme { WaitingForCard(CardCharge("C1", 10_000)) }

@Preview(name = "Declined", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun CardDeclinedPreview() = CafePosTheme {
    CardDeclined(CardCharge("C1", 10_000, CardState.DECLINED, reason = "INSUFFICIENT_FUNDS"))
}

@Preview(name = "Not known", showBackground = true, backgroundColor = 0xFFF3F6F4)
@Composable
private fun CardNotKnownPreview() = CafePosTheme {
    CardNotKnown(CardCharge("C1", 10_000, CardState.UNKNOWN), onCheckAgain = {}, onResolve = {})
}
