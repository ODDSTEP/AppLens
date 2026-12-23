package com.applens.core.svg

/** 轮廓像素点（整数坐标，对应 viewBox 像素空间）。 */
data class Point(val x: Int, val y: Int)

/** 闭合轮廓与所围前景像素面积。 */
data class Contour(val points: List<Point>, val area: Int)

/**
 * Moore 邻域边界跟踪：4-连通前景区域，8-邻域按顺时针搜索轮廓，
 * 过滤面积小于 [minRegionPixels] 的噪点区域，并提取内孔（反向绕向）。
 */
object ContourTracer {

    private val DX = intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)
    private val DY = intArrayOf(0, -1, -1, -1, 0, 1, 1, 1)

    /**
     * [includeHoles] 默认 false：多色分层描摹由调用方按面积降序叠加绘制，
     * 无需为被其他色类占据的区域生成内孔，避免非零填充规则下颜色互相抵消。
     */
    fun traceMask(
        mask: BooleanArray,
        width: Int,
        height: Int,
        minRegionPixels: Int,
        includeHoles: Boolean = false,
    ): List<Contour> {
        val size = width * height
        if (mask.size != size || width <= 0 || height <= 0) return emptyList()
        val labels = IntArray(size)
        val queue = IntArray(size)
        val components = mutableListOf<Component>()
        var nextLabel = 1

        for (start in 0 until size) {
            if (!mask[start] || labels[start] != 0) continue
            var head = 0
            var tail = 0
            queue[tail++] = start
            labels[start] = nextLabel
            var minX = width; var minY = height; var maxX = -1; var maxY = -1
            var topLeft = start
            while (head < tail) {
                val idx = queue[head++]
                val x = idx % width
                val y = idx / width
                if (y < minY || (y == minY && x < minX)) {
                    minY = y; minX = x; topLeft = idx
                }
                if (x > maxX) maxX = x
                if (y > maxY) maxY = y
                // 4-邻域
                if (x > 0) visit(idx - 1, mask, labels, queue, tail, nextLabel)?.let { tail = it }
                if (x + 1 < width) visit(idx + 1, mask, labels, queue, tail, nextLabel)?.let { tail = it }
                if (y > 0) visit(idx - width, mask, labels, queue, tail, nextLabel)?.let { tail = it }
                if (y + 1 < height) visit(idx + width, mask, labels, queue, tail, nextLabel)?.let { tail = it }
            }
            if (tail >= minRegionPixels.coerceAtLeast(1)) {
                components.add(
                    Component(nextLabel, tail, topLeft % width, topLeft / width, minX, minY, maxX, maxY)
                )
                nextLabel++
            } else {
                // 标记小区域为已处理但不生成轮廓
                for (i in 0 until tail) labels[queue[i]] = -1
            }
        }

        val result = mutableListOf<Contour>()
        for (component in components) {
            val region = BooleanArray(size)
            for (i in 0 until size) if (labels[i] == component.label) region[i] = true
            val outer = traceRegion(region, width, height, component.startX, component.startY)
            if (outer.size >= 3) {
                result.add(Contour(orient(outer, positive = true), component.area))
            }
            if (includeHoles) result.addAll(traceHoles(labels, width, height, component))
        }
        return result
    }

    private fun visit(
        idx: Int,
        mask: BooleanArray,
        labels: IntArray,
        queue: IntArray,
        tail: Int,
        label: Int,
    ): Int? {
        if (!mask[idx] || labels[idx] != 0) return null
        labels[idx] = label
        queue[tail] = idx
        return tail + 1
    }

    /** 在组件包围盒内找出不与盒边界连通的背景区域作为内孔，绕向与外轮廓相反。 */
    private fun traceHoles(
        labels: IntArray,
        width: Int,
        height: Int,
        component: Component,
    ): List<Contour> {
        val left = (component.minX - 1).coerceAtLeast(0)
        val top = (component.minY - 1).coerceAtLeast(0)
        val right = (component.maxX + 1).coerceAtMost(width - 1)
        val bottom = (component.maxY + 1).coerceAtMost(height - 1)
        val boxW = right - left + 1
        val boxH = bottom - top + 1
        if (boxW <= 0 || boxH <= 0) return emptyList()

        val outside = BooleanArray(boxW * boxH)
        val stack = ArrayDeque<Int>()
        fun push(bx: Int, by: Int) {
            if (bx < 0 || by < 0 || bx >= boxW || by >= boxH) return
            val i = by * boxW + bx
            if (outside[i]) return
            if (labels[(top + by) * width + (left + bx)] != 0) return
            outside[i] = true
            stack.addLast(i)
        }
        for (x in 0 until boxW) { push(x, 0); push(x, boxH - 1) }
        for (y in 0 until boxH) { push(0, y); push(boxW - 1, y) }
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            val bx = i % boxW
            val by = i / boxW
            push(bx - 1, by); push(bx + 1, by); push(bx, by - 1); push(bx, by + 1)
        }

        val holeLabels = IntArray(labels.size)
        var nextHole = 1
        val holes = mutableListOf<Triple<Int, Point, Int>>()
        val bfs = ArrayDeque<Int>()
        for (by in 0 until boxH) {
            for (bx in 0 until boxW) {
                val i = by * boxW + bx
                if (outside[i]) continue
                val global = (top + by) * width + (left + bx)
                if (holeLabels[global] != 0 || labels[global] != 0) continue
                val label = nextHole++
                var area = 0
                var topLeft = Point(left + bx, top + by)
                bfs.addLast(global)
                holeLabels[global] = label
                while (bfs.isNotEmpty()) {
                    val cur = bfs.removeLast()
                    area++
                    val cx = cur % width
                    val cy = cur / width
                    if (cy < topLeft.y || (cy == topLeft.y && cx < topLeft.x)) topLeft = Point(cx, cy)
                    if (cx > left) addHoleNeighbor(cur - 1, width, labels, outside, holeLabels, bfs, label, left, top, boxW, boxH)
                    if (cx + 1 < width) addHoleNeighbor(cur + 1, width, labels, outside, holeLabels, bfs, label, left, top, boxW, boxH)
                    if (cy > top) addHoleNeighbor(cur - width, width, labels, outside, holeLabels, bfs, label, left, top, boxW, boxH)
                    if (cy + 1 < height) addHoleNeighbor(cur + width, width, labels, outside, holeLabels, bfs, label, left, top, boxW, boxH)
                }
                holes.add(Triple(label, topLeft, area))
            }
        }

        val contours = mutableListOf<Contour>()
        for ((label, start, area) in holes) {
            val holeRegion = BooleanArray(labels.size)
            for (i in labels.indices) if (holeLabels[i] == label) holeRegion[i] = true
            val path = traceRegion(holeRegion, width, height, start.x, start.y)
            if (path.size >= 3) contours.add(Contour(orient(path, positive = false), area))
        }
        return contours
    }

    private fun addHoleNeighbor(
        idx: Int,
        width: Int,
        labels: IntArray,
        outside: BooleanArray,
        holeLabels: IntArray,
        bfs: ArrayDeque<Int>,
        label: Int,
        left: Int,
        top: Int,
        boxW: Int,
        boxH: Int,
    ) {
        val cx = idx % width
        val cy = idx / width
        if (cx < left || cx >= left + boxW || cy < top || cy >= top + boxH) return
        if (labels[idx] != 0) return
        val bx = cx - left
        val by = cy - top
        if (outside[by * boxW + bx]) return
        if (holeLabels[idx] != 0) return
        holeLabels[idx] = label
        bfs.addLast(idx)
    }

    private fun traceRegion(
        region: BooleanArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
    ): List<Point> {
        val points = mutableListOf<Point>()
        val seenStates = HashSet<Long>()
        var cx = startX
        var cy = startY
        var backtrack = 0 // 从西侧进入
        val maxSteps = 8 * width * height + 16
        var steps = 0
        while (steps < maxSteps) {
            // (像素, 进入方向) 状态重复即完成一圈闭合轮廓
            val state = ((cy.toLong() * width + cx) shl 3) or backtrack.toLong()
            if (!seenStates.add(state)) break
            points.add(Point(cx, cy))
            var found = -1
            var dir = (backtrack + 1) % 8
            repeat(8) {
                val nx = cx + DX[dir]
                val ny = cy + DY[dir]
                if (nx in 0 until width && ny in 0 until height && region[ny * width + nx]) {
                    found = dir
                    return@repeat
                }
                dir = (dir + 1) % 8
            }
            if (found < 0) break
            cx += DX[found]
            cy += DY[found]
            backtrack = (found + 4) % 8
            steps++
        }
        return points
    }

    /** 统一绕向：屏幕坐标系（y 向下）中，正面积为顺时针外轮廓，负面积为逆时针内孔。 */
    private fun orient(points: List<Point>, positive: Boolean): List<Point> {
        var sum = 0L
        for (i in points.indices) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            sum += a.x.toLong() * b.y - b.x.toLong() * a.y
        }
        return if ((sum > 0) == positive) points else points.reversed()
    }

    private data class Component(
        val label: Int,
        val area: Int,
        val startX: Int,
        val startY: Int,
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int,
    )
}
