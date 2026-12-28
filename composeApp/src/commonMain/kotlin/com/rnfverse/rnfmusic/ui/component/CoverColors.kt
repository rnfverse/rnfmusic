package com.rnfverse.rnfmusic.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.abs

/**
 * The colour that covers most of a picture, and the next most common one that looks different from it.
 * Near-black, near-white and grey pixels count for little, so a dark border does not win.
 */
fun ImageBitmap.dominantColors(): Pair<Color, Color>? =
    runCatching {
        val pixels = toPixelMap()
        val weight = HashMap<Int, Float>()
        val sum = HashMap<Int, FloatArray>()
        val stepX = (width / 64).coerceAtLeast(1)
        val stepY = (height / 64).coerceAtLeast(1)
        for (y in 0 until height step stepY) {
            for (x in 0 until width step stepX) {
                val c = pixels[x, y]
                val high = maxOf(c.red, c.green, c.blue)
                val colourful = high - minOf(c.red, c.green, c.blue)
                val w = if (high < 0.12f || colourful < 0.1f) 0.08f else 0.4f + colourful
                val key = ((c.red * 5).toInt() shl 8) or ((c.green * 5).toInt() shl 4) or (c.blue * 5).toInt()
                weight[key] = (weight[key] ?: 0f) + w
                val s = sum.getOrPut(key) { FloatArray(4) }
                s[0] += c.red
                s[1] += c.green
                s[2] += c.blue
                s[3] += 1f
            }
        }
        val ranked =
            weight.entries.sortedByDescending { it.value }.map { entry ->
                val s = sum.getValue(entry.key)
                Color(s[0] / s[3], s[1] / s[3], s[2] / s[3])
            }
        val first = ranked.first()
        val second =
            ranked.firstOrNull { abs(it.red - first.red) + abs(it.green - first.green) + abs(it.blue - first.blue) > 0.45f }
                ?: first
        first to second
    }.getOrNull()
