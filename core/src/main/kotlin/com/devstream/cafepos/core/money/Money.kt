package com.devstream.cafepos.core.money

/** 1 BDT = 100 poisha. All money in the app is a Long in poisha, never a Double. */
const val POISHA_PER_BDT = 100L

/** [percent]% of a non-negative amount, rounded half-up to the nearest poisha. */
fun percentOf(amountPoisha: Long, percent: Int): Long = divideHalfUp(amountPoisha * percent, 100)

/** Rounds a non-negative amount half-up to whole BDT. The result is still in poisha. */
fun roundToWholeBdt(amountPoisha: Long): Long = divideHalfUp(amountPoisha, POISHA_PER_BDT) * POISHA_PER_BDT

private fun divideHalfUp(value: Long, divisor: Long): Long {
    require(value >= 0) { "Money cannot be negative here" }
    return (value + divisor / 2) / divisor
}
