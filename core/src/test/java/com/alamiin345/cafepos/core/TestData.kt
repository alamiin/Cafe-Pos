package com.alamiin345.cafepos.core

import java.time.Instant
import java.time.LocalDateTime

fun dhaka(text: String): Instant = LocalDateTime.parse(text).atZone(BUSINESS_ZONE).toInstant()

fun select(product: String, size: String? = null, vararg options: Pair<String, Int>) =
    Selection(product, size, options.toMap())

fun check(selection: Selection) = validate(selection, catalog.product(selection.productId)!!, catalog)

val X = select("latte", "large", "oat" to 1, "extra-shot" to 1, "vanilla" to 1)
val Y = select("americano", "regular", "extra-shot" to 2, "caramel" to 1)
val Z = select("iced-tea", "large", "vanilla" to 1)

fun tc06Lines(brownies: Int = 2) = listOf(
    OrderLine(X, 2),
    OrderLine(select("croissant"), 2),
    OrderLine(select("brownie"), brownies),
)

fun PricedOrder.promo(id: String): Long = promotions.single { it.id == id }.amountPoisha
