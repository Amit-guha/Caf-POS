package com.devstream.cafepos.core

import com.devstream.cafepos.core.model.Selection
import com.devstream.cafepos.core.rules.Violation
import com.devstream.cafepos.core.rules.validate
import org.junit.Assert.assertEquals
import org.junit.Test

class ValidateTest {

    private fun check(productId: String, sizeId: String?, vararg options: Pair<String, Int>): List<Violation> =
        validate(
            Selection(sizeId, mapOf(*options)),
            testCatalog.products.single { it.id == productId },
            testCatalog,
        )

    private val none = emptyList<Violation>()

    @Test fun `TC-01 latte with no size is blocked`() {
        assertEquals(listOf(Violation("size", "Choose a size")), check("latte", null))
    }

    @Test fun `TC-02 three extra shots are blocked`() {
        assertEquals(
            listOf(Violation("shots", "Shots: at most 2")),
            check("americano", "regular", "extra-shot" to 3),
        )
    }

    @Test fun `TC-03 hazelnut without milk is blocked`() {
        assertEquals(
            listOf(Violation("R1", "Hazelnut requires Oat or Almond")),
            check("latte", "regular", "hazelnut" to 1),
        )
    }

    @Test fun `TC-04 both violations are listed`() {
        assertEquals(
            listOf(
                Violation("syrup", "Syrup: at most 2 different"),
                Violation("R2", "Almond cannot be combined with Caramel"),
            ),
            check("latte", "large", "almond" to 1, "caramel" to 1, "hazelnut" to 1, "vanilla" to 1),
        )
    }

    @Test fun `valid items have no violations`() {
        assertEquals(none, check("latte", "large", "oat" to 1, "extra-shot" to 1, "vanilla" to 1))
        assertEquals(none, check("americano", "regular", "extra-shot" to 2, "caramel" to 1))
        assertEquals(none, check("latte", "regular", "almond" to 1, "hazelnut" to 1))
        assertEquals(none, check("croissant", null))
    }

    @Test fun `max counts units across the whole group`() {
        assertEquals(listOf("milk"), check("latte", "regular", "oat" to 1, "almond" to 1).map { it.sourceId })
    }

    @Test fun `the same syrup twice is blocked`() {
        assertEquals(
            listOf(Violation("syrup", "Vanilla: at most 1")),
            check("iced-tea", "regular", "vanilla" to 2),
        )
    }

    @Test fun `an option from a group the product does not list is blocked`() {
        assertEquals(
            listOf(Violation("milk", "Oat is not available for Iced Tea")),
            check("iced-tea", "regular", "oat" to 1),
        )
    }

    @Test fun `an option at quantity zero counts as not picked`() {
        assertEquals(none, check("latte", "regular", "hazelnut" to 0))
        assertEquals(listOf("R1"), check("latte", "regular", "hazelnut" to 1, "oat" to 0).map { it.sourceId })
    }

    @Test fun `a size that the product does not have is blocked`() {
        assertEquals(listOf("size"), check("croissant", "large").map { it.sourceId })
        assertEquals(listOf("size"), check("latte", "huge").map { it.sourceId })
    }

    @Test fun `limits come from the catalog`() {
        val relaxed = testCatalog.copy(
            groups = testCatalog.groups.map { if (it.id == "shots") it.copy(max = 3) else it },
        )
        val latte = relaxed.products.single { it.id == "latte" }
        assertEquals(none, validate(Selection("regular", mapOf("extra-shot" to 3)), latte, relaxed))
    }
}
