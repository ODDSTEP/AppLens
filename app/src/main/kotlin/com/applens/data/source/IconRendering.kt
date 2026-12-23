package com.applens.data.source

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.IconMeta
import com.applens.core.model.IconSourceType

/** 图标 Drawable 渲染与元数据的共享工具（已安装应用与本地 APK 共用）。 */
internal object IconRendering {

    fun drawableBounds(drawable: Drawable): Pair<Int, Int> {
        val rawW = drawable.intrinsicWidth.coerceAtLeast(1)
        val rawH = drawable.intrinsicHeight.coerceAtLeast(1)
        val scale = minOf(1f, 512f / maxOf(rawW, rawH))
        return maxOf(1, (rawW * scale).toInt()) to maxOf(1, (rawH * scale).toInt())
    }

    fun render(drawable: Drawable, width: Int = 0, height: Int = 0): Bitmap {
        val (w, h) = if (width > 0 && height > 0) width to height else drawableBounds(drawable)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }

    fun metaOf(drawable: Drawable): IconMeta {
        val bounds = drawableBounds(drawable)
        val density = if (drawable is BitmapDrawable) {
            drawable.bitmap.density.takeIf { it > 0 }?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED)
        } else {
            FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED)
        }
        return IconMeta(
            originalWidth = bounds.first,
            originalHeight = bounds.second,
            density = density,
            sourceType = if (drawable is AdaptiveIconDrawable) IconSourceType.ADAPTIVE else IconSourceType.NORMAL,
        )
    }

    /** 安装包图标：先修正 sourceDir/publicSourceDir，再用其 Resources 读取 appInfo.icon。 */
    fun loadArchiveDrawable(pm: PackageManager, apkPath: String): Drawable? {
        val info = runCatching { pm.getPackageArchiveInfo(apkPath, 0) }.getOrNull() ?: return null
        val app = info.applicationInfo ?: return null
        app.sourceDir = apkPath
        app.publicSourceDir = apkPath
        return loadArchiveDrawable(pm, app)
    }

    fun loadArchiveDrawable(pm: PackageManager, app: ApplicationInfo): Drawable? {
        val fromRes = runCatching {
            val res = pm.getResourcesForApplication(app)
            if (app.icon != 0) res.getDrawable(app.icon, null) else null
        }.getOrNull()
        return fromRes ?: runCatching { app.loadIcon(pm) }.getOrNull()
    }
}
