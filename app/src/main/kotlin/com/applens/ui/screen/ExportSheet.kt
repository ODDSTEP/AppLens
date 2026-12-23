package com.applens.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.applens.R
import com.applens.core.model.ExportRequest
import com.applens.core.model.ExportTarget
import com.applens.core.model.OutputFormat
import com.applens.data.repository.ExportRepository
import com.applens.ui.components.SmartisanAnimatedSheet
import com.applens.ui.components.SmartisanButton
import com.applens.ui.components.SmartisanButtonStyle
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.util.TimeFormatter
import kotlinx.coroutines.launch
import com.applens.ui.components.SmartisanText

/** P4 导出与分享弹窗：格式、尺寸、预估体积、能力边界提示、保存/分享。 */
@Composable
fun ExportSheet(
    visible: Boolean,
    format: OutputFormat,
    sizeText: String,
    estimatedBytes: Long?,
    exportRepository: ExportRepository,
    onPrepare: suspend (ExportTarget) -> ExportRequest?,
    onDismiss: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }

    val safLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            exportRepository.setSafTreeUri(uri)
            scope.launch { performExport(context, ExportTarget.SAF, onPrepare, exportRepository) { message = it } }
        }
    }

    fun run(target: ExportTarget) {
        scope.launch {
            if (target == ExportTarget.SAF) {
                safLauncher.launch(null)
            } else {
                performExport(context, target, onPrepare, exportRepository) { message = it }
            }
        }
    }

    SmartisanAnimatedSheet(visible = visible, onDismiss = onDismiss) {
        SmartisanText(
            text = stringResource(R.string.export_title),
            style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = tokens.textEmphasis),
        )
        Spacer(Modifier.height(8.dp))
        SmartisanText(
            text = "${stringResource(R.string.export_format)}: ${format.name}    ${stringResource(R.string.export_size)}: $sizeText",
            style = TextStyle(fontSize = 13.sp, color = tokens.textPrimary),
        )
        if (estimatedBytes != null) {
            SmartisanText(
                text = "${stringResource(R.string.export_estimated_size)}: ${TimeFormatter.formatBytes(context, estimatedBytes)}",
                style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
            )
        }
        Spacer(Modifier.height(6.dp))
        SmartisanText(
            text = stringResource(R.string.boundary_full),
            marquee = false,
            style = TextStyle(fontSize = 11.sp, color = tokens.textSecondary),
        )
        if (format == OutputFormat.JPEG) {
            SmartisanText(text = stringResource(R.string.boundary_jpeg),
            marquee = false, style = TextStyle(fontSize = 11.sp, color = tokens.red))
        }
        if (format == OutputFormat.SVG) {
            SmartisanText(text = stringResource(R.string.boundary_svg),
            marquee = false, style = TextStyle(fontSize = 11.sp, color = tokens.red))
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            SmartisanText(text = it, style = TextStyle(fontSize = 12.sp, color = tokens.accent))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            SmartisanButton(
                text = stringResource(R.string.export_target_gallery),
                style = SmartisanButtonStyle.SECONDARY,
                onClick = { run(ExportTarget.GALLERY) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            SmartisanButton(
                text = stringResource(R.string.export_target_downloads),
                style = SmartisanButtonStyle.SECONDARY,
                onClick = { run(ExportTarget.DOWNLOADS) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            SmartisanButton(
                text = stringResource(R.string.export_target_share),
                style = SmartisanButtonStyle.PRIMARY,
                onClick = { run(ExportTarget.SHARE) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            SmartisanButton(
                text = stringResource(R.string.export_target_saf),
                style = SmartisanButtonStyle.TEXT,
                onClick = { run(ExportTarget.SAF) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        SmartisanButton(text = stringResource(R.string.common_close), style = SmartisanButtonStyle.TEXT, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

private suspend fun performExport(
    context: android.content.Context,
    target: ExportTarget,
    onPrepare: suspend (ExportTarget) -> ExportRequest?,
    repository: ExportRepository,
    onMessage: (String) -> Unit,
) {
    val request = onPrepare(target)
    if (request == null) {
        onMessage(context.getString(R.string.export_no_data))
        return
    }
    runCatching {
        if (target == ExportTarget.SHARE) {
            val result = repository.share(request)
            result.fold(
                onSuccess = { context.getString(R.string.export_share_title) },
                onFailure = {
                    val reason = (it as? com.applens.core.error.AppError)?.userMessage ?: it.message.orEmpty()
                    context.getString(R.string.export_failed_format, reason)
                },
            )
        } else {
            val result = repository.save(request)
            context.getString(R.string.export_success_format, result.displayName)
        }
    }.fold(
        onSuccess = onMessage,
        onFailure = { onMessage(context.getString(R.string.export_failed_format, it.message ?: "")) },
    )
}
