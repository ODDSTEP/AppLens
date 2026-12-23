package com.applens.core.format

import java.util.Locale

/** 单条 SVG path 及其填充样式；[area] 用于按面积降序排列。 */
data class SvgPath(
    val d: String,
    val fill: String,
    val fillOpacity: Float = 1f,
    val area: Int = 0,
)

/** 合法 SVG 文档序列化，viewBox 固定为输入图像像素尺寸。 */
object SvgSerializer {

    fun serialize(paths: List<SvgPath>, width: Int, height: Int): String {
        val ordered = paths.sortedByDescending { it.area }
        return buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<svg xmlns=\"http://www.w3.org/2000/svg\" ")
            append("width=\"").append(width).append("\" height=\"").append(height).append("\" ")
            append("viewBox=\"0 0 ").append(width).append(' ').append(height).append("\">\n")
            for (path in ordered) {
                append("  <path d=\"").append(path.d).append("\" ")
                append("fill=\"").append(path.fill).append("\" ")
                append("fill-opacity=\"").append(formatOpacity(path.fillOpacity)).append("\" />\n")
            }
            append("</svg>\n")
        }
    }

    private fun formatOpacity(value: Float): String {
        val clamped = value.coerceIn(0f, 1f)
        return String.format(Locale.US, "%.3f", clamped)
    }
}
