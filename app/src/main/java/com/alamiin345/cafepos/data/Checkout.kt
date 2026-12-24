package com.alamiin345.cafepos.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.alamiin345.cafepos.core.PricedOrder
import kotlinx.serialization.Serializable
import java.util.UUID

enum class CardState { PENDING, APPROVED, DECLINED, UNKNOWN, NOT_CHARGED }

@Serializable
data class CardCharge(
    val ref: String,
    val amountPoisha: Long,
    val state: CardState = CardState.PENDING,
    val authCode: String? = null,
    val reason: String? = null,
)

@Entity(tableName = "checkout")
data class Checkout(
    val saleId: String,
    val order: PricedOrder,
    val cards: List<CardCharge> = emptyList(),
    @PrimaryKey val id: Int = 1,
) {
    val approved: List<CardCharge> get() = cards.filter { it.state == CardState.APPROVED }
    val unsettled: CardCharge? get() = cards.find { it.state == CardState.PENDING || it.state == CardState.UNKNOWN }
    val remainingPoisha: Long get() = order.payablePoisha - approved.sumOf { it.amountPoisha }
    val canCancel: Boolean get() = approved.isEmpty() && unsettled == null

    fun settle(ref: String, result: CardResult) = copy(
        cards = cards.map {
            if (it.ref == ref) it.copy(state = result.state, authCode = result.authCode, reason = result.reason) else it
        },
    )

    companion object {
        fun of(order: PricedOrder) = Checkout(UUID.randomUUID().toString(), order)
    }
}
