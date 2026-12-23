package com.applens.update

/**
 * 「当前版本」说明弹窗数据（R7-B）：只写本版面向用户的变化 + 建议验收点。
 * 发版时同步更新；[VersionHighlightsContractTest] 强制 [version] == BuildConfig.VERSION_NAME。
 */
object VersionHighlights {
    /** 与 app/build.gradle.kts 的 versionName 必须一致（契约测试兜底）。 */
    const val version = "1.1.1"

    /** 构建日期（展示用常量；随发版更新）。 */
    const val buildDate = "2026-12-23"

    val changes: List<String> = listOf(
        "修复设置 → 外观「长文字滚动显示」行缺少组卡片（无圆角/阴影、左缘不齐）的问题",
        "修复关于页更新弹窗反复弹出：「稍后 / 知道了」关闭后不再自动弹，再点对应行仍可操作",
        "修复底部弹层拖动滑块时整层重复播放入场动画（仅打开时滑动一次）",
        "导出 TXT 首行与工作台文案统一为「应用洞察」",
    )

    val acceptance: List<String> = listOf(
        "设置 → 关于：点击「应用洞察」弹出 1.1.0 版本说明；「检查更新 / 在线更新」在联网时可返回「已是最新」或发现新版本",
        "底部弹层（帮助、导出、详情操作、SVG 参数、崩溃日志）在任意机型上按钮完整可见、长内容可滚动",
        "详情页点击权限行/组件行弹出居中说明；长按任意信息行弹出「已复制」提示",
        "设置 → 外观 → 长文字滚动显示：关闭后长文本省略号，开启后单行文本跑马灯滚动",
        "应用洞察页不再出现图标工作台入口；底栏「图标工作台」仍可点选应用并编辑图标",
    )
}
