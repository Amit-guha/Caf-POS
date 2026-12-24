package com.devstream.cafepos.core

import com.devstream.cafepos.core.model.Catalog
import com.devstream.cafepos.core.model.Category.BAKERY
import com.devstream.cafepos.core.model.Category.BEVERAGE
import com.devstream.cafepos.core.model.Category.FOOD
import com.devstream.cafepos.core.model.ModifierGroup
import com.devstream.cafepos.core.model.ModifierOption
import com.devstream.cafepos.core.model.OptionRule
import com.devstream.cafepos.core.model.Product
import com.devstream.cafepos.core.model.Promotion
import com.devstream.cafepos.core.model.Size
import java.time.Instant
import java.time.LocalTime

private fun sizes(largeExtraPoisha: Long) =
    listOf(Size("regular", "Regular", 0), Size("large", "Large", largeExtraPoisha))

/** Appendix A of the brief. */
val testCatalog = Catalog(
    version = 1,
    products = listOf(
        Product("americano", "Americano", BEVERAGE, 180_00, sizes(40_00), listOf("milk", "shots", "syrup")),
        Product("latte", "Latte", BEVERAGE, 220_00, sizes(50_00), listOf("milk", "shots", "syrup")),
        Product("iced-tea", "Iced Tea", BEVERAGE, 120_00, sizes(30_00), listOf("syrup")),
        Product("chicken-sandwich", "Chicken Sandwich", FOOD, 320_00),
        Product("veg-wrap", "Veg Wrap", FOOD, 260_00),
        Product("croissant", "Croissant", BAKERY, 150_00),
        Product("brownie", "Brownie", BAKERY, 120_00),
    ),
    groups = listOf(
        ModifierGroup(
            id = "milk",
            name = "Milk",
            options = listOf(ModifierOption("oat", "Oat", 60_00), ModifierOption("almond", "Almond", 70_00)),
            max = 1,
        ),
        ModifierGroup(
            id = "shots",
            name = "Shots",
            options = listOf(ModifierOption("extra-shot", "Extra shot", 50_00)),
            max = 2,
        ),
        ModifierGroup(
            id = "syrup",
            name = "Syrup",
            options = listOf(
                ModifierOption("vanilla", "Vanilla", 30_00),
                ModifierOption("caramel", "Caramel", 30_00),
                ModifierOption("hazelnut", "Hazelnut", 35_00),
            ),
            maxDistinct = 2,
            maxPerOption = 1,
        ),
    ),
    rules = listOf(
        OptionRule.Requires("R1", "hazelnut", anyOf = setOf("oat", "almond")),
        OptionRule.Excludes("R2", "almond", noneOf = setOf("caramel")),
    ),
    promotions = listOf(
        Promotion.CheapestFree("P1", BAKERY, groupSize = 3),
        Promotion.HappyHour("P2", BEVERAGE, percent = 10, from = LocalTime.of(15, 0), until = LocalTime.of(17, 0)),
        Promotion.SpendAndSave("T1", minSubtotalPoisha = 1_000_00, amountOffPoisha = 80_00),
        Promotion.Coupon(
            id = "C1",
            code = "DEVS10",
            percent = 10,
            capPoisha = 120_00,
            expiresAt = Instant.parse("2026-12-01T00:00:00+06:00"),
        ),
    ),
    vatPercent = 5,
)
