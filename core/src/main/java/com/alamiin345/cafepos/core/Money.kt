package com.alamiin345.cafepos.core

object Money {
    const val POISHA_PER_BDT = 100L
    private const val BASIS_POINTS = 10_000L

    fun bdt(amount: Long): Long = Math.multiplyExact(amount, POISHA_PER_BDT)

    fun percent(poisha: Long, basisPoints: Int): Long =
        divideHalfUp(Math.multiplyExact(poisha, basisPoints.toLong()), BASIS_POINTS)

    fun roundToWholeBdt(poisha: Long): Long =
        divideHalfUp(poisha, POISHA_PER_BDT) * POISHA_PER_BDT

    fun format(poisha: Long): String {
        val sign = if (poisha < 0) "-" else ""
        val amount = Math.abs(poisha)
        val wholeBdt = withThousandsCommas(amount / POISHA_PER_BDT)
        val fraction = (amount % POISHA_PER_BDT).toString().padStart(2, '0')
        return "$sign$wholeBdt.$fraction"
    }

    private fun withThousandsCommas(number: Long): String =
        number.toString().reversed().chunked(3).joinToString(",").reversed()

    private fun divideHalfUp(value: Long, divisor: Long): Long {
        require(value >= 0) { "Money amounts must not be negative: $value" }
        return Math.addExact(value, divisor / 2) / divisor
    }
}
