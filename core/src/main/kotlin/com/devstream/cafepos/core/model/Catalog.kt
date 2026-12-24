package com.devstream.cafepos.core.model

enum class Category { BEVERAGE, FOOD, BAKERY }

/** Everything the UI and engine know about products comes from here, never from code. */
data class Catalog(
    val version: Int,
    val products: List<Product>,
    val groups: List<ModifierGroup>,
    val rules: List<OptionRule>,
    // TODO Part B: describe the promotions (P1, P2, T1, C1) and VAT as catalog data.
)

data class Product(
    val id: String,
    val name: String,
    val category: Category,
    val basePoisha: Long,
    val sizes: List<Size> = emptyList(),
    val groupIds: List<String> = emptyList(),
)

data class Size(val id: String, val name: String, val extraPoisha: Long)

/** A null limit means the group does not have that limit. */
data class ModifierGroup(
    val id: String,
    val name: String,
    val options: List<ModifierOption>,
    val max: Int? = null,
    val maxDistinct: Int? = null,
    val maxPerOption: Int? = null,
)

data class ModifierOption(val id: String, val name: String, val pricePoisha: Long)

sealed interface OptionRule {
    val id: String
    val optionId: String

    data class Requires(
        override val id: String,
        override val optionId: String,
        val anyOf: Set<String>,
    ) : OptionRule

    data class Excludes(
        override val id: String,
        override val optionId: String,
        val noneOf: Set<String>,
    ) : OptionRule
}
