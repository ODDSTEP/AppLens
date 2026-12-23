package com.applens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

/** 崩溃后下次启动提示：一键复制、导出日志到 Download/AppLens/ 或直接进入软件。 */
@Composable
fun CrashLogDialog(
    visible: Boolean,
    title: String,
    message: String,
    logText: String,
    copyLabel: String,
    exportLabel: String,
    enterLabel: String,
    onCopy: () -> Unit,
    onExport: () -> Unit,
    onEnter: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    SmartisanAnimatedSheet(visible = visible, onDismiss = onEnter) {
        SmartisanText(
            text = title,
            style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = tokens.textEmphasis),
        )
        Spacer(Modifier.height(6.dp))
        SmartisanText(
            text = message,
            marquee = false,
            style = TextStyle(fontSize = 13.sp, color = tokens.textSecondary),
        )
        Spacer(Modifier.height(10.dp))
        SmartisanText(
            text = logText.take(4000),
            marquee = false,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp)
                .verticalScroll(rememberScrollState())
                .background(tokens.raised, RoundedCornerShape(dims.ButtonCorner))
                .padding(10.dp),
            style = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = tokens.textPrimary),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            SmartisanButton(text = copyLabel, style = SmartisanButtonStyle.SECONDARY, onClick = onCopy, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            SmartisanButton(text = exportLabel, style = SmartisanButtonStyle.SECONDARY, onClick = onExport, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        SmartisanButton(text = enterLabel, onClick = onEnter, modifier = Modifier.fillMaxWidth())
    }
}
