package com.applens.update

/**
 * 「当前版本」说明弹窗数据（R7-B）：只写本版面向用户的变化 + 建议验收点。
 * 发版时同步更新；[VersionHighlightsContractTest] 强制 [version] == BuildConfig.VERSION_NAME。
 */
object VersionHighlights {
    /** 与 app/build.gradle.kts 的 versionName 必须一致（契约测试兜底）。 */
    const val version = "1.2.2"

    /** 构建日期（展示用常量；随发版更新）。 */
    const val buildDate = "2026-12-23"

    val changes: List<String> = listOf(
        "应用图标重新构图：主体（含光晕）占画布约 99%，桌面显示更大更饱满",
    )

    val acceptance: List<String> = listOf(
        "设置 → 关于：只有「检查更新」一个更新入口；发现新版本 → 下载并安装 → 立即安装全链路可用",
        "设置 → 关于点 GitHub / 联系作者，跳转外部后返回：列表仍停在原位置（不跳到底部）",
        "搜索框、4 段/2 段分段控件、排序浮层圆角与卡片一致（10dp），首尾选中段圆角正确",
        "图标工作台：进入无返回箭头；选中后编辑态左上返回清空并回选择器；「更换应用」进选择器带返回箭头；切到别的 Tab 再回来是选择器",
        "应用洞察列表 / 详情 / 权限 / 组件行长按复制只弹底部「已复制」提示，不再出现「长按复制」气泡",
        "桌面/关于页图标显示更大更饱满（主体含光晕约占画布 99%）",
    )
}
