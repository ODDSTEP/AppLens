package com.applens.update

/**
 * 「当前版本」说明弹窗数据（R7-B）：只写本版面向用户的变化 + 建议验收点。
 * 发版时同步更新；[VersionHighlightsContractTest] 强制 [version] == BuildConfig.VERSION_NAME。
 */
object VersionHighlights {
    /** 与 app/build.gradle.kts 的 versionName 必须一致（契约测试兜底）。 */
    const val version = "1.2.1"

    /** 构建日期（展示用常量；随发版更新）。 */
    const val buildDate = "2026-12-23"

    val changes: List<String> = listOf(
        "修复详情页权限/组件行长按复制时同时弹出「点击查看说明」气泡：改为仅轻震 + 底部「已复制」提示，单击仍打开说明弹窗",
        "修复从应用洞察页跳系统设置（应用详情设置 / 所有文件访问权限）返回时列表被拉动：跳转前清除搜索框焦点",
        "清理更新模块中已下线入口的残留（在线更新/直链更新）代码与注释，统一为「检查更新」",
    )

    val acceptance: List<String> = listOf(
        "设置 → 关于：只有「检查更新」一个更新入口；发现新版本 → 下载并安装 → 立即安装全链路可用",
        "设置 → 关于点 GitHub / 联系作者，跳转外部后返回：列表仍停在原位置（不跳到底部）",
        "搜索框、4 段/2 段分段控件、排序浮层圆角与卡片一致（10dp），首尾选中段圆角正确",
        "图标工作台：进入无返回箭头；选中后编辑态左上返回清空并回选择器；「更换应用」进选择器带返回箭头；切到别的 Tab 再回来是选择器",
        "应用洞察列表 / 详情 / 权限 / 组件行长按复制只弹底部「已复制」提示，不再出现「长按复制」气泡",
    )
}
