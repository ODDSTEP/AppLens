package com.applens.core.model

/**
 * 字段可用性显式建模：禁止使用 0、空串或 null 代替受限字段。
 * UI 统一将 [Unavailable] 渲染为「不可用（原因）」。
 */
sealed interface FieldValue<out T> {
    data class Available<T>(val value: T) : FieldValue<T>
    data class Unavailable(val reason: String) : FieldValue<Nothing>
}

/** 核心层受限原因常量，与 app/src/main/res/values/strings.xml 的 reason_* 文案一致。 */
object FieldReasons {
    const val SYSTEM_NOT_PROVIDED = "系统未提供"
    const val NO_PERMISSION = "受限：无访问权限"
    const val READ_FAILED = "读取失败"
    const val APK_UNREADABLE = "无法读取 APK 签名块"
    const val NO_SIGNATURE = "无签名"
    const val NO_LAUNCHER = "无主入口"
    const val ICON_EXTRACT_FAILED = "图标提取失败"
    const val PROTECTION_UNKNOWN = "保护级别查询失败"
    const val DETAIL_ON_DEMAND = "详情页按需加载"
    const val ARCHIVE_NOT_APPLICABLE = "安装包文件不提供"
}

fun <T> FieldValue<T>.valueOrNull(): T? = when (this) {
    is FieldValue.Available -> value
    is FieldValue.Unavailable -> null
}

fun FieldValue<*>.unavailableReasonOrNull(): String? = when (this) {
    is FieldValue.Available -> null
    is FieldValue.Unavailable -> reason
}

/** 统一展示格式：可用值取字符串，不可用显示「不可用（原因）」。 */
fun <T> FieldValue<T>.displayText(): String = when (this) {
    is FieldValue.Available -> value.toString()
    is FieldValue.Unavailable -> "不可用（$reason）"
}

inline fun <T, R> FieldValue<T>.map(transform: (T) -> R): FieldValue<R> = when (this) {
    is FieldValue.Available -> FieldValue.Available(transform(value))
    is FieldValue.Unavailable -> this
}

/** 诚实文案边界常量（字符串实体集中在 strings.xml，核心层仅保留等价校验锚点）。 */
object HonestCopy {
    const val SCALE_TERM = "高清放大 / 智能超分增强"
    const val BOUNDARY = "输出固定 512×512 px；PNG 为无损保存格式，放大为高质量重采样/超分重建，不代表数学意义无损恢复原始细节"
    const val SVG_BOUNDARY = "扁平图标效果最佳，复杂照片/渐变效果有限"
    const val JPEG_NOTICE = "JPEG 不支持透明，透明区域已填充白色"
}
