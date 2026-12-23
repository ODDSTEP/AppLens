package com.applens.data.source

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import com.applens.core.image.RgbaImage
import com.applens.core.model.AdaptiveIconLayers
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.IconMeta
import com.applens.core.model.IconSourceType
import com.applens.data.bridge.BitmapBridge

/** launcher 图标提取、元数据与自适应图标分层（REQ-006 / REQ-013）。 */
interface IconExtractor {
    fun extract(packageName: String, apkPath: String? = null): FieldValue<RgbaImage>
    fun extractMeta(packageName: String, apkPath: String? = null): FieldValue<IconMeta>
    fun extractLayers(packageName: String, apkPath: String? = null): AdaptiveIconLayers
}

class AndroidIconExtractor(private val context: Context) : IconExtractor {

    private val pm: PackageManager = context.packageManager

    override fun extract(packageName: String, apkPath: String?): FieldValue<RgbaImage> = runCatching {
        val drawable = loadDrawable(packageName, apkPath) ?: return FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED)
        FieldValue.Available(BitmapBridge.toRgbaImage(IconRendering.render(drawable)))
    }.getOrElse { FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED) }

    override fun extractMeta(packageName: String, apkPath: String?): FieldValue<IconMeta> = runCatching {
        val drawable = loadDrawable(packageName, apkPath) ?: return FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED)
        FieldValue.Available(IconRendering.metaOf(drawable))
    }.getOrElse { FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED) }

    override fun extractLayers(packageName: String, apkPath: String?): AdaptiveIconLayers {
        // 本地安装包无法使用 AdaptiveIconDrawable 分层接口 → 如实标注「安装包文件不提供」。
        if (apkPath != null) {
            return AdaptiveIconLayers(
                foreground = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
                background = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
                composite = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
                sourceType = IconSourceType.NORMAL,
            )
        }
        return runCatching {
            val drawable = pm.getApplicationIcon(packageName)
            if (drawable is AdaptiveIconDrawable) {
                val bounds = IconRendering.drawableBounds(drawable)
                val composite = FieldValue.Available(BitmapBridge.toRgbaImage(IconRendering.render(drawable)))
                val fg = runCatching {
                    drawable.foreground?.let {
                        BitmapBridge.toRgbaImage(IconRendering.render(it, bounds.first, bounds.second))
                    }
                }.getOrNull()
                val bg = runCatching {
                    drawable.background?.let {
                        BitmapBridge.toRgbaImage(IconRendering.render(it, bounds.first, bounds.second))
                    }
                }.getOrNull()
                AdaptiveIconLayers(
                    foreground = fg?.let { FieldValue.Available(it) } ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    background = bg?.let { FieldValue.Available(it) } ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    composite = composite,
                    sourceType = IconSourceType.ADAPTIVE,
                )
            } else {
                val image = BitmapBridge.toRgbaImage(IconRendering.render(drawable))
                AdaptiveIconLayers(
                    foreground = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    background = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    composite = FieldValue.Available(image),
                    sourceType = IconSourceType.NORMAL,
                )
            }
        }.getOrDefault(
            AdaptiveIconLayers(
                foreground = FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED),
                background = FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED),
                composite = FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED),
                sourceType = IconSourceType.NORMAL,
            )
        )
    }

    private fun loadDrawable(packageName: String, apkPath: String?): Drawable? =
        if (apkPath != null) {
            IconRendering.loadArchiveDrawable(pm, apkPath)
        } else {
            pm.getApplicationIcon(packageName)
        }
}
