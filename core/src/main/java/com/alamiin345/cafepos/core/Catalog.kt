package com.alamiin345.cafepos.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalTime

@Serializable
data class Catalog(
    val version: Int,
    val vatBasisPoints: Int,
    val products: List<Product>,
    val groups: List<ModifierGroup> = emptyList(),
    val rules: List<Rule> = emptyList(),
    val promotions: List<Promotion> = emptyList(),
) {
    fun product(id: String): Product? = products.find { it.id == id }
    fun group(id: String): ModifierGroup? = groups.find { it.id == id }
    fun option(id: String): ModifierOption? = groups.flatMap { it.options }.find { it.id == id }
    fun groupsOf(product: Product): List<ModifierGroup> = product.groupIds.mapNotNull { group(it) }
}

@Serializable
data class Product(
    val id: String,
    val name: String,
    val category: String,
    val basePoisha: Long,
    val sizes: List<SizeOption> = emptyList(),
    val groupIds: List<String> = emptyList(),
)

@Serializable
data class SizeOption(val id: String, val name: String, val pricePoisha: Long)

@Serializable
data class ModifierGroup(
    val id: String,
    val name: String,
    val options: List<ModifierOption>,
    val max: Int? = null,
    val maxDistinct: Int? = null,
    val maxPerOption: Int? = null,
)

@Serializable
data class ModifierOption(val id: String, val name: String, val pricePoisha: Long)

@Serializable
sealed interface Rule {
    val id: String

    val optionId: String

    @Serializable
    @SerialName("requires")
    data class Requires(override val id: String, override val optionId: String, val anyOf: List<String>) : Rule

    @Serializable
    @SerialName("excludes")
    data class Excludes(override val id: String, override val optionId: String, val noneOf: List<String>) : Rule
}

@Serializable
sealed interface Promotion {
    val id: String
    val name: String

    @Serializable
    @SerialName("cheapestFree")
    data class CheapestFree(
        override val id: String,
        override val name: String,
        val category: String,
        val groupSize: Int,
    ) : Promotion

    @Serializable
    @SerialName("happyHour")
    data class HappyHour(
        override val id: String,
        override val name: String,
        val category: String,
        val basisPoints: Int,
        @Serializable(LocalTimeSerializer::class) val from: LocalTime,
        @Serializable(LocalTimeSerializer::class) val until: LocalTime,
    ) : Promotion {
        fun isActiveAt(serverTime: Instant): Boolean {
            val time = serverTime.businessTime()
            return time >= from && time < until
        }
    }

    @Serializable
    @SerialName("threshold")
    data class Threshold(
        override val id: String,
        override val name: String,
        val minSubtotalPoisha: Long,
        val offPoisha: Long,
    ) : Promotion

    @Serializable
    @SerialName("coupon")
    data class Coupon(
        override val id: String,
        override val name: String,
        val code: String,
        val basisPoints: Int,
        val capPoisha: Long,
        @Serializable(InstantSerializer::class) val expiresAt: Instant,
    ) : Promotion
}
