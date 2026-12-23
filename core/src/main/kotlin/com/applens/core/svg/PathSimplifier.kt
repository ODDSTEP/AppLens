package com.applens.core.svg

import com.applens.core.format.SvgPath
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 轮廓路径拟合：Ramer-Douglas-Peucker 折线简化 + 二次贝塞尔中点平滑，
 * 生成紧凑的 SVG `<path d="M... Q... Z">`。
 */
object PathSimplifier {

    fun simplify(contour: Contour, epsilon: Float): String {
        val pts = contour.points
        if (pts.isEmpty()) return ""
        if (pts.size == 1) return "M${fmt(pts[0].x.toFloat())} ${fmt(pts[0].y.toFloat())} Z"

        val closed = pts + pts.first()
        val reduced = rdp(closed, epsilon.coerceAtLeast(0f).toDouble())
        val polygon = if (reduced.size > 2 && reduced.first() == reduced.last()) {
            reduced.dropLast(1)
        } else {
            reduced
        }
        if (polygon.size < 3) {
            val a = polygon.firstOrNull() ?: pts.first()
            val b = polygon.getOrNull(1) ?: a
            return "M${fmt(a.x.toFloat())} ${fmt(a.y.toFloat())} L${fmt(b.x.toFloat())} ${fmt(b.y.toFloat())} Z"
        }

        val sb = StringBuilder()
        val start = midpoint(polygon[0], polygon[1])
        sb.append('M').append(fmt(start.first)).append(' ').append(fmt(start.second)).append(' ')
        for (i in 1 until polygon.size) {
            val corner = polygon[i]
            val next = polygon[(i + 1) % polygon.size]
            val mid = midpoint(corner, next)
            sb.append('Q')
                .append(fmt(corner.x.toFloat())).append(' ')
                .append(fmt(corner.y.toFloat())).append(' ')
                .append(fmt(mid.first)).append(' ').append(fmt(mid.second)).append(' ')
        }
        sb.append('Z')
        return sb.toString()
    }

    /** 将轮廓转换为带 fill 的 [SvgPath]。 */
    fun toSvgPath(contour: Contour, epsilon: Float, fill: String, fillOpacity: Float): SvgPath =
        SvgPath(simplify(contour, epsilon), fill, fillOpacity, contour.area)

    /** 迭代式 RDP，避免大轮廓递归栈溢出。 */
    private fun rdp(points: List<Point>, epsilon: Double): List<Point> {
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.lastIndex] = true
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(0 to points.lastIndex)
        while (stack.isNotEmpty()) {
            val (start, end) = stack.removeLast()
            if (end - start <= 1) continue
            var maxDist = -1.0
            var maxIndex = start
            for (i in start + 1 until end) {
                val dist = perpendicularDistance(points[i], points[start], points[end])
                if (dist > maxDist) {
                    maxDist = dist
                    maxIndex = i
                }
            }
            if (maxDist > epsilon) {
                keep[maxIndex] = true
                stack.addLast(start to maxIndex)
                stack.addLast(maxIndex to end)
            }
        }
        return points.filterIndexed { index, _ -> keep[index] }
    }

    private fun perpendicularDistance(p: Point, a: Point, b: Point): Double {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx.toDouble() * dx + dy.toDouble() * dy
        if (lenSq == 0.0) {
            return sqrt((p.x - a.x).toDouble().pow2() + (p.y - a.y).toDouble().pow2())
        }
        val cross = abs(dy.toDouble() * (p.x - a.x) - dx.toDouble() * (p.y - a.y))
        return cross / sqrt(lenSq)
    }

    private fun Double.pow2(): Double = this * this

    private fun midpoint(a: Point, b: Point): Pair<Float, Float> =
        (a.x + b.x) / 2f to (a.y + b.y) / 2f

    private fun fmt(value: Float): String {
        val text = String.format(Locale.US, "%.1f", value)
        return if (text.endsWith(".0")) text.dropLast(2) else text
    }
}
