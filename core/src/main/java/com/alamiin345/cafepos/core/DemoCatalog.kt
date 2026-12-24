package com.alamiin345.cafepos.core

import java.time.LocalTime

private val drinkGroups = listOf("milk", "shots", "syrup")

private fun sizes(largeExtraBdt: Long) = listOf(
    SizeOption("regular", "Regular", 0),
    SizeOption("large", "Large", Money.bdt(largeExtraBdt)),
)

val catalog = Catalog(
    version = 1,
    vatBasisPoints = 500,
    products = listOf(
        Product("americano", "Americano", "BEVERAGE", Money.bdt(180), sizes(40), drinkGroups),
        Product("latte", "Latte", "BEVERAGE", Money.bdt(220), sizes(50), drinkGroups),
        Product("iced-tea", "Iced Tea", "BEVERAGE", Money.bdt(120), sizes(30), listOf("syrup")),
        Product("chicken-sandwich", "Chicken Sandwich", "FOOD", Money.bdt(320)),
        Product("veg-wrap", "Veg Wrap", "FOOD", Money.bdt(260)),
        Product("croissant", "Croissant", "BAKERY", Money.bdt(150)),
        Product("brownie", "Brownie", "BAKERY", Money.bdt(120)),
    ),
    groups = listOf(
        ModifierGroup(
            "milk", "Milk", max = 1,
            options = listOf(
                ModifierOption("oat", "Oat", Money.bdt(60)),
                ModifierOption("almond", "Almond", Money.bdt(70)),
            ),
        ),
        ModifierGroup(
            "shots", "Shots", max = 2,
            options = listOf(ModifierOption("extra-shot", "Extra shot", Money.bdt(50))),
        ),
        ModifierGroup(
            "syrup", "Syrup", maxDistinct = 2, maxPerOption = 1,
            options = listOf(
                ModifierOption("vanilla", "Vanilla", Money.bdt(30)),
                ModifierOption("caramel", "Caramel", Money.bdt(30)),
                ModifierOption("hazelnut", "Hazelnut", Money.bdt(35)),
            ),
        ),
    ),
    rules = listOf(
        Rule.Requires("R1", "hazelnut", anyOf = listOf("oat", "almond")),
        Rule.Excludes("R2", "almond", noneOf = listOf("caramel")),
    ),
    promotions = listOf(
        Promotion.CheapestFree("P1", "Bakery 3-for-2", "BAKERY", groupSize = 3),
        Promotion.HappyHour("P2", "Happy hour 10%", "BEVERAGE", 1000, LocalTime.of(15, 0), LocalTime.of(17, 0)),
        Promotion.Threshold("T1", "80 off 1,000", minSubtotalPoisha = Money.bdt(1_000), offPoisha = Money.bdt(80)),
        Promotion.Coupon("C1", "Coupon DEVS10", "DEVS10", 1000, capPoisha = Money.bdt(120), dhaka("2026-12-01T00:00:00")),
    ),
)