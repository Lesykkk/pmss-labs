package com.example.drivingstyleanalyzer.repositories.settings

import com.example.drivingstyleanalyzer.models.RuleAction
import com.example.drivingstyleanalyzer.models.RuleAxis
import com.example.drivingstyleanalyzer.models.SmartRule

/** Stores smart rules as one string: `id;axis;threshold;action;enabled|...`. Broken parts are skipped. */
object RuleCodec {
    fun encode(rules: List<SmartRule>): String =
        rules.joinToString("|") { "${it.id};${it.axis.name};${it.threshold};${it.action.name};${it.enabled}" }

    fun decode(text: String): List<SmartRule> = text.split("|").mapNotNull(::decodeRule)

    private fun decodeRule(part: String): SmartRule? {
        val fields = part.split(";")
        if (fields.size != 5) return null
        return SmartRule(
            id = fields[0].toLongOrNull() ?: return null,
            axis = RuleAxis.entries.firstOrNull { it.name == fields[1] } ?: return null,
            threshold = fields[2].toFloatOrNull() ?: return null,
            action = RuleAction.entries.firstOrNull { it.name == fields[3] } ?: return null,
            enabled = fields[4].toBooleanStrictOrNull() ?: return null
        )
    }
}
