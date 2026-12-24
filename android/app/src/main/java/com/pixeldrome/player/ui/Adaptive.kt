package com.pixeldrome.player.ui

/**
 * Adaptive layout rules (phones, foldables, tablets).
 * Pure functions so the math is unit-testable.
 */

/** Album grid columns for a given screen width: ~160dp per cell, 2..6 columns. */
fun albumGridColumns(widthDp: Int): Int = (widthDp / 160).coerceIn(2, 6)

/** Detail screens cap their content width and center on wide screens. */
const val MAX_CONTENT_WIDTH_DP = 840
