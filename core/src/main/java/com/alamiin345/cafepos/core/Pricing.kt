package com.alamiin345.cafepos.core

import kotlinx.serialization.Serializable
import java.time.Instant


@Serializable
data class OrderLine(val selection: Selection, val quantity: Int)

@Serializable
data class PricedOrder(
    val catalogVersion: Int,
    @Serializable(InstantSerializer::class) val pricedAt: Instant,
    val lines: List<PricedLine>,
    val promotions: List<Discount>,
    val subtotalPoisha: Long,
    val orderDiscount: Discount?,
    val coupon: CouponResult?,
    val vatPoisha: Long,
    val payablePoisha: Long,
) {
    val discountedSubtotalPoisha: Long get() = subtotalPoisha - (orderDiscount?.amountPoisha ?: 0)
    val roundingPoisha: Long get() = payablePoisha - discountedSubtotalPoisha - vatPoisha
}

@Serializable
data class PricedLine(
    val productId: String,
    val productName: String,
    val category: String,
    val sizeName: String?,
    val options: List<PricedOption>,
    val unitPricePoisha: Long,
    val quantity: Int,
    val lineTotalPoisha: Long,
)

@Serializable
data class PricedOption(val id: String, val name: String, val quantity: Int, val pricePoisha: Long)

@Serializable
data class Discount(val id: String, val name: String, val amountPoisha: Long)

@Serializable
data class CouponResult(val code: String, val status: CouponStatus)

@Serializable
enum class CouponStatus { APPLIED, NOT_BEST, EXPIRED, UNKNOWN }

fun priceOrder(lines: List<OrderLine>, catalog: Catalog, coupon: String?, serverTime: Instant): PricedOrder {
    val pricedLines = lines.map { priceLine(it, catalog) }
    val linesTotal = pricedLines.sumOf { it.lineTotalPoisha }

    val itemPromotions = itemPromotions(pricedLines, catalog, serverTime)
    val itemPromotionsTotal = itemPromotions.sumOf { it.amountPoisha }

    val subtotal = (linesTotal - itemPromotionsTotal).coerceAtLeast(0)

    val couponCode = coupon?.trim().orEmpty()
    val couponRule = findCoupon(couponCode, catalog)
    val couponDiscount = couponDiscount(couponRule, subtotal, serverTime)
    val orderDiscount = biggestDiscount(thresholdDiscounts(subtotal, catalog), couponDiscount)

    val discountedSubtotal = subtotal - (orderDiscount?.amountPoisha ?: 0)
    val vat = Money.percent(discountedSubtotal, catalog.vatBasisPoints)
    val payable = Money.roundToWholeBdt(discountedSubtotal + vat)

    return PricedOrder(
        catalogVersion = catalog.version,
        pricedAt = serverTime,
        lines = pricedLines,
        promotions = itemPromotions,
        subtotalPoisha = subtotal,
        orderDiscount = orderDiscount,
        coupon = couponResult(couponCode, couponRule, couponDiscount, orderDiscount),
        vatPoisha = vat,
        payablePoisha = payable,
    )
}

fun unitPrice(selection: Selection, catalog: Catalog): Long? = try {
    priceLine(OrderLine(selection, 1), catalog).unitPricePoisha
} catch (_: IllegalArgumentException) {
    null
}


private fun priceLine(line: OrderLine, catalog: Catalog): PricedLine {
    require(line.quantity > 0) { "Quantity must be positive" }

    val selection = line.selection
    val product = requireNotNull(catalog.product(selection.productId)) { "Unknown product ${selection.productId}" }
    val size = findSize(selection.sizeId, product)
    val options = priceOptions(selection.options, catalog)

    val sizePrice = size?.pricePoisha ?: 0
    val optionsPrice = options.sumOf { it.pricePoisha * it.quantity }
    val unitPrice = product.basePoisha + sizePrice + optionsPrice

    return PricedLine(
        productId = product.id,
        productName = product.name,
        category = product.category,
        sizeName = size?.name,
        options = options,
        unitPricePoisha = unitPrice,
        quantity = line.quantity,
        lineTotalPoisha = Math.multiplyExact(unitPrice, line.quantity.toLong()),
    )
}

private fun findSize(sizeId: String?, product: Product): SizeOption? {
    if (sizeId == null) return null
    return requireNotNull(product.sizes.find { it.id == sizeId }) { "Unknown size $sizeId" }
}

private fun priceOptions(quantities: Map<String, Int>, catalog: Catalog): List<PricedOption> {
    val selected = quantities.filterValues { it > 0 }
    return selected.map { (optionId, quantity) ->
        val option = requireNotNull(catalog.option(optionId)) { "Unknown option $optionId" }
        PricedOption(option.id, option.name, quantity, option.pricePoisha)
    }
}

private fun itemPromotions(lines: List<PricedLine>, catalog: Catalog, serverTime: Instant): List<Discount> =
    catalog.promotions.mapNotNull { promotion ->
        when (promotion) {
            is Promotion.CheapestFree ->
                Discount(promotion.id, promotion.name, cheapestFreeAmount(lines, promotion))
            is Promotion.HappyHour ->
                Discount(promotion.id, promotion.name, happyHourAmount(lines, promotion, serverTime))
            is Promotion.Threshold, is Promotion.Coupon -> null
        }
    }

private fun cheapestFreeAmount(lines: List<PricedLine>, promotion: Promotion.CheapestFree): Long {
    require(promotion.groupSize > 0) { "${promotion.id}: groupSize must be positive" }

    val cheapestLinesFirst = lines
        .filter { it.category == promotion.category }
        .sortedBy { it.unitPricePoisha }
    val totalUnits = cheapestLinesFirst.sumOf { it.quantity }

    var freeUnitsLeft = totalUnits / promotion.groupSize
    var freeAmount = 0L
    for (line in cheapestLinesFirst) {
        val freeUnitsInLine = minOf(freeUnitsLeft, line.quantity)
        freeAmount += line.unitPricePoisha * freeUnitsInLine
        freeUnitsLeft -= freeUnitsInLine
    }
    return freeAmount
}

private fun happyHourAmount(lines: List<PricedLine>, promotion: Promotion.HappyHour, serverTime: Instant): Long {
    if (!promotion.isActiveAt(serverTime)) return 0

    return lines
        .filter { it.category == promotion.category }
        .sumOf { Money.percent(it.lineTotalPoisha, promotion.basisPoints) }
}


private fun thresholdDiscounts(subtotal: Long, catalog: Catalog): List<Discount> =
    catalog.promotions
        .filterIsInstance<Promotion.Threshold>()
        .filter { subtotal >= it.minSubtotalPoisha }
        .map { Discount(it.id, it.name, minOf(it.offPoisha, subtotal)) }

private fun findCoupon(code: String, catalog: Catalog): Promotion.Coupon? {
    if (code.isEmpty()) return null
    return catalog.promotions
        .filterIsInstance<Promotion.Coupon>()
        .find { it.code.equals(code, ignoreCase = true) }
}

private fun couponDiscount(coupon: Promotion.Coupon?, subtotal: Long, serverTime: Instant): Discount? {
    if (coupon == null) return null
    val expired = serverTime >= coupon.expiresAt
    if (expired) return null

    val amount = Money.percent(subtotal, coupon.basisPoints)
    return Discount(coupon.id, coupon.name, minOf(amount, coupon.capPoisha))
}

private fun biggestDiscount(thresholds: List<Discount>, coupon: Discount?): Discount? {
    val candidates = thresholds + listOfNotNull(coupon)
    return candidates
        .filter { it.amountPoisha > 0 }
        .maxByOrNull { it.amountPoisha }
}

private fun couponResult(
    typedCode: String,
    rule: Promotion.Coupon?,
    couponDiscount: Discount?,
    orderDiscount: Discount?,
): CouponResult? {
    if (typedCode.isEmpty()) return null
    if (rule == null) return CouponResult(typedCode, CouponStatus.UNKNOWN)

    val status = when {
        couponDiscount == null -> CouponStatus.EXPIRED
        couponDiscount === orderDiscount -> CouponStatus.APPLIED
        else -> CouponStatus.NOT_BEST
    }
    return CouponResult(rule.code, status)
}
