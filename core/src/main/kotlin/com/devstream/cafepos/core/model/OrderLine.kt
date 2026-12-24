package com.devstream.cafepos.core.model

/** What the cashier picked for one item. [options] maps option id to quantity. */
data class Selection(
    val sizeId: String? = null,
    val options: Map<String, Int> = emptyMap(),
) {
    init {
        require(options.values.all { it >= 0 }) { "Option quantity cannot be negative" }
    }
}

data class OrderLine(
    val productId: String,
    val selection: Selection,
    val quantity: Int,
) {
    init {
        require(quantity > 0) { "Line quantity must be positive" }
    }
}
