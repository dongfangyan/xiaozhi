package info.dourok.voicebot.ir

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class IrPreset(
    val id: String,
    val type: String,          // AC / TV / FAN
    val title: String,
    val description: String,
    val protocol: String,      // MIDEA_AC / GREE_AC / NEC
    val necAddr: Int = 0,
    val necExtended: Boolean = false,
    val necPowerCmd: Int = 0,
    val necVolUpCmd: Int = 0,
    val necVolDownCmd: Int = 0,
    val necMuteCmd: Int = 0
)

data class SavedIrDevice(
    val id: String = UUID.randomUUID().toString(),
    val name: String,          // 例如：房间小米空调、客厅电视
    val type: String,          // AC / TV / FAN / RAW
    val protocol: String,      // MIDEA_AC / GREE_AC / NEC / RAW
    val brandLabel: String,
    val necAddr: Int = 0,
    val necExtended: Boolean = false,
    val necPowerCmd: Int = 0,
    val necVolUpCmd: Int = 0,
    val necVolDownCmd: Int = 0,
    val necMuteCmd: Int = 0,
    val rawPowerOn: String = "",
    val rawPowerOff: String = "",
    val lastTemp: Int = 26,
    val lastMode: String = "cool"
)

object IrDeviceStore {
    private const val PREF_NAME = "app_prefs"
    private const val KEY_DEVICES = "saved_ir_devices"

    /**
     * 内置常见万能试配预设库（均为已校验标准协议）
     * 说明：米家/小米空调多为美的等厂代工，试配时优先点「美的/米家代工」与「格力」；
     * 若个别型号不响应，可在「自定义码」页直接导入 Pronto Hex / Raw 码。
     */
    val PRESETS: List<IrPreset> = listOf(
        IrPreset(
            id = "ac_coolix",
            type = "AC",
            title = "小米 / 米家 / 美的经典空调 (COOLIX 0xB2)",
            description = "国内美的与多数米家代工空调主力协议（优先试这个！）",
            protocol = "COOLIX_AC"
        ),
        IrPreset(
            id = "ac_tcl112",
            type = "AC",
            title = "小米 / TCL / 乐华 / 长虹系空调 (TCL112)",
            description = "部分米家/TCL代工空调协议",
            protocol = "TCL112_AC"
        ),
        IrPreset(
            id = "ac_midea",
            type = "AC",
            title = "美的 / 华凌 / 酷风 48-bit (MIDEA)",
            description = "标准 Midea 48-bit 协议（支持开关/温度/模式/风速）",
            protocol = "MIDEA_AC"
        ),
        IrPreset(
            id = "ac_gree",
            type = "AC",
            title = "格力 / 晶弘 / TOSOT 空调",
            description = "标准 Gree YAW1F 67-bit 协议（支持开关/温度/模式/风速）",
            protocol = "GREE_AC"
        ),
        IrPreset(
            id = "tv_nec_04",
            type = "TV",
            title = "通用电视 A (NEC 0x04 / LG 等)",
            description = "标准 32-bit NEC（电源/音量/静音）",
            protocol = "NEC",
            necAddr = 0x04,
            necPowerCmd = 0x08,
            necVolUpCmd = 0x02,
            necVolDownCmd = 0x03,
            necMuteCmd = 0x09
        ),
        IrPreset(
            id = "tv_nec_bf",
            type = "TV",
            title = "通用电视 B (NEC 0xBF / 部分海信/长虹)",
            description = "标准 32-bit NEC（电源/音量/静音）",
            protocol = "NEC",
            necAddr = 0xBF,
            necPowerCmd = 0x10,
            necVolUpCmd = 0x13,
            necVolDownCmd = 0x14,
            necMuteCmd = 0x12
        ),
        IrPreset(
            id = "tv_nec_00",
            type = "TV",
            title = "通用电视/盒子 C (NEC 0x00)",
            description = "标准 32-bit NEC（电源/音量/静音）",
            protocol = "NEC",
            necAddr = 0x00,
            necPowerCmd = 0x0C,
            necVolUpCmd = 0x10,
            necVolDownCmd = 0x11,
            necMuteCmd = 0x0D
        ),
        IrPreset(
            id = "fan_nec_00",
            type = "FAN",
            title = "通用落地扇 A (NEC 0x00)",
            description = "常见遥控风扇开关/风速",
            protocol = "NEC",
            necAddr = 0x00,
            necPowerCmd = 0x45,
            necVolUpCmd = 0x46,
            necVolDownCmd = 0x47,
            necMuteCmd = 0x44
        ),
        IrPreset(
            id = "fan_nec_80",
            type = "FAN",
            title = "通用落地扇 B (NEC 0x80)",
            description = "常见遥控风扇开关/摇头",
            protocol = "NEC",
            necAddr = 0x80,
            necPowerCmd = 0x12,
            necVolUpCmd = 0x1A,
            necVolDownCmd = 0x1E,
            necMuteCmd = 0x0F
        )
    )

    fun loadDevices(context: Context): List<SavedIrDevice> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_DEVICES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SavedIrDevice(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name"),
                    type = obj.optString("type", "AC"),
                    protocol = obj.optString("protocol", "MIDEA_AC"),
                    brandLabel = obj.optString("brandLabel"),
                    necAddr = obj.optInt("necAddr", 0),
                    necExtended = obj.optBoolean("necExtended", false),
                    necPowerCmd = obj.optInt("necPowerCmd", 0),
                    necVolUpCmd = obj.optInt("necVolUpCmd", 0),
                    necVolDownCmd = obj.optInt("necVolDownCmd", 0),
                    necMuteCmd = obj.optInt("necMuteCmd", 0),
                    rawPowerOn = obj.optString("rawPowerOn"),
                    rawPowerOff = obj.optString("rawPowerOff"),
                    lastTemp = obj.optInt("lastTemp", 26),
                    lastMode = obj.optString("lastMode", "cool")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun saveDevices(context: Context, list: List<SavedIrDevice>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("name", d.name)
                put("type", d.type)
                put("protocol", d.protocol)
                put("brandLabel", d.brandLabel)
                put("necAddr", d.necAddr)
                put("necExtended", d.necExtended)
                put("necPowerCmd", d.necPowerCmd)
                put("necVolUpCmd", d.necVolUpCmd)
                put("necVolDownCmd", d.necVolDownCmd)
                put("necMuteCmd", d.necMuteCmd)
                put("rawPowerOn", d.rawPowerOn)
                put("rawPowerOff", d.rawPowerOff)
                put("lastTemp", d.lastTemp)
                put("lastMode", d.lastMode)
            })
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_DEVICES, arr.toString())
        }
    }

    fun upsertDevice(context: Context, device: SavedIrDevice) {
        val current = loadDevices(context).toMutableList()
        val idx = current.indexOfFirst { it.id == device.id || it.name == device.name }
        if (idx >= 0) current[idx] = device else current.add(device)
        saveDevices(context, current)
    }

    fun deleteDevice(context: Context, id: String) {
        val next = loadDevices(context).filterNot { it.id == id }
        saveDevices(context, next)
    }

    /**
     * 按设备与指令生成并发送红外信号，同时在空调操作时记住上次温度/模式
     */
    fun executeAction(
        context: Context,
        device: SavedIrDevice,
        action: String,
        temp: Int? = null,
        mode: String? = null,
        fan: String? = null
    ): Result<String> {
        val tx = IrTransmitter(context)
        val act = action.lowercase().trim()
        val targetTemp = (temp ?: device.lastTemp).coerceIn(16, 30)
        val targetModeStr = (mode ?: device.lastMode).lowercase()
        val acMode = when {
            targetModeStr.contains("heat") || targetModeStr.contains("制热") -> AcMode.HEAT
            targetModeStr.contains("dry") || targetModeStr.contains("除湿") -> AcMode.DRY
            targetModeStr.contains("fan") || targetModeStr.contains("送风") -> AcMode.FAN
            targetModeStr.contains("auto") || targetModeStr.contains("自动") -> AcMode.AUTO
            else -> AcMode.COOL
        }
        val acFan = when (fan?.lowercase()) {
            "low", "低" -> AcFan.LOW
            "mid", "medium", "中" -> AcFan.MID
            "high", "高" -> AcFan.HIGH
            else -> AcFan.AUTO
        }

        val signal: IrSignal?
        val summary: String

        when (device.protocol) {
            "COOLIX_AC" -> {
                val powerOn = act != "off" && act != "close" && act != "关闭"
                signal = IrEncoders.encodeCoolixAc(powerOn, acMode, targetTemp, acFan)
                summary = if (powerOn) "已开启「${device.name}」（${modeCn(acMode)} ${targetTemp}°C）"
                else "已关闭「${device.name}」"
                if (powerOn) upsertDevice(context, device.copy(lastTemp = targetTemp, lastMode = targetModeStr))
            }

            "TCL112_AC" -> {
                val powerOn = act != "off" && act != "close" && act != "关闭"
                signal = IrEncoders.encodeTcl112Ac(powerOn, acMode, targetTemp, acFan)
                summary = if (powerOn) "已开启「${device.name}」（${modeCn(acMode)} ${targetTemp}°C）"
                else "已关闭「${device.name}」"
                if (powerOn) upsertDevice(context, device.copy(lastTemp = targetTemp, lastMode = targetModeStr))
            }

            "MIDEA_AC" -> {
                val powerOn = act != "off" && act != "close" && act != "关闭"
                signal = IrEncoders.encodeMideaAc(powerOn, acMode, targetTemp, acFan)
                summary = if (powerOn) "已开启「${device.name}」（${modeCn(acMode)} ${targetTemp}°C）"
                else "已关闭「${device.name}」"
                if (powerOn) upsertDevice(context, device.copy(lastTemp = targetTemp, lastMode = targetModeStr))
            }

            "GREE_AC" -> {
                val powerOn = act != "off" && act != "close" && act != "关闭"
                signal = IrEncoders.encodeGreeAc(powerOn, acMode, targetTemp, acFan)
                summary = if (powerOn) "已开启「${device.name}」（${modeCn(acMode)} ${targetTemp}°C）"
                else "已关闭「${device.name}」"
                if (powerOn) upsertDevice(context, device.copy(lastTemp = targetTemp, lastMode = targetModeStr))
            }

            "NEC" -> {
                val cmd = when (act) {
                    "vol_up", "音量加" -> device.necVolUpCmd
                    "vol_down", "音量减" -> device.necVolDownCmd
                    "mute", "静音" -> device.necMuteCmd
                    else -> device.necPowerCmd
                }
                signal = IrEncoders.encodeNec(device.necAddr, cmd, device.necExtended)
                summary = "已向「${device.name}」发送 $act 红外指令"
            }

            "RAW" -> {
                val codeStr = if (act == "off" || act == "close" || act == "关闭") {
                    device.rawPowerOff.ifBlank { device.rawPowerOn }
                } else {
                    device.rawPowerOn.ifBlank { device.rawPowerOff }
                }
                signal = IrEncoders.parseCustomCode(codeStr)
                summary = "已向「${device.name}」发送自定义红外指令"
            }

            else -> {
                return Result.failure(IllegalArgumentException("不支持的协议: ${device.protocol}"))
            }
        }

        if (signal == null) {
            return Result.failure(IllegalArgumentException("「${device.name}」的红外码格式无效"))
        }
        return tx.transmit(signal).map { summary }
    }

    private fun modeCn(mode: AcMode): String = when (mode) {
        AcMode.COOL -> "制冷"
        AcMode.HEAT -> "制热"
        AcMode.DRY -> "除湿"
        AcMode.FAN -> "送风"
        AcMode.AUTO -> "自动"
    }
}
