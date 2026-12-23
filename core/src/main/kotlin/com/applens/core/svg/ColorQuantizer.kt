package com.applens.core.svg

import com.applens.core.image.RgbaImage
import kotlin.math.roundToInt

/** 量化结果：调色板 ARGB、每像素色类索引（-1 表示透明）、每个色类像素数。 */
data class PaletteResult(
    val palette: IntArray,
    val indices: IntArray,
    val colorCounts: IntArray,
)

/**
 * 中位切分（Median Cut）色彩量化。
 * [threshold]（64–192）同时控制低 alpha 剔除阈值（threshold/4）与通道量化步长
 * （max(1, threshold/64)），值越大色块越平整、路径数越少。
 */
object ColorQuantizer {

    fun quantize(image: RgbaImage, maxColors: Int, threshold: Int = 128): PaletteResult {
        val colorLimit = maxColors.coerceIn(2, 32)
        val alphaCutoff = (threshold.coerceIn(64, 192) / 4).coerceIn(16, 48)
        val step = (threshold.coerceIn(64, 192) / 64).coerceIn(1, 3)
        val size = image.width * image.height
        val indices = IntArray(size) { -1 }
        val histogram = HashMap<Int, Int>(4096)

        for (i in 0 until size) {
            val c = image.pixels[i]
            val a = RgbaImage.alpha(c)
            if (a < alphaCutoff) continue
            val r = (RgbaImage.red(c) / step) * step
            val g = (RgbaImage.green(c) / step) * step
            val b = (RgbaImage.blue(c) / step) * step
            val rgb = (r shl 16) or (g shl 8) or b
            histogram[rgb] = (histogram[rgb] ?: 0) + 1
        }

        if (histogram.isEmpty()) {
            return PaletteResult(IntArray(0), indices, IntArray(0))
        }

        val seeds = if (histogram.size <= colorLimit) {
            histogram.keys.sortedByDescending { histogram[it] }
        } else {
            medianCut(histogram, colorLimit)
        }

        val palette = IntArray(seeds.size) { (255 shl 24) or seeds[it] }
        val alphaSums = LongArray(seeds.size)
        val lookup = HashMap<Int, Int>(4096)
        val counts = IntArray(seeds.size)

        for (i in 0 until size) {
            val c = image.pixels[i]
            val a = RgbaImage.alpha(c)
            if (a < alphaCutoff) continue
            val r = (RgbaImage.red(c) / step) * step
            val g = (RgbaImage.green(c) / step) * step
            val b = (RgbaImage.blue(c) / step) * step
            val rgb = (r shl 16) or (g shl 8) or b
            val idx = lookup.getOrPut(rgb) { nearestIndex(rgb, seeds) }
            indices[i] = idx
            counts[idx]++
            alphaSums[idx] += a.toLong()
        }

        for (i in palette.indices) {
            if (counts[i] > 0) {
                val avgAlpha = (alphaSums[i].toFloat() / counts[i]).roundToInt().coerceIn(0, 255)
                palette[i] = (avgAlpha shl 24) or (seeds[i] and 0xFFFFFF)
            }
        }
        return PaletteResult(palette, indices, counts)
    }

    private fun medianCut(histogram: Map<Int, Int>, maxColors: Int): List<Int> {
        data class Box(val colors: MutableList<Int>, val count: Long)

        fun span(box: Box, shift: Int): Int {
            var min = 255; var max = 0
            for (c in box.colors) {
                val v = (c ushr shift) and 0xFF
                if (v < min) min = v
                if (v > max) max = v
            }
            return max - min
        }

        fun priority(box: Box): Long {
            val widest = maxOf(span(box, 16), span(box, 8), span(box, 0))
            return widest.toLong() * box.count
        }

        val boxes = mutableListOf(
            Box(histogram.keys.toMutableList(), histogram.values.sum().toLong())
        )
        while (boxes.size < maxColors) {
            val candidate = boxes.filter { it.colors.size > 1 }.maxByOrNull { priority(it) } ?: break
            val shifts = intArrayOf(16, 8, 0)
            val bestShift = shifts.maxByOrNull { span(candidate, it) } ?: break
            if (span(candidate, bestShift) == 0) break
            val sorted = candidate.colors.sortedBy { (it ushr bestShift) and 0xFF }
            val half = candidate.count / 2
            var acc = 0L
            var split = 0
            for (i in 0 until sorted.size - 1) {
                acc += histogram[sorted[i]] ?: 0
                split = i + 1
                if (acc >= half) break
            }
            if (split <= 0 || split >= sorted.size) break
            val left = sorted.subList(0, split).toMutableList()
            val right = sorted.subList(split, sorted.size).toMutableList()
            boxes.remove(candidate)
            boxes.add(Box(left, left.sumOf { histogram[it] ?: 0 }.toLong()))
            boxes.add(Box(right, right.sumOf { histogram[it] ?: 0 }.toLong()))
        }

        return boxes.map { box ->
            var r = 0L; var g = 0L; var b = 0L; var total = 0L
            for (c in box.colors) {
                val w = (histogram[c] ?: 0).toLong()
                r += ((c ushr 16) and 0xFF) * w
                g += ((c ushr 8) and 0xFF) * w
                b += (c and 0xFF) * w
                total += w
            }
            if (total == 0L) box.colors.first()
            else ((r.toFloat() / total).roundToInt() shl 16) or
                ((g.toFloat() / total).roundToInt() shl 8) or
                (b.toFloat() / total).roundToInt()
        }
    }

    private fun nearestIndex(rgb: Int, palette: List<Int>): Int {
        val r = (rgb ushr 16) and 0xFF
        val g = (rgb ushr 8) and 0xFF
        val b = rgb and 0xFF
        var best = 0
        var bestDist = Long.MAX_VALUE
        for (i in palette.indices) {
            val c = palette[i]
            val dr = r - ((c ushr 16) and 0xFF)
            val dg = g - ((c ushr 8) and 0xFF)
            val db = b - (c and 0xFF)
            // 人眼感知加权欧氏距离
            val dist = dr.toLong() * dr * 30 + dg.toLong() * dg * 59 + db.toLong() * db * 11
            if (dist < bestDist) {
                bestDist = dist
                best = i
            }
        }
        return best
    }
}
