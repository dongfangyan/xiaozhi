package info.dourok.voicebot.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.dourok.voicebot.ir.AcMode
import info.dourok.voicebot.ir.IrDeviceStore
import info.dourok.voicebot.ir.IrEncoders
import info.dourok.voicebot.ir.IrPreset
import info.dourok.voicebot.ir.IrTransmitter
import info.dourok.voicebot.ir.SavedIrDevice
import info.dourok.voicebot.ui.components.DeskTheme
import info.dourok.voicebot.ui.theme.AppThemeState

@Composable
fun IrRemoteScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val transmitter = remember { IrTransmitter(context) }
    val hasIr = remember { transmitter.hasIrEmitter() }
    val isDark by AppThemeState.isDarkFlow.collectAsState()
    val theme = if (isDark) DeskTheme.BLACK_GOLD else DeskTheme.SAKURA_FRESH
    val onAccent = if (isDark) Color(0xFF1A1A20) else Color.White

    var devices by remember { mutableStateOf(IrDeviceStore.loadDevices(context)) }
    var selectedType by remember { mutableStateOf("AC") }
    var selectedPreset by remember { mutableStateOf<IrPreset?>(null) }
    var customName by remember { mutableStateOf("") }
    var rawOn by remember { mutableStateOf("") }
    var rawOff by remember { mutableStateOf("") }
    var statusBanner by remember {
        mutableStateOf(
            if (hasIr) "红外发射器就绪！先点「试发开机」对准家电测试，响了再起名保存"
            else "当前设备未检测到红外发射器"
        )
    }

    fun refresh() {
        devices = IrDeviceStore.loadDevices(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            // 顶部返回栏 + 红外灯自检
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = theme.textPrimary
                        )
                    }
                    Text(
                        text = "万能红外遥控 · 小智接入",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    )
                }
                OutlinedButton(
                    onClick = {
                        transmitter.transmit(IrEncoders.encodeHardwareTestPulse()).fold(
                            onSuccess = {
                                statusBanner = "已发射自检光束！请用手机相机对准 P601 顶部红外孔，若看到紫白光闪烁说明硬件正常"
                            },
                            onFailure = {
                                statusBanner = "红外自检发射失败：${it.message}"
                            }
                        )
                    }
                ) {
                    Text("红外灯自检", color = theme.eyeColor)
                }
            }

            // 状态提示条
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = theme.surface)
            ) {
                Text(
                    text = statusBanner,
                    modifier = Modifier.padding(12.dp),
                    color = if (hasIr) theme.eyeColor else Color(0xFFFF7A66),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 已保存设备区
                item {
                    Text(
                        text = "已保存家电（小智可直接语音控制）",
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (devices.isEmpty()) {
                    item {
                        Text(
                            text = "还没有保存任何家电。在下方试配成功后起个名字（如「房间小米空调」），就能对小智说「打开房间小米空调」。",
                            color = theme.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    items(devices, key = { it.id }) { dev ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surface.copy(alpha = 0.9f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.name,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = "${dev.type} · ${dev.brandLabel.ifBlank { dev.protocol }}",
                                            color = theme.textSecondary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = {
                                        IrDeviceStore.deleteDevice(context, dev.id)
                                        refresh()
                                        statusBanner = "已删除「${dev.name}」"
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = theme.textSecondary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            IrDeviceStore.executeAction(context, dev, "on").fold(
                                                onSuccess = { statusBanner = it },
                                                onFailure = { statusBanner = "失败：${it.message}" }
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = onAccent)
                                    ) {
                                        Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("开")
                                    }
                                    OutlinedButton(onClick = {
                                        IrDeviceStore.executeAction(context, dev, "off").fold(
                                            onSuccess = { statusBanner = it },
                                            onFailure = { statusBanner = "失败：${it.message}" }
                                        )
                                    }) {
                                        Text("关", color = theme.textPrimary)
                                    }
                                    if (dev.type == "AC") {
                                        OutlinedButton(onClick = {
                                            val next = (dev.lastTemp - 1).coerceIn(16, 30)
                                            IrDeviceStore.executeAction(context, dev, "set_temp", temp = next).fold(
                                                onSuccess = { statusBanner = it; refresh() },
                                                onFailure = { statusBanner = "失败：${it.message}" }
                                            )
                                        }) {
                                            Text("-", color = theme.textPrimary)
                                        }
                                        OutlinedButton(onClick = {
                                            val next = (dev.lastTemp + 1).coerceIn(16, 30)
                                            IrDeviceStore.executeAction(context, dev, "set_temp", temp = next).fold(
                                                onSuccess = { statusBanner = it; refresh() },
                                                onFailure = { statusBanner = "失败：${it.message}" }
                                            )
                                        }) {
                                            Text("+", color = theme.textPrimary)
                                        }
                                    } else if (dev.protocol == "NEC") {
                                        OutlinedButton(onClick = {
                                            IrDeviceStore.executeAction(context, dev, "vol_up").fold(
                                                onSuccess = { statusBanner = it },
                                                onFailure = { statusBanner = "失败：${it.message}" }
                                            )
                                        }) {
                                            Text("音量+", color = theme.textPrimary)
                                        }
                                        OutlinedButton(onClick = {
                                            IrDeviceStore.executeAction(context, dev, "vol_down").fold(
                                                onSuccess = { statusBanner = it },
                                                onFailure = { statusBanner = "失败：${it.message}" }
                                            )
                                        }) {
                                            Text("音量-", color = theme.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 万能试配添加区
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "添加新设备（万能试配）",
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AC" to "空调", "TV" to "电视", "FAN" to "风扇", "RAW" to "自定义码").forEach { (key, label) ->
                            FilterChip(
                                selected = selectedType == key,
                                onClick = { selectedType = key; selectedPreset = null },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (selectedType != "RAW") {
                    val filtered = IrDeviceStore.PRESETS.filter { it.type == selectedType }
                    items(filtered, key = { it.id }) { preset ->
                        val isSelected = selectedPreset?.id == preset.id
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) theme.accent.copy(alpha = 0.18f) else theme.surface.copy(alpha = 0.72f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(preset.title, fontWeight = FontWeight.Bold, color = theme.textPrimary)
                                Text(preset.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val sig = when (preset.protocol) {
                                            "COOLIX_AC" -> IrEncoders.encodeCoolixAc(true, AcMode.COOL, 26)
                                            "TCL112_AC" -> IrEncoders.encodeTcl112Ac(true, AcMode.COOL, 26)
                                            "MIDEA_AC" -> IrEncoders.encodeMideaAc(true, AcMode.COOL, 26)
                                            "GREE_AC" -> IrEncoders.encodeGreeAc(true, AcMode.COOL, 26)
                                            else -> IrEncoders.encodeNec(preset.necAddr, preset.necPowerCmd, preset.necExtended)
                                        }
                                        transmitter.transmit(sig).fold(
                                            onSuccess = {
                                                selectedPreset = preset
                                                statusBanner = "已试发「${preset.title}」开机信号！如果家电有反应，在下方输入名字点保存"
                                            },
                                            onFailure = { statusBanner = "发射失败：${it.message}" }
                                        )
                                    }) {
                                        Text("试发开机", color = theme.eyeColor)
                                    }
                                    OutlinedButton(onClick = {
                                        val sig = when (preset.protocol) {
                                            "COOLIX_AC" -> IrEncoders.encodeCoolixAc(false)
                                            "TCL112_AC" -> IrEncoders.encodeTcl112Ac(false)
                                            "MIDEA_AC" -> IrEncoders.encodeMideaAc(false)
                                            "GREE_AC" -> IrEncoders.encodeGreeAc(false)
                                            else -> IrEncoders.encodeNec(preset.necAddr, preset.necPowerCmd, preset.necExtended)
                                        }
                                        transmitter.transmit(sig).fold(
                                            onSuccess = { statusBanner = "已试发「${preset.title}」关机信号" },
                                            onFailure = { statusBanner = "发射失败：${it.message}" }
                                        )
                                    }) {
                                        Text("试发关机", color = theme.textPrimary)
                                    }
                                    Button(onClick = {
                                        selectedPreset = preset
                                        if (customName.isBlank()) {
                                            customName = when (preset.type) {
                                                "AC" -> "房间空调"
                                                "TV" -> "客厅电视"
                                                else -> "房间风扇"
                                            }
                                        }
                                    }) {
                                        Text("好使，选它")
                                    }
                                }
                            }
                        }
                    }

                    if (selectedPreset != null) {
                        item {
                            SaveDeviceCard(
                                theme = theme,
                                label = "给「${selectedPreset!!.title}」起个好叫的名字：",
                                nameValue = customName,
                                onNameChange = { customName = it },
                                onSave = {
                                    val preset = selectedPreset ?: return@SaveDeviceCard
                                    val name = customName.trim()
                                    if (name.isEmpty()) {
                                        Toast.makeText(context, "请先输入设备名称", Toast.LENGTH_SHORT).show()
                                        return@SaveDeviceCard
                                    }
                                    IrDeviceStore.upsertDevice(
                                        context,
                                        SavedIrDevice(
                                            name = name,
                                            type = preset.type,
                                            protocol = preset.protocol,
                                            brandLabel = preset.title,
                                            necAddr = preset.necAddr,
                                            necExtended = preset.necExtended,
                                            necPowerCmd = preset.necPowerCmd,
                                            necVolUpCmd = preset.necVolUpCmd,
                                            necVolDownCmd = preset.necVolDownCmd,
                                            necMuteCmd = preset.necMuteCmd
                                        )
                                    )
                                    refresh()
                                    statusBanner = "已保存「$name」！现在可以直接对小智说「打开$name」"
                                    customName = ""
                                    selectedPreset = null
                                }
                            )
                        }
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surface.copy(alpha = 0.8f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("粘贴 Pronto Hex (0000 ...) 或原始码 (38000,9000,4500,...)", color = theme.textSecondary, style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(
                                    value = rawOn,
                                    onValueChange = { rawOn = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("开机红外码") },
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = theme.textPrimary,
                                        unfocusedTextColor = theme.textPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = rawOff,
                                    onValueChange = { rawOff = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("关机红外码（可选，留空同开机）") },
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = theme.textPrimary,
                                        unfocusedTextColor = theme.textPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = customName,
                                    onValueChange = { customName = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("设备名称（例如：房间小米空调）") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = theme.textPrimary,
                                        unfocusedTextColor = theme.textPrimary
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val sig = IrEncoders.parseCustomCode(rawOn)
                                        if (sig == null) {
                                            statusBanner = "开机码格式无效"
                                        } else {
                                            transmitter.transmit(sig).fold(
                                                onSuccess = { statusBanner = "已试发自定义开机码 (${sig.frequencyHz}Hz)" },
                                                onFailure = { statusBanner = "发射失败：${it.message}" }
                                            )
                                        }
                                    }) { Text("试发开机", color = theme.eyeColor) }
                                    Button(onClick = {
                                        val name = customName.trim()
                                        if (name.isEmpty() || IrEncoders.parseCustomCode(rawOn) == null) {
                                            statusBanner = "请填写有效设备名和开机码"
                                            return@Button
                                        }
                                        IrDeviceStore.upsertDevice(
                                            context,
                                            SavedIrDevice(
                                                name = name,
                                                type = "RAW",
                                                protocol = "RAW",
                                                brandLabel = "自定义红外码",
                                                rawPowerOn = rawOn.trim(),
                                                rawPowerOff = rawOff.trim()
                                            )
                                        )
                                        refresh()
                                        statusBanner = "已保存「$name」！现在可以对小智说「打开$name」"
                                        customName = ""; rawOn = ""; rawOff = ""
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("保存并接入小智")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveDeviceCard(
    theme: DeskTheme,
    label: String,
    nameValue: String,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = theme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = theme.textPrimary, style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = nameValue,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("例如：房间小米空调") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    focusedBorderColor = theme.accent
                )
            )
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
                Text("保存并接入小智")
            }
        }
    }
}
