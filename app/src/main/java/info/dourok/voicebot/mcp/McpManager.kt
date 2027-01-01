package info.dourok.voicebot.mcp

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.util.Log
import info.dourok.voicebot.ir.IrDeviceStore
import info.dourok.voicebot.ir.IrEncoders
import info.dourok.voicebot.ir.IrTransmitter
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.SceneAutoDetector
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 小智 AI 协议的轻量本地 MCP 服务端（针对 SM-P601 平板适配）
 * 支持:
 *   - self.app.list_installed: 列出平板已安装可启动应用
 *   - self.app.open: 按名称/别名或包名打开应用
 *   - self.device.get_status: 查询平板电量、充电状态、媒体音量、时间
 *   - self.ir.list_devices: 列出用户在万能遥控里已保存的家电名称
 *   - self.ir.control_device: 用 P601 红外发射器控制已保存的家电（开/关/调温/模式/风速/音量）
 *   - self.ir.send_raw: 发射自定义 Pronto Hex 或原始红外码
 */
class McpManager(private val context: Context) {
    companion object {
        private const val TAG = "McpManager"

        private val APP_ALIASES = linkedMapOf(
            "bilibili" to "com.bilibili.bilithings",
            "b站" to "com.bilibili.bilithings",
            "哔哩哔哩" to "com.bilibili.bilithings",
            "抖音" to "com.ss.android.ugc.aweme",
            "douyin" to "com.ss.android.ugc.aweme",
            "夸克" to "com.quark.browser",
            "夸克浏览器" to "com.quark.browser",
            "浏览器" to "com.quark.browser",
            "quark" to "com.quark.browser",
            "wps" to "cn.wps.moffice_eng",
            "文档" to "cn.wps.moffice_eng",
            "办公" to "cn.wps.moffice_eng",
            "es文件" to "com.estrongs.android.pop",
            "es文件浏览器" to "com.estrongs.android.pop",
            "文件管理" to "com.estrongs.android.pop",
            "豆包" to "com.larus.nova",
            "易控" to "top.saymzx.easycontrol.app",
            "easycontrol" to "top.saymzx.easycontrol.app",
            "投屏" to "top.saymzx.easycontrol.app",
            "刷题" to "top.saymzx.easycontrol.app",
            "粉笔" to "top.saymzx.easycontrol.app",
            "设置" to "com.android.settings",
            "系统设置" to "com.android.settings",
            "settings" to "com.android.settings"
        )
    }

    fun handleMcpMessage(root: JSONObject, sessionId: String): String? {
        val payload = root.optJSONObject("payload") ?: return null
        val id = if (payload.has("id") && !payload.isNull("id")) payload.get("id") else null
        val method = payload.optString("method")
        val params = payload.optJSONObject("params") ?: JSONObject()

        Log.i(TAG, "MCP recv method=$method id=$id params=$params")
        if (id == null) return null

        val result = try {
            when (method) {
                "initialize" -> buildInitializeResult()
                "tools/list" -> buildToolsListResult()
                "tools/call" -> handleToolCall(params)
                else -> return wrapError(sessionId, id, -32601, "Method not found: $method")
            }
        } catch (e: Exception) {
            Log.e(TAG, "MCP error handling $method", e)
            return wrapError(sessionId, id, -32603, e.message ?: "Internal error")
        }

        return wrapResult(sessionId, id, result)
    }

    private fun buildInitializeResult(): JSONObject {
        return JSONObject().apply {
            put("protocolVersion", "2024-11-05")
            put("capabilities", JSONObject().apply {
                put("tools", JSONObject())
            })
            put("serverInfo", JSONObject().apply {
                put("name", "xiaozhi-p601")
                put("version", "1.2.0")
            })
        }
    }

    private fun buildToolsListResult(): JSONObject {
        val tools = JSONArray().apply {
            put(JSONObject().apply {
                put("name", "self.app.list_installed")
                put("description", "列出当前三星 P601 平板上已安装并可启动的应用名称和包名。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject())
                })
            })
            put(JSONObject().apply {
                put("name", "self.app.open")
                put("description", "在三星 P601 平板上打开指定应用，支持中文常用名（如 B站、抖音、夸克、WPS、豆包、易控/投屏/刷题/粉笔、ES文件浏览器、设置）或完整包名。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("name", JSONObject().apply {
                            put("type", "string")
                            put("description", "要打开的应用名称、别名或包名")
                        })
                    })
                    put("required", JSONArray().apply { put("name") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.device.get_status")
                put("description", "获取当前三星 P601 平板的电量、充电状态、媒体音量、红外硬件状态和本地时间。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject())
                })
            })
            put(JSONObject().apply {
                put("name", "self.ir.list_devices")
                put("description", "列出用户已经在平板万能遥控中配好并命名的红外家电（例如「房间小米空调」「客厅电视」）。控制家电前如果不确定设备名可先调用。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject())
                })
            })
            put(JSONObject().apply {
                put("name", "self.ir.control_device")
                put("description", "通过三星 P601 内置红外发射器控制已保存的家电，支持开关、空调调温/模式/风速、电视/风扇音量与静音。会模糊匹配用户起的设备名称（如「房间小米空调」）。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("name", JSONObject().apply {
                            put("type", "string")
                            put("description", "家电名称，例如：房间小米空调、客厅电视、风扇")
                        })
                        put("action", JSONObject().apply {
                            put("type", "string")
                            put("description", "动作：on(开机/打开)、off(关机/关闭)、set_temp(调温)、vol_up(音量加)、vol_down(音量减)、mute(静音)、toggle(切换)")
                        })
                        put("temp", JSONObject().apply {
                            put("type", "integer")
                            put("description", "空调目标温度（16-30），可选")
                        })
                        put("mode", JSONObject().apply {
                            put("type", "string")
                            put("description", "空调模式：cool(制冷)、heat(制热)、auto(自动)、dry(除湿)、fan(送风)，可选")
                        })
                        put("fan", JSONObject().apply {
                            put("type", "string")
                            put("description", "空调风速：auto(自动)、low(低)、mid(中)、high(高)，可选")
                        })
                    })
                    put("required", JSONArray().apply {
                        put("name")
                        put("action")
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.ir.send_raw")
                put("description", "直接通过 P601 红外发射 Pronto Hex（0000 ...）或逗号分隔的原始红外脉冲码（freq,p1,p2,...）。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("code", JSONObject().apply {
                            put("type", "string")
                            put("description", "Pronto Hex 或 '38000,9000,4500,...' 原始码")
                        })
                    })
                    put("required", JSONArray().apply { put("code") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.music.list")
                put("description", "扫描并列出三星 P601 平板本地音乐、夸克下载目录以及已同步的夸克云盘 MP3 歌曲。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("keyword", JSONObject().apply {
                            put("type", "string")
                            put("description", "可选搜索关键词，例如：儿歌、小星星、周杰伦")
                        })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.music.play")
                put("description", "在三星 P601 平板上播放本地音乐、夸克下载歌曲或已同步的夸克云盘 MP3，支持按歌名/歌手模糊匹配或说「随机」。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("query", JSONObject().apply {
                            put("type", "string")
                            put("description", "歌名、歌手关键词，或 '随机'")
                        })
                    })
                    put("required", JSONArray().apply { put("query") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.music.control")
                put("description", "控制 P601 当前音乐播放：pause(暂停)、resume(继续)、stop(停止)、next(下一首)、prev(上一首)、status(查询当前播放状态)。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("action", JSONObject().apply {
                            put("type", "string")
                            put("description", "pause / resume / stop / next / prev / status")
                        })
                    })
                    put("required", JSONArray().apply { put("action") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.scene.set")
                put("description", "切换泡芙桌搭的动画场景，支持：auto(恢复节日/天气/时间自动切换)、snow(下雪)、rain(下雨)、newyear(新年)、office(办公)、sunny(晴天)、study(学习)、birthday(生日)、night(夜晚)、sport(运动)、cooking(做饭)、travel(旅行)、music(听歌)。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("scene", JSONObject().apply {
                            put("type", "string")
                            put("description", "场景名：auto/snow/rain/newyear/office/sunny/study/birthday/night/sport/cooking/travel/music")
                        })
                    })
                    put("required", JSONArray().apply { put("scene") })
                })
            })
        }
        return JSONObject().apply { put("tools", tools) }
    }

    private fun handleToolCall(params: JSONObject): JSONObject {
        val toolName = params.optString("name")
        val args = params.optJSONObject("arguments") ?: JSONObject()

        return when (toolName) {
            "self.app.list_installed" -> toolTextResult(listInstalledAppsText(), false)
            "self.app.open" -> {
                val target = args.optString("name").trim()
                if (target.isEmpty()) toolTextResult("请提供要打开的应用名称或包名", true)
                else openApp(target)
            }
            "self.device.get_status" -> toolTextResult(getDeviceStatusText(), false)
            "self.ir.list_devices" -> toolTextResult(listIrDevicesText(), false)
            "self.ir.control_device" -> controlIrDevice(args)
            "self.ir.send_raw" -> {
                val code = args.optString("code").trim()
                val signal = IrEncoders.parseCustomCode(code)
                    ?: return toolTextResult("红外码格式无法解析，请提供 Pronto Hex 或 freq,p1,p2,...", true)
                IrTransmitter(context).transmit(signal).fold(
                    onSuccess = { toolTextResult("已发射自定义红外信号（${signal.frequencyHz}Hz）", false) },
                    onFailure = { toolTextResult("红外发射失败：${it.message}", true) }
                )
            }
            "self.music.list" -> toolTextResult(listMusicText(args.optString("keyword").trim()), false)
            "self.music.play" -> {
                val query = args.optString("query").trim()
                LocalMusicPlayer.playByQuery(context, query).fold(
                    onSuccess = { toolTextResult(it, false) },
                    onFailure = { toolTextResult(it.message ?: "播放失败", true) }
                )
            }
            "self.music.control" -> controlMusic(args.optString("action").trim())
            "self.scene.set" -> {
                val scene = args.optString("scene").trim()
                val low = scene.lowercase(Locale.getDefault())
                if (low.isEmpty() || low == "auto" || low == "自动" || low == "none") {
                    SceneAutoDetector.setMcpScene(null)
                    toolTextResult("已恢复自动场景（按节日/天气/音乐/昼夜自动切换）", false)
                } else if (low in SceneAutoDetector.VALID_SCENES) {
                    SceneAutoDetector.setMcpScene(low, "语音")
                    toolTextResult("已把泡芙场景切换到「$low」", false)
                } else {
                    toolTextResult("不支持的场景：$scene（支持 auto/snow/rain/newyear/office/sunny/study/birthday/night/sport/cooking/travel/music）", true)
                }
            }
            else -> toolTextResult("未知工具: $toolName", true)
        }
    }

    private fun listMusicText(keyword: String): String {
        val tracks = LocalMusicPlayer.scanTracks(context)
        if (tracks.isEmpty()) {
            return "曲库为空。请把 MP3 放入 /sdcard/Music 或夸克下载目录，或在平板顶部「音乐」页填写夸克云盘 Cookie 同步歌曲。"
        }
        val filtered = if (keyword.isBlank()) tracks else {
            val k = keyword.lowercase(Locale.getDefault())
            tracks.filter {
                it.title.lowercase(Locale.getDefault()).contains(k) ||
                    it.artist.lowercase(Locale.getDefault()).contains(k) ||
                    it.sourceLabel.lowercase(Locale.getDefault()).contains(k)
            }
        }
        if (filtered.isEmpty()) return "曲库中没有匹配「$keyword」的歌曲（共 ${tracks.size} 首）。"
        val sb = StringBuilder("找到 ${filtered.size} 首歌曲（展示前 40 首）：\n")
        filtered.take(40).forEach { t ->
            sb.append("- ").append(t.title).append(" [").append(t.sourceLabel).append("]\n")
        }
        return sb.toString().trim()
    }

    private fun controlMusic(action: String): JSONObject {
        return when (action.lowercase(Locale.getDefault())) {
            "pause", "暂停" -> toolTextResult(LocalMusicPlayer.pause(), false)
            "resume", "play", "继续", "播放" -> toolTextResult(LocalMusicPlayer.resume(), false)
            "stop", "停止", "关闭" -> toolTextResult(LocalMusicPlayer.stop(), false)
            "next", "下一首", "切歌" -> LocalMusicPlayer.next(context).fold(
                onSuccess = { toolTextResult(it, false) },
                onFailure = { toolTextResult(it.message ?: "切歌失败", true) }
            )
            "prev", "previous", "上一首" -> LocalMusicPlayer.previous(context).fold(
                onSuccess = { toolTextResult(it, false) },
                onFailure = { toolTextResult(it.message ?: "切换失败", true) }
            )
            else -> {
                val st = LocalMusicPlayer.stateFlow.value
                val cur = st.currentTrack?.let { "${it.title}（${it.sourceLabel}）" } ?: "无"
                toolTextResult("当前曲目：$cur，状态：${st.statusText}，曲库总数：${st.tracks.size}", false)
            }
        }
    }

    private fun listIrDevicesText(): String {
        val hasIr = IrTransmitter(context).hasIrEmitter()
        val devices = IrDeviceStore.loadDevices(context)
        if (devices.isEmpty()) {
            return if (hasIr) "当前还没有添加任何红外家电，请先在平板顶部点「遥控」试配并保存设备。"
            else "未检测到红外发射器，且未保存任何家电。"
        }
        val sb = StringBuilder("已保存的红外家电（共 ${devices.size} 个，红外可用=${hasIr}）：\n")
        devices.forEach { d ->
            sb.append("- ").append(d.name)
                .append(" [类型:").append(d.type)
                .append(" / 协议:").append(d.protocol)
                .append("]\n")
        }
        return sb.toString().trim()
    }

    private fun controlIrDevice(args: JSONObject): JSONObject {
        val query = args.optString("name").trim()
        val action = args.optString("action").trim().ifEmpty { "on" }
        val temp = if (args.has("temp") && !args.isNull("temp")) args.optInt("temp") else null
        val mode = args.optString("mode").takeIf { it.isNotBlank() }
        val fan = args.optString("fan").takeIf { it.isNotBlank() }

        val devices = IrDeviceStore.loadDevices(context)
        if (devices.isEmpty()) {
            return toolTextResult("还没有添加任何红外家电，请先在平板「遥控」页试配并起名保存。", true)
        }

        val qLow = query.lowercase(Locale.getDefault())
        val matched = devices.firstOrNull { it.name.equals(query, ignoreCase = true) }
            ?: devices.firstOrNull { it.name.lowercase(Locale.getDefault()).contains(qLow) || qLow.contains(it.name.lowercase(Locale.getDefault())) }
            ?: devices.firstOrNull { d ->
                (qLow.contains("空调") && d.type == "AC") ||
                    ((qLow.contains("电视") || qLow.contains("tv")) && d.type == "TV") ||
                    (qLow.contains("风扇") && d.type == "FAN")
            }

        if (matched == null) {
            val names = devices.joinToString("、") { it.name }
            return toolTextResult("没有找到名为「$query」的家电。已保存的家电有：$names", true)
        }

        return IrDeviceStore.executeAction(context, matched, action, temp, mode, fan).fold(
            onSuccess = { toolTextResult(it, false) },
            onFailure = { toolTextResult("控制「${matched.name}」失败：${it.message}", true) }
        )
    }

    private fun getLaunchableApps(): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val list = pm.queryIntentActivities(intent, 0)
        val seen = linkedMapOf<String, String>()
        for (ri in list) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            if (!seen.containsKey(pkg)) seen[pkg] = label
        }
        return seen.entries.map { it.value to it.key }.sortedBy { it.first.lowercase(Locale.getDefault()) }
    }

    private fun listInstalledAppsText(): String {
        val apps = getLaunchableApps()
        if (apps.isEmpty()) return "未检测到可启动的应用"
        val sb = StringBuilder("平板已安装应用（共 ${apps.size} 个）：\n")
        apps.take(40).forEach { (label, pkg) ->
            sb.append("- ").append(label).append(" (").append(pkg).append(")\n")
        }
        return sb.toString().trim()
    }

    private fun openApp(query: String): JSONObject {
        val pm = context.packageManager
        val normalized = query.lowercase(Locale.getDefault()).trim()
        var targetPkg: String? = null
        var targetLabel: String? = null

        if (normalized.contains(".") && pm.getLaunchIntentForPackage(query) != null) {
            targetPkg = query
        }
        if (targetPkg == null) {
            for ((alias, pkg) in APP_ALIASES) {
                if (normalized == alias || normalized.contains(alias) || alias.contains(normalized)) {
                    if (pm.getLaunchIntentForPackage(pkg) != null) {
                        targetPkg = pkg
                        targetLabel = alias
                        break
                    }
                }
            }
        }
        if (targetPkg == null) {
            val apps = getLaunchableApps()
            val matched = apps.firstOrNull { (label, pkg) ->
                label.equals(query, ignoreCase = true) || pkg.equals(query, ignoreCase = true)
            } ?: apps.firstOrNull { (label, pkg) ->
                label.lowercase(Locale.getDefault()).contains(normalized) ||
                    pkg.lowercase(Locale.getDefault()).contains(normalized)
            }
            if (matched != null) {
                targetLabel = matched.first
                targetPkg = matched.second
            }
        }
        if (targetPkg == null) {
            return toolTextResult("平板上没有找到与「$query」匹配的应用", true)
        }
        return try {
            val launchIntent = pm.getLaunchIntentForPackage(targetPkg)
                ?: return toolTextResult("无法获取「$query」($targetPkg) 的启动入口", true)
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launchIntent)
            val appName = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(targetPkg, 0)).toString()
            }.getOrDefault(targetLabel ?: targetPkg)
            Log.i(TAG, "Opened app: $appName ($targetPkg)")
            toolTextResult("已在平板上打开 $appName", false)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open $targetPkg", e)
            toolTextResult("打开「$query」失败: ${e.message}", true)
        }
    }

    private fun getDeviceStatusText(): String {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val vol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val volPct = vol * 100 / maxVol

        val hasIr = IrTransmitter(context).hasIrEmitter()
        val irCount = IrDeviceStore.loadDevices(context).size
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        return "时间: $now，电量: ${pct}%（${if (isCharging) "充电中" else "未充电"}），媒体音量: ${volPct}%，红外发射: ${if (hasIr) "可用" else "不可用"}（已存 ${irCount} 个家电）"
    }

    private fun toolTextResult(text: String, isError: Boolean): JSONObject {
        return JSONObject().apply {
            put("content", JSONArray().apply {
                put(JSONObject().apply {
                    put("type", "text")
                    put("text", text)
                })
            })
            put("isError", isError)
        }
    }

    private fun wrapResult(sessionId: String, id: Any, result: JSONObject): String {
        return JSONObject().apply {
            if (sessionId.isNotEmpty()) put("session_id", sessionId)
            put("type", "mcp")
            put("payload", JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", id)
                put("result", result)
            })
        }.toString()
    }

    private fun wrapError(sessionId: String, id: Any, code: Int, message: String): String {
        return JSONObject().apply {
            if (sessionId.isNotEmpty()) put("session_id", sessionId)
            put("type", "mcp")
            put("payload", JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", id)
                put("error", JSONObject().apply {
                    put("code", code)
                    put("message", message)
                })
            })
        }.toString()
    }
}
