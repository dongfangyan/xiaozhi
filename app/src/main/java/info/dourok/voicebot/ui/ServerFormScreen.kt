package info.dourok.voicebot.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import info.dourok.voicebot.R
import info.dourok.voicebot.UiState
import info.dourok.voicebot.data.model.SelfHostConfig
import info.dourok.voicebot.data.model.ServerType
import info.dourok.voicebot.data.model.TransportType
import info.dourok.voicebot.data.model.XiaoZhiConfig
import info.dourok.voicebot.ui.components.DeskTheme
import info.dourok.voicebot.ui.components.ExternalThemeManager
import info.dourok.voicebot.ui.theme.AppThemeState

// 设置页：毛玻璃分组卡，背景跟随桌搭主题（少女清新/黑金等）
@Composable
fun ServerFormScreen(
    viewModel: FormViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null
) {
    val formState by viewModel.formState.collectAsState()
    val validationResult by viewModel.validationResult.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val context = LocalContext.current
    val isDark by AppThemeState.isDarkFlow.collectAsState()
    val theme = if (isDark) DeskTheme.BLACK_GOLD else DeskTheme.SAKURA_FRESH
    // accent 上的字色：粉底用白字，黑金底用深字（与音乐页一致）
    val onAccent = if (isDark) Color(0xFF1A1A20) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))
    ) {
        // 右上 accent 光晕，呼应主界面氛围
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        listOf(theme.accent.copy(alpha = 0.28f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        listOf(theme.eyeGlow.copy(alpha = 0.22f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .background(theme.surface.copy(alpha = 0.65f), CircleShape)
                            .border(1.dp, theme.textSecondary.copy(alpha = 0.20f), CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = theme.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "设置",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    )
                    Text(
                        "服务器连接与表情主题包 · ${theme.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary
                    )
                }
            }

            GlassCard(theme) {
                SectionTitle("服务器类型", theme)
                ServerTypeSection(
                    selectedType = formState.serverType,
                    onTypeSelected = viewModel::updateServerType,
                    theme = theme,
                    onAccent = onAccent
                )
            }

            GlassCard(theme) {
                SectionTitle("连接地址", theme)
                ServerConfigSection(
                    serverType = formState.serverType,
                    xiaoZhiConfig = formState.xiaoZhiConfig,
                    selfHostConfig = formState.selfHostConfig,
                    errors = validationResult.errors,
                    onXiaoZhiUpdate = viewModel::updateXiaoZhiConfig,
                    onSelfHostUpdate = viewModel::updateSelfHostConfig,
                    theme = theme,
                    onAccent = onAccent
                )
            }

            Button(
                onClick = { viewModel.submitForm() },
                enabled = uiState !is UiState.Loading,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = onAccent,
                    disabledContainerColor = theme.accent.copy(alpha = 0.45f),
                    disabledContentColor = onAccent.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                if (uiState is UiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = onAccent,
                        strokeWidth = 3.dp
                    )
                } else {
                    Text(
                        stringResource(R.string.label_conn),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (val state = uiState) {
                is UiState.Loading -> {}
                is UiState.Success -> StatusPill(state.message, theme.accent, theme)
                is UiState.Error -> StatusPill(state.message, MaterialTheme.colorScheme.error, theme)
                is UiState.Idle -> {}
            }

            GlassCard(theme) {
                SectionTitle("主题包目录", theme)
                ThemeDirectorySection(theme = theme, onAccent = onAccent)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GlassCard(theme: DeskTheme, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = theme.surface.copy(alpha = 0.72f),
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = theme.textSecondary.copy(alpha = 0.18f),
                shape = RoundedCornerShape(36.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) { content() }
    }
}

@Composable
private fun SectionTitle(title: String, theme: DeskTheme) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(theme.accent, CircleShape)
        )
        Text(
            title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary
        )
    }
}

@Composable
private fun StatusPill(message: String, dotColor: Color, theme: DeskTheme) {
    Surface(
        shape = RoundedCornerShape(50),
        color = theme.surface.copy(alpha = 0.72f),
        modifier = Modifier.border(
            width = 1.dp,
            color = theme.textSecondary.copy(alpha = 0.18f),
            shape = RoundedCornerShape(50)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(dotColor, CircleShape)
            )
            Text(message, color = theme.textPrimary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// 胶囊单选：选中 accent 底，未选毛玻璃描边
@Composable
private fun <T> ChipSelector(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    theme: DeskTheme,
    onAccent: Color,
    onSelected: (T) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) theme.accent else theme.surface.copy(alpha = 0.5f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .border(
                        width = 1.dp,
                        color = if (isSelected) theme.accent else theme.textSecondary.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelected(option) }
            ) {
                Text(
                    text = label(option),
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 12.dp),
                    fontSize = 16.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) onAccent else theme.textSecondary
                )
            }
        }
    }
}

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    theme: DeskTheme
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = theme.textPrimary,
            unfocusedTextColor = theme.textPrimary,
            focusedContainerColor = theme.surface.copy(alpha = 0.45f),
            unfocusedContainerColor = theme.surface.copy(alpha = 0.45f),
            focusedBorderColor = theme.accent,
            unfocusedBorderColor = theme.textSecondary.copy(alpha = 0.35f),
            focusedLabelColor = theme.accent,
            unfocusedLabelColor = theme.textSecondary,
            cursorColor = theme.accent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ThemeDirectorySection(theme: DeskTheme, onAccent: Color) {
    val context = LocalContext.current
    var customDir by remember { mutableStateOf(ExternalThemeManager.getCustomThemeDir(context)) }
    var packs by remember { mutableStateOf(ExternalThemeManager.scanPacks(context)) }

    val dirPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val resolved = ExternalThemeManager.resolveTreeUriToPath(uri)
            if (resolved != null) {
                ExternalThemeManager.setCustomThemeDir(context, resolved)
                customDir = resolved
                packs = ExternalThemeManager.scanPacks(context)
                Toast.makeText(context, "已设置主题目录：$resolved（共识别 ${packs.size} 套）", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "无法解析该目录路径，请直接选 SD 卡或内置存储下的文件夹", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "外置表情主题包目录",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = theme.textPrimary
        )
        Text(
            text = "当前目录：${customDir ?: "自动扫描所有内置/外置 SD 卡下的 XiaozhiThemes/"}",
            style = MaterialTheme.typography.bodySmall,
            color = theme.textSecondary
        )
        Text(
            text = if (packs.isEmpty()) "未发现外置主题包"
            else "已识别 ${packs.size} 套：" + packs.joinToString("、") {
                "${it.label}(${it.emotions.size}+${it.scenes.size})"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { dirPicker.launch(null) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = onAccent
                )
            ) {
                Text("手动选择目录")
            }
            OutlinedButton(
                onClick = {
                    packs = ExternalThemeManager.scanPacks(context)
                    Toast.makeText(context, "已刷新，识别到 ${packs.size} 套主题包", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
            ) {
                Text("刷新")
            }
            if (customDir != null) {
                OutlinedButton(
                    onClick = {
                        ExternalThemeManager.setCustomThemeDir(context, null)
                        customDir = null
                        packs = ExternalThemeManager.scanPacks(context)
                        Toast.makeText(context, "已恢复自动扫描", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textPrimary)
                ) {
                    Text("恢复自动")
                }
            }
        }
    }
}

@Composable
fun ServerTypeSection(
    selectedType: ServerType,
    onTypeSelected: (ServerType) -> Unit,
    theme: DeskTheme,
    onAccent: Color
) {
    ChipSelector(
        options = ServerType.entries,
        selected = selectedType,
        label = { it.name },
        theme = theme,
        onAccent = onAccent,
        onSelected = onTypeSelected
    )
}

@Composable
fun ServerConfigSection(
    serverType: ServerType,
    xiaoZhiConfig: XiaoZhiConfig,
    selfHostConfig: SelfHostConfig,
    errors: Map<String, String>,
    onXiaoZhiUpdate: (XiaoZhiConfig) -> Unit,
    onSelfHostUpdate: (SelfHostConfig) -> Unit,
    theme: DeskTheme,
    onAccent: Color
) {
    when (serverType) {
        ServerType.XiaoZhi -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassTextField(
                    value = xiaoZhiConfig.webSocketUrl,
                    onValueChange = { onXiaoZhiUpdate(xiaoZhiConfig.copy(webSocketUrl = it)) },
                    label = "WebSocket URL",
                    error = errors["xiaoZhiWebSocketUrl"],
                    theme = theme
                )
                GlassTextField(
                    value = xiaoZhiConfig.qtaUrl,
                    onValueChange = { onXiaoZhiUpdate(xiaoZhiConfig.copy(qtaUrl = it)) },
                    label = "QTA URL",
                    error = errors["qtaUrl"],
                    theme = theme
                )
                Text(
                    "传输类型",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.textPrimary
                )
                ChipSelector(
                    options = TransportType.entries,
                    selected = xiaoZhiConfig.transportType,
                    label = { it.name },
                    theme = theme,
                    onAccent = onAccent,
                    onSelected = { onXiaoZhiUpdate(xiaoZhiConfig.copy(transportType = it)) }
                )
            }
        }
        ServerType.SelfHost -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassTextField(
                    value = selfHostConfig.webSocketUrl,
                    onValueChange = { onSelfHostUpdate(selfHostConfig.copy(webSocketUrl = it)) },
                    label = "WebSocket URL",
                    error = errors["selfHostWebSocketUrl"],
                    theme = theme
                )
                Text(
                    "传输类型: WebSockets (固定)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.textPrimary
                )
            }
        }
    }
}
