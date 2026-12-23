package com.applens.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 锤子风格日夜色板（R3：按 smartisan_tokens / 9-patch 实测校正）。 */
data class SmartisanTokens(
    val page: Color,
    val titleBar: Color,
    val bar: Color,
    val card: Color,
    val raised: Color,
    val raisedPressed: Color,
    val divider: Color,
    val border: Color,
    val textPrimary: Color,
    val textEmphasis: Color,
    val titleText: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val sectionText: Color,
    val textDisabled: Color,
    val accent: Color,
    val accentPressed: Color,
    val accentSoft: Color,
    val red: Color,
    val onAccent: Color,
    val shadow: Color,
    val stripeColors: List<Color>,
    // 分段控件（仿锤子音乐 filter_btn_*）
    val segmentTrack: Color,
    val segmentBorder: Color,
    val segmentText: Color,
    val segmentSelectedBg: Color,
    val segmentSelectedText: Color,
    // R3：列表行 / 设置行文字
    val listTitle: Color,
    val listSubtitle: Color,
    val tabInactive: Color,
    // R7-A：顶/底栏 14dp 半透明渐变阴影（9-patch 实测贴边 34/255≈13.3%）、开关关态轨道、复制提示气泡底
    val barShadow: Color,
    val switchTrackOff: Color,
    val copyToastBg: Color,
)

val LightSmartisanTokens = SmartisanTokens(
    page = Color(0xFFF4F4F6),
    titleBar = Color(0xFFFFFFFF),
    bar = Color(0xFFF7F7F7),
    card = Color(0xFFFFFFFF),
    raised = Color(0xFFF7F8F9),
    raisedPressed = Color(0xFFEFEFF1),
    divider = Color(0xFFF0F0F0),
    border = Color(0xFFE2E2E2),
    textPrimary = Color(0xCC000000),
    textEmphasis = Color(0xFF000000),
    titleText = Color(0x99000000),
    textSecondary = Color(0x99000000),
    textTertiary = Color(0x66000000),
    sectionText = Color(0x80000000),
    textDisabled = Color(0xFFC8C8C8),
    accent = Color(0xFF5C89F2),
    accentPressed = Color(0xFF3D70EF),
    accentSoft = Color(0x1F5C89F2),
    red = Color(0xFFE64040),
    onAccent = Color(0xFFFFFFFF),
    shadow = Color(0x14000000),
    stripeColors = listOf(
        Color(0xFFF2F2F2), Color(0xFFF1F1F1), Color(0xFFF0F0F0), Color(0xFFF1F1F1),
    ),
    segmentTrack = Color(0xFFFFFFFF),
    segmentBorder = Color(0xFFD9D9D9),
    segmentText = Color(0xFF4A4A4A),
    segmentSelectedBg = Color(0xFFB3B3B3),
    segmentSelectedText = Color(0xFFFFFFFF),
    listTitle = Color(0xFF353539),
    listSubtitle = Color(0x80000000),
    tabInactive = Color(0xFF999999),
    barShadow = Color(0x22000000),
    switchTrackOff = Color(0xFFD9D9D9),
    copyToastBg = Color(0xCC000000),
)

val DarkSmartisanTokens = SmartisanTokens(
    page = Color(0xFF25282D),
    titleBar = Color(0xFF292C31),
    bar = Color(0xFF292C31),
    card = Color(0xFF34373C),
    raised = Color(0xFF41464D),
    raisedPressed = Color(0xFF484D54),
    divider = Color(0xFF3A3D42),
    border = Color(0xFF404348),
    textPrimary = Color(0xFFF2F2F2),
    textEmphasis = Color(0xFFF2F2F2),
    titleText = Color(0xFFF2F2F2),
    textSecondary = Color(0xFFD2D3D5),
    textTertiary = Color(0xFF9FA1A4),
    sectionText = Color(0x99F2F2F2),
    textDisabled = Color(0xFF717377),
    accent = Color(0xFF5C89F2),
    accentPressed = Color(0xFF7AA0FF),
    accentSoft = Color(0x335C89F2),
    red = Color(0xFFFF6B6B),
    onAccent = Color(0xFFFFFFFF),
    shadow = Color(0x55000000),
    stripeColors = listOf(
        Color(0xFF272A2F), Color(0xFF26292E), Color(0xFF24272C), Color(0xFF26292E),
    ),
    segmentTrack = Color(0xFF34373C),
    segmentBorder = Color(0xFF4A4D52),
    segmentText = Color(0xFFD2D3D5),
    segmentSelectedBg = Color(0xFF5C6066),
    segmentSelectedText = Color(0xFFFFFFFF),
    listTitle = Color(0xFFF2F2F2),
    listSubtitle = Color(0x99F2F2F2),
    tabInactive = Color(0xFF9FA1A4),
    barShadow = Color(0x22000000),
    switchTrackOff = Color(0xFF4A4D52),
    copyToastBg = Color(0xCC000000),
)

/** 锤子风格尺寸/字号常量（R3：对齐 smartisan_tokens.xml）。 */
object SmartisanDims {
    val TopBarHeight = 50.dp
    val BottomBarHeight = 61.dp
    val TopBarEdgeMargin = 6.dp
    val BarDivider = 0.5.dp
    val TopBarTitleSize = 20.sp
    val CardCorner = 10.dp
    val CardEdgeMargin = 12.dp
    val CardBorder = 0.5.dp
    val Divider = 0.67.dp
    val SectionTitleSize = 13.5.sp
    val SectionTitleStart = 18.dp
    val SectionTitleTop = 7.dp
    val SectionTitleBottom = 7.dp
    // R4：阴影改为真实模糊（参数在 SmartisanGroupRow 内）；列表底部留白 ≥14dp 容纳末组底部阴影
    val ListBottomPadding = 16.dp
    val RowMinHeight = 60.dp
    val RowHorizontalPadding = 12.dp
    val RowVerticalPadding = 10.dp
    val SettingsRowStart = 18.dp
    val SettingsRowEnd = 8.dp
    val RowIconSize = 48.dp
    val ListRowTitleSize = 16.sp
    val ListRowSubtitleSize = 12.5.sp
    val SettingsTitleSize = 17.sp
    val SettingsValueSize = 13.5.sp
    val ChevronSize = 10.dp
    // R6：应用列表紧凑行（已安装应用 + 本地安装包共用）
    val AppRowHeight = 64.dp
    val AppRowIconSize = 42.dp
    val AppRowHorizontalPadding = 12.dp
    val AppRowIconSpacing = 10.dp
    val AppRowTitleSize = 15.sp
    val AppRowPackageSize = 11.5.sp
    val AppRowMetricPrimarySize = 13.sp
    val AppRowMetricSecondarySize = 11.sp
    val AppRowMetricMinWidth = 68.dp
    val AppRowMetricMaxWidth = 76.dp
    val AbiBadgeTextSize = 10.sp
    val AbiBadgeCorner = 4.dp
    val AbiBadgePaddingH = 4.dp
    val AbiBadgePaddingV = 1.5.dp
    val SearchHeight = 36.dp
    val SearchCorner = 10.dp
    val SegmentHeight = 30.dp
    // R8：圆角统一为卡片 10dp（搜索框/分段控件/排序浮层与组卡片一致）
    val SegmentCorner = 10.dp
    val SegmentTextSize = 13.5.sp
    val SegmentDivider = 1.dp
    val SortPopupWidth = 172.dp
    val SortPopupRowHeight = 44.dp
    val SortPopupCorner = 10.dp
    val SortPopupOffsetY = 4.dp
    val SortPopupVerticalPadding = 6.dp
    val SortPopupHorizontalPadding = 16.dp
    val SubPagePadding = 14.dp
    val IconHotspot = 36.dp
    val IconHotspotCorner = 18.dp
    val IconInnerSize = 22.dp
    val TabIcon = 26.dp
    val TabText = 11.sp
    // 长按提示气泡（IconNameHint / IconHint）
    val TooltipRadius = 6.dp
    val TooltipTextSize = 12.sp
    val TooltipOffsetY = 6.dp
    val TooltipHorizontalInset = 8.dp
    val TooltipPaddingH = 10.dp
    val TooltipPaddingV = 5.dp
    val TooltipDurationMs = 2200L
    val TooltipFadeInMs = 120
    val TooltipLongPressMs = 400L
    val TooltipSlop = 12.dp
    val TooltipBubbleColor = Color(0xF2333333)
    val ButtonCorner = 8.dp
    val ButtonTextSize = 15.sp
    val ButtonPaddingH = 14.dp
    val ButtonPaddingV = 10.dp
    val SliderTrackHeight = 8.dp
    val SliderThumb = 20.dp
    // R7-A：顶/底栏渐变阴影（覆盖层用，不占布局）
    val BarShadowHeight = 14.dp
    // R7-A：开关 / 复制提示 / 居中弹窗 / 图标槽
    val SwitchWidth = 42.dp
    val SwitchHeight = 24.dp
    val SwitchThumb = 20.dp
    val SwitchThumbPadding = 2.dp
    val CopyToastCorner = 8.dp
    val CopyToastTextSize = 13.sp
    val CopyToastPaddingH = 14.dp
    val CopyToastPaddingV = 8.dp
    val CopyToastDurationMs = 1500L
    val CopyToastFadeMs = 180
    val CopyToastBottomInset = 96.dp
    val CenterDialogCorner = 24.dp
    val CenterDialogPaddingH = 24.dp
    val CenterDialogPaddingV = 22.dp
    val CenterDialogTitleSize = 17.sp
    val CenterDialogBodySize = 13.sp
    val CenterDialogBodyLineHeight = 21.sp
    val CenterDialogButtonSize = 15.sp
    val CenterDialogMaxBodyHeight = 360.dp
    val ValueTrailingSlot = 16.dp
    // R7-A：顶栏图标尺寸统一（40dp 热区 / 24dp 图标；HELP 视觉略小 22dp）
    val TopBarIconButton = 40.dp
    val TopBarIconSize = 24.dp
    val TopBarHelpIconSize = 22.dp
    val SheetDurationMs = 300
    val SheetScrimColor = Color(0x99000000)
}

val LocalSmartisanTokens = staticCompositionLocalOf { LightSmartisanTokens }
val LocalSmartisanDims = staticCompositionLocalOf { SmartisanDims }
