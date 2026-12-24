package com.devstream.cafepos.core.rules

import com.devstream.cafepos.core.model.Catalog
import com.devstream.cafepos.core.model.ModifierGroup
import com.devstream.cafepos.core.model.OptionRule
import com.devstream.cafepos.core.model.Product
import com.devstream.cafepos.core.model.Selection

/** [sourceId] is the id of the group or rule that was broken. */
data class Violation(val sourceId: String, val message: String)

const val SIZE_RULE_ID = "size"

/** Returns every violation, not just the first. An empty list means the item can be ordered. */
fun validate(selection: Selection, product: Product, catalog: Catalog): List<Violation> {
    // An option left at quantity 0 counts as not picked.
    val picked = selection.options.filterValues { it > 0 }
    val groups = catalog.groups.filter { it.id in product.groupIds }

    return checkSize(selection.sizeId, product) +
        checkOffered(picked, product, groups, catalog) +
        groups.flatMap { checkLimits(picked, it) } +
        catalog.rules.mapNotNull { checkRule(picked, it, catalog) }
}

private fun checkSize(sizeId: String?, product: Product): List<Violation> {
    val message = when {
        product.sizes.isEmpty() && sizeId != null -> "${product.name} has no sizes"
        product.sizes.isEmpty() -> null
        sizeId == null -> "Choose a size"
        product.sizes.none { it.id == sizeId } -> "This size is not available for ${product.name}"
        else -> null
    }
    return listOfNotNull(message?.let { Violation(SIZE_RULE_ID, it) })
}

/** Options may only come from the groups that the product lists. */
private fun checkOffered(
    picked: Map<String, Int>,
    product: Product,
    groups: List<ModifierGroup>,
    catalog: Catalog,
): List<Violation> {
    val offered = groups.flatMap { it.options }.map { it.id }.toSet()
    return picked.keys.filter { it !in offered }.map { optionId ->
        val groupId = catalog.groups.find { group -> group.options.any { it.id == optionId } }?.id
        Violation(
            groupId ?: optionId,
            "${catalog.optionName(optionId)} is not available for ${product.name}",
        )
    }
}

private fun checkLimits(picked: Map<String, Int>, group: ModifierGroup): List<Violation> {
    val inGroup = group.options.filter { it.id in picked }
    val units = inGroup.sumOf { picked.getValue(it.id) }

    return buildList {
        if (group.max != null && units > group.max) {
            add(Violation(group.id, "${group.name}: at most ${group.max}"))
        }
        if (group.maxDistinct != null && inGroup.size > group.maxDistinct) {
            add(Violation(group.id, "${group.name}: at most ${group.maxDistinct} different"))
        }
        if (group.maxPerOption != null) {
            inGroup.filter { picked.getValue(it.id) > group.maxPerOption }.forEach {
                add(Violation(group.id, "${it.name}: at most ${group.maxPerOption}"))
            }
        }
    }
}

private fun checkRule(picked: Map<String, Int>, rule: OptionRule, catalog: Catalog): Violation? {
    if (rule.optionId !in picked) return null
    val name = catalog.optionName(rule.optionId)

    return when (rule) {
        is OptionRule.Requires ->
            if (rule.anyOf.any { it in picked }) {
                null
            } else {
                Violation(rule.id, "$name requires ${rule.anyOf.joinToString(" or ", transform = catalog::optionName)}")
            }

        is OptionRule.Excludes -> {
            val clashes = rule.noneOf.filter { it in picked }
            if (clashes.isEmpty()) {
                null
            } else {
                Violation(rule.id, "$name cannot be combined with ${clashes.joinToString(transform = catalog::optionName)}")
            }
        }
    }
}

private fun Catalog.optionName(optionId: String): String =
    groups.flatMap { it.options }.find { it.id == optionId }?.name ?: optionId
