package com.alamiin345.cafepos.core

import kotlinx.serialization.Serializable


@Serializable
data class Selection(
    val productId: String,
    val sizeId: String? = null,
    val options: Map<String, Int> = emptyMap(),
)

data class Violation(val id: String, val message: String) {
    companion object {
        const val SIZE = "size"
        const val PRODUCT = "product"
    }
}

fun validate(selection: Selection, product: Product, catalog: Catalog): List<Violation> {
    val picked = selection.options.filterValues { it != 0 }

    return productViolations(selection, product) +
        sizeViolations(selection.sizeId, product) +
        optionViolations(picked, product, catalog) +
        catalog.groupsOf(product).flatMap { limitViolations(it, picked) } +
        catalog.rules.mapNotNull { ruleViolation(it, picked.keys, catalog) }
}

private fun productViolations(selection: Selection, product: Product): List<Violation> {
    if (selection.productId == product.id) return emptyList()
    return listOf(Violation(Violation.PRODUCT, "Selection is for a different product"))
}

private fun sizeViolations(sizeId: String?, product: Product): List<Violation> {
    val hasSizes = product.sizes.isNotEmpty()
    val message = when {
        !hasSizes && sizeId == null -> null
        !hasSizes -> "${product.name} has no sizes"
        sizeId == null -> "A size is required"
        product.sizes.none { it.id == sizeId } -> "That size is not available for ${product.name}"
        else -> null
    }
    return if (message == null) emptyList() else listOf(Violation(Violation.SIZE, message))
}

private fun optionViolations(picked: Map<String, Int>, product: Product, catalog: Catalog): List<Violation> {
    val offeredIds = catalog.groupsOf(product).flatMap { it.options }.map { it.id }

    return picked.mapNotNull { (optionId, quantity) ->
        val group = catalog.groups.find { group -> group.options.any { it.id == optionId } }
        val violationId = group?.id ?: optionId
        val name = catalog.nameOf(optionId)
        when {
            optionId !in offeredIds -> Violation(violationId, "$name is not available for ${product.name}")
            quantity < 0 -> Violation(violationId, "$name quantity cannot be negative")
            else -> null
        }
    }
}

private fun limitViolations(group: ModifierGroup, picked: Map<String, Int>): List<Violation> {
    val pickedOptions = group.options.filter { it.id in picked }
    val totalQuantity = pickedOptions.sumOf { picked.getValue(it.id) }
    val violations = mutableListOf<Violation>()

    if (group.max != null && totalQuantity > group.max) {
        violations += Violation(group.id, "${group.name}: at most ${group.max}")
    }
    if (group.maxDistinct != null && pickedOptions.size > group.maxDistinct) {
        violations += Violation(group.id, "${group.name}: at most ${group.maxDistinct} different")
    }
    if (group.maxPerOption != null) {
        for (option in pickedOptions) {
            if (picked.getValue(option.id) > group.maxPerOption) {
                violations += Violation(group.id, "${group.name}: at most ${group.maxPerOption} of ${option.name}")
            }
        }
    }
    return violations
}

private fun ruleViolation(rule: Rule, pickedIds: Set<String>, catalog: Catalog): Violation? {
    if (rule.optionId !in pickedIds) return null
    val name = catalog.nameOf(rule.optionId)

    return when (rule) {
        is Rule.Requires -> {
            val hasOneOfThem = rule.anyOf.any { it in pickedIds }
            if (hasOneOfThem) null
            else Violation(rule.id, "$name requires ${catalog.namesOf(rule.anyOf)}")
        }

        is Rule.Excludes -> {
            val clashes = rule.noneOf.filter { it in pickedIds }
            if (clashes.isEmpty()) null
            else Violation(rule.id, "$name cannot be combined with ${catalog.namesOf(clashes)}")
        }
    }
}

private fun Catalog.nameOf(optionId: String): String = option(optionId)?.name ?: optionId

private fun Catalog.namesOf(optionIds: List<String>): String = optionIds.joinToString(" or ") { nameOf(it) }
