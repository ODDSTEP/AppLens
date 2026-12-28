package com.applens.ui.screen

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.applens.R
import com.applens.data.repository.DevStats
import com.applens.data.repository.DevStatsRepository
import com.applens.ui.components.SmartisanText
import com.applens.ui.components.verticalStripeBackground
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.util.AppLogger
import kotlinx.coroutines.launch

/**
 * 「支持开发者」二级页（设置与关于 → 关于 → 支持开发者，不放底栏）。
 * 本地 assets 打底 → 进入页面只读拉取公开开发数据 → 点「刷新数据」重试；不上传任何用户数据。
 * 收款方式只做一件事：把收款码存进相册，由微信/支付宝「扫一扫 → 相册」选中付款。
 */
@Composable
fun SupportDeveloperScreen(onRequestHide: () -> Unit) {
    val context = LocalContext.current
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    var stats by remember { mutableStateOf(DevStats()) }
    var refreshing by remember { mutableStateOf(false) }
    var qrBig by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        AppLogger.i("SUPPORT_UI", "打开支持开发者页，加载本地与远端公开数据")
        stats = DevStatsRepository.loadLocal(context)
        DevStatsRepository.fetchRemote()?.let { stats = it }
    }

    fun refreshData() {
        if (refreshing) return
        AppLogger.i("SUPPORT_UI", "点击刷新公开开发数据")
        refreshing = true
        scope.launch {
            DevStatsRepository.fetchRemote()?.let { stats = it }
            refreshing = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.page)
            .verticalStripeBackground(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(14.dp))
            SmartisanText(
                text = stringResource(R.string.support_intro),
                marquee = false,
                style = TextStyle(
                    fontSize = 13.sp,
                    color = tokens.textSecondary,
                    lineHeight = 19.sp,
                ),
            )
            Spacer(Modifier.height(18.dp))

            SmartisanText(
                text = stringResource(R.string.support_stats_title),
                marquee = false,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accent,
                ),
            )
            Spacer(Modifier.height(10.dp))
            val statItems = listOf(
                stats.code.main.lines.toString() to stringResource(R.string.support_stat_code_lines),
                stats.code.test_cases.toString() to stringResource(R.string.support_stat_test_cases),
                stats.versions_count.toString() to stringResource(R.string.support_stat_versions),
                stats.commits.toString() to stringResource(R.string.support_stat_commits),
                stats.user_messages.toString() to stringResource(R.string.support_stat_messages),
                DevStatsRepository.formatHours(stats.span_hours) to stringResource(R.string.support_stat_span_hours),
            )
            statItems.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { (value, label) ->
                        SupportStatCard(value = value, label = label, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }

            // 固定单行，文案长度恒定，避免首屏/刷新时把下方收款卡下推
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SmartisanText(
                    text = stringResource(R.string.support_data_synced, stats.generated_at),
                    marquee = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(fontSize = 11.sp, color = tokens.textSecondary),
                )
                Spacer(Modifier.width(8.dp))
                SmartisanText(
                    text = stringResource(
                        if (refreshing) R.string.support_refreshing else R.string.support_refresh,
                    ),
                    marquee = false,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.accent,
                    ),
                    modifier = Modifier.noRippleClickable { refreshData() },
                )
            }
            Spacer(Modifier.height(16.dp))

            SupportChannelCard(
                channelName = stringResource(R.string.support_wechat),
                qrRes = R.drawable.sponsor_wechat_qr,
                fileBaseName = "应用洞察-微信收款码",
                actionLabel = stringResource(R.string.support_save_wechat),
                onQrClick = { qrBig = R.drawable.sponsor_wechat_qr },
            )
            Spacer(Modifier.height(12.dp))
            SupportChannelCard(
                channelName = stringResource(R.string.support_alipay),
                qrRes = R.drawable.sponsor_alipay_qr,
                fileBaseName = "应用洞察-支付宝收款码",
                actionLabel = stringResource(R.string.support_save_alipay),
                onQrClick = { qrBig = R.drawable.sponsor_alipay_qr },
            )

            Spacer(Modifier.height(28.dp))
            SmartisanText(
                text = stringResource(R.string.support_hide_forever),
                marquee = false,
                style = TextStyle(
                    fontSize = 13.sp,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .noRippleClickable { onRequestHide() }
                    .padding(vertical = 12.dp),
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    qrBig?.let { res ->
        Dialog(
            onDismissRequest = { qrBig = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(24.dp)
                    .noRippleClickable { qrBig = null },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(res),
                        contentDescription = stringResource(R.string.support_qr_desc),
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth,
                    )
                    Spacer(Modifier.height(12.dp))
                    SmartisanText(
                        text = stringResource(R.string.support_qr_tip),
                        marquee = false,
                        style = TextStyle(fontSize = 13.sp, color = Color(0xFF333333)),
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier =
    this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )

@Composable
private fun SupportStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(dims.CardCorner))
            .background(tokens.card)
            .padding(vertical = 14.dp, horizontal = 12.dp),
    ) {
        SmartisanText(
            text = value,
            marquee = false,
            style = TextStyle(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.accent,
            ),
        )
        Spacer(Modifier.height(3.dp))
        SmartisanText(
            text = label,
            marquee = false,
            style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
        )
    }
}

@Composable
private fun SupportChannelCard(
    channelName: String,
    qrRes: Int,
    fileBaseName: String,
    actionLabel: String,
    onQrClick: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dims.CardCorner))
            .background(tokens.card)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(qrRes),
            contentDescription = stringResource(R.string.support_qr_desc),
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(6.dp))
                .noRippleClickable { onQrClick() },
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            SmartisanText(
                text = channelName,
                marquee = false,
                style = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textEmphasis,
                ),
            )
            Spacer(Modifier.height(4.dp))
            SmartisanText(
                text = stringResource(R.string.support_qr_tip),
                marquee = false,
                style = TextStyle(
                    fontSize = 12.sp,
                    color = tokens.textSecondary,
                    lineHeight = 17.sp,
                ),
            )
            Spacer(Modifier.height(8.dp))
            SmartisanText(
                text = actionLabel,
                marquee = false,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.accent,
                ),
                modifier = Modifier.noRippleClickable {
                    saveQrToGallery(context, qrRes, channelName, fileBaseName)
                },
            )
        }
    }
}

/**
 * 仅保存收款码到公共相册（Pictures/应用洞察/），不拉起支付 App、不申请额外权限、不上传任何数据。
 * API ≥29 走 MediaStore RELATIVE_PATH + IS_PENDING；API 26–28 走 MediaStore.Images.Media.insertImage。
 */
private fun saveQrToGallery(
    context: Context,
    resId: Int,
    channel: String,
    fileBaseName: String,
) {
    val bitmap = BitmapFactory.decodeResource(context.resources, resId)
    if (bitmap == null) {
        Toast.makeText(
            context,
            R.string.support_qr_load_failed,
            Toast.LENGTH_LONG,
        ).show()
        return
    }
    val displayName = "$fileBaseName.png"
    val ok = runCatching {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/应用洞察",
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)) {
                    return@runCatching false
                }
            } ?: return@runCatching false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            MediaStore.Images.Media.insertImage(
                resolver,
                bitmap,
                fileBaseName,
                "应用洞察收款码",
            ) != null
        }
    }.getOrDefault(false)
    AppLogger.i("SUPPORT_UI", "保存收款码到相册 channel=$channel ok=$ok displayName=$displayName")
    Toast.makeText(
        context,
        if (ok) context.getString(R.string.support_gallery_success, channel)
        else context.getString(R.string.support_gallery_failed),
        Toast.LENGTH_LONG,
    ).show()
}
