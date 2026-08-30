package me.wehrfritz.equilibrium.util

/**
 * Ported from `Extensions/String+SpacedStrings.swift`. Joins the non-blank parts with a
 * single space — e.g. a device's manufacturer + model.
 *
 * The Swift original only skipped `nil` (not `""`) and left a trailing space when the
 * last element was `nil`; this version skips blanks and never leaves stray spaces.
 */
fun Iterable<String?>.spacedString(): String =
    filterNot { it.isNullOrEmpty() }.joinToString(" ")

fun spacedString(vararg parts: String?): String = parts.asIterable().spacedString()
