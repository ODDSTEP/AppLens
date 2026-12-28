package com.applens.update

/**
 * 「当前版本」说明弹窗数据：只写本版面向用户的变化 + 建议验收点。
 * 发版时同步更新；[VersionHighlightsContractTest] 强制 [version] == BuildConfig.VERSION_NAME。
 */
object VersionHighlights {
    /** 与 app/build.gradle.kts 的 versionName 必须一致（契约测试兜底）。 */
    const val version = "1.2.6"

    /** 构建日期（展示用常量；随发版更新）。 */
    const val buildDate = "2026-12-28"

    val changes: List<String> = listOf(
        "修复「提取 APK」点了没反应、无提示、找不到文件：点击后立即显示「正在提取 APK…」，完成/失败改为根层底部浮窗显示 4 秒并展示完整原因；写盘改为多策略兜底（API 29+ 先 MediaStore Downloads 再公共目录直写，API 26–28 先公共目录直写再应用外部目录），失败清理半成品与 pending 条目",
        "新增实时详细运行日志：记录关键操作、参数与错误堆栈到应用私有 filesDir/logs/applens-runtime.log（2MB 滚动、最多 2 个文件），设置 → 关于 →「运行日志」二级页可开关（默认开启）、查看条数/大小/最近写入时间、导出到 Download/AppLens/、复制或清空；日志仅存本地不自动上传，崩溃后下次启动提示改为导出完整运行日志",
    )

    val acceptance: List<String> = listOf(
        "详情页操作浮层点「提取 APK」后立即弹出「正在提取 APK…」，几秒后替换为「已提取 APK：xxx.apk（已保存到 Download/AppLens/）」或「已提取压缩包 ZIP（含 N 个分包）：xxx.zip（已保存到 Download/AppLens/）」（应用专属目录兜底时如实显示实际路径），失败时以醒目红色浮窗显示完整原因（如「主 APK 不可读：/xxx/base.apk（canRead=false, length=...）」），滚动到列表任意位置均可见，4 秒后消失",
        "在文件管理器 Download/AppLens/ 可找到提取结果；国产 ROM 上 MediaStore 写入失败时自动回退公共目录直写并触发媒体扫描，不留 0 字节或半成品文件；安装包详情页直接复制该 APK",
        "设置 → 关于「运行日志」行显示「已开启 · N 条」/「已关闭」，点进二级页「运行日志」可开关实时记录（重启后保持）、查看日志条数/文件大小/最近写入时间，并能导出 AppLens-log-<时间戳>.log、复制、清空",
        "制造一次异常后重启，弹出「上次运行出现异常，完整运行日志已记录」，复制/导出得到完整运行日志；检查更新、列表扫描、详情提取 APK、图标工作台、支持开发者等关键路径均能在日志中定位",
        "设置 → 关于点版本号弹窗显示 1.2.6 (build 16)、构建日期 2026-12-28、上述本版更新与建议验收点",
    )
}
