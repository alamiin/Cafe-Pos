package com.alamiin345.cafepos.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {
    @Test fun `TC-01 latte with no size is blocked`() {
        assertEquals(listOf(Violation("size", "A size is required")), check(select("latte")))
    }

    @Test fun `TC-02 three extra shots are blocked`() {
        assertEquals(
            listOf(Violation("shots", "Shots: at most 2")),
            check(select("americano", "regular", "extra-shot" to 3)),
        )
    }

    @Test fun `TC-03 hazelnut without milk is blocked`() {
        assertEquals(
            listOf(Violation("R1", "Hazelnut requires Oat or Almond")),
            check(select("latte", "regular", "hazelnut" to 1)),
        )
    }

    @Test fun `TC-04 lists both violations`() {
        val violations = check(
            select(
                "latte",
                "large",
                "almond" to 1,
                "caramel" to 1,
                "hazelnut" to 1,
                "vanilla" to 1
            )
        )
        assertEquals(
            listOf(
                Violation("syrup", "Syrup: at most 2 different"),
                Violation("R2", "Almond cannot be combined with Caramel"),
            ),
            violations,
        )
    }

    @Test fun `X, Y and Z are valid, and so is a product without sizes`() {
        listOf(X, Y, Z, select("croissant")).forEach { assertTrue(check(it).isEmpty()) }
    }

    @Test fun `iced tea has no milk group`() {
        assertEquals(
            listOf(Violation("milk", "Oat is not available for Iced Tea")),
            check(select("iced-tea", "regular", "oat" to 1)),
        )
    }

    @Test fun `hazelnut is blocked on iced tea because it can have no milk`() {
        assertEquals(listOf("R1"), check(select("iced-tea", "regular", "hazelnut" to 1)).map { it.id })
    }

    @Test fun `max counts total units and maxPerOption counts each option`() {
        assertEquals(listOf("milk"), check(select("latte", "large", "oat" to 1, "almond" to 1)).map { it.id })
        assertEquals(
            listOf(Violation("syrup", "Syrup: at most 1 of Vanilla")),
            check(select("latte", "large", "vanilla" to 2)),
        )
    }

    @Test fun `zero quantity is the same as not selected`() {
        assertTrue(check(select("latte", "large", "hazelnut" to 0)).isEmpty())
    }

    @Test fun `unknown size, unknown option and negative quantity are blocked`() {
        assertEquals(listOf("size"), check(select("latte", "huge")).map { it.id })
        assertEquals(listOf("size"), check(select("croissant", "large")).map { it.id })
        assertEquals(listOf("tea-bag"), check(select("latte", "large", "tea-bag" to 1)).map { it.id })
        assertEquals(listOf("milk"), check(select("latte", "large", "oat" to -1)).map { it.id })
    }
}
