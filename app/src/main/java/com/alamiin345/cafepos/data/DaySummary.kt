package com.alamiin345.cafepos.data

data class TopItem(val name: String, val units: Int)

data class DaySummary(
    val orders: Int,
    val totalPoisha: Long,
    val cashPoisha: Long,
    val cardPoisha: Long,
    val topItem: TopItem?,
)

fun summarise(sales: List<Sale>): DaySummary {
    val payments = sales.flatMap { it.payments }
    fun paidBy(type: PaymentType) = payments.filter { it.type == type }.sumOf { it.amountPoisha }

    val topItem = sales.flatMap { it.order.lines }
        .groupBy { it.productName }
        .map { (name, lines) -> TopItem(name, lines.sumOf { it.quantity }) }
        .sortedBy { it.name }
        .maxByOrNull { it.units }

    return DaySummary(
        orders = sales.size,
        totalPoisha = sales.sumOf { it.order.payablePoisha },
        cashPoisha = paidBy(PaymentType.CASH),
        cardPoisha = paidBy(PaymentType.CARD),
        topItem = topItem,
    )
}
