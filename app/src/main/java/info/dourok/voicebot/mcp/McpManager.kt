package info.dourok.voicebot.mcp

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.util.Log
import info.dourok.voicebot.device.DailyAlarmManager
import info.dourok.voicebot.device.DailyTaskManager
import info.dourok.voicebot.device.DevicePowerController
import info.dourok.voicebot.device.LocalMemoryManager
import info.dourok.voicebot.device.RoutineManager
import info.dourok.voicebot.device.TimerManager
import info.dourok.voicebot.ir.IrDeviceStore
import info.dourok.voicebot.ir.IrEncoders
import info.dourok.voicebot.ir.IrTransmitter
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.LiteracyState
import info.dourok.voicebot.ui.SceneAutoDetector
import info.dourok.voicebot.widget.XiaozhiWidgetProvider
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
                put("description", "【优先使用】扫描并列出三星 P601 平板外置 SD 卡音乐库（已存有 100+ 首 MP3/WAV 高品质本地歌曲）、内置音乐、夸克下载及已同步云盘歌曲。用户问“有什么歌/本地有哪些歌”或找歌时必须先调用本工具查询。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("keyword", JSONObject().apply {
                            put("type", "string")
                            put("description", "可选搜索关键词，例如：凤凰传奇、牵手、儿歌、周杰伦")
                        })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.music.play")
                put("description", "【优先使用】在三星 P601 平板上播放外置 SD 卡本地曲库（100+ 首 MP3/WAV 高品质歌曲）、内置音乐或夸克云盘歌曲。只要用户说“放歌/听歌/播放XX/来首XX/随便放一首”，务必先调用本工具去平板 SD 卡曲库查找并播放，不要直接说没歌或默认跳过本地曲库！支持歌名/歌手模糊匹配，或传 '随机'。")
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
                put("description", "主动切换小智桌搭（米苏/慕思/泡芙）的动画场景。只要用户提到听歌/放歌、学习/刷题、办公/加班、做饭/火锅、运动/跑步、旅行、睡觉/晚安、生日、新年、下雪/下雨/晴天，或者要求换场景，就主动调用本工具！支持：auto(恢复节日/天气/时间自动切换)、snow(下雪)、rain(下雨)、newyear(新年)、office(办公)、sunny(晴天)、study(学习)、birthday(生日)、night(夜晚)、sport(运动)、cooking(做饭)、travel(旅行)、music(听歌)。")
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
            put(JSONObject().apply {
                put("name", "self.device.power")
                put("description", "控制当前三星 P601 平板的电源与屏幕：screen_off/lock(息屏锁屏省电)、wake(恢复常亮)、shutdown(真关机，必须传 confirm=true 才执行；首次听到“关机”先询问确认或传 confirm=false)、reboot(重启，必须 confirm=true)。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("action", JSONObject().apply {
                            put("type", "string")
                            put("description", "screen_off / lock / wake / shutdown / reboot")
                        })
                        put("confirm", JSONObject().apply {
                            put("type", "boolean")
                            put("description", "shutdown/reboot 二次确认标志；仅在用户明确说“确认关机/确认重启”时传 true")
                        })
                    })
                    put("required", JSONArray().apply { put("action") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.device.set_media")
                put("description", "调节平板媒体音量和屏幕亮度，支持绝对百分比或相对增减。例如“声音大一点”“音量调到30%”“屏幕暗一点”“静音”。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("volume_percent", JSONObject().apply { put("type", "integer"); put("description", "目标音量 0-100，可选") })
                        put("volume_delta", JSONObject().apply { put("type", "integer"); put("description", "音量增减百分比（如 +15 / -15），可选") })
                        put("brightness_percent", JSONObject().apply { put("type", "integer"); put("description", "目标屏幕亮度 5-100，可选") })
                        put("brightness_delta", JSONObject().apply { put("type", "integer"); put("description", "亮度增减百分比（如 +20 / -20），可选") })
                        put("mute", JSONObject().apply { put("type", "boolean"); put("description", "是否静音，可选") })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.routine.run")
                put("description", "执行一句话联动场景模式：goodnight(晚安模式：停音乐+关空调+夜晚场景+调暗省电)、leave_home(出门模式：停音乐+关家电+锁屏)、study_mode(学习专注模式：切学习场景+25分钟番茄钟)、cooking_mode(做饭模式：切做饭场景+可选定时)、wake_up(早安模式：恢复常亮与自动场景)。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("routine", JSONObject().apply {
                            put("type", "string")
                            put("description", "goodnight / leave_home / study_mode / cooking_mode / wake_up")
                        })
                        put("timer_minutes", JSONObject().apply {
                            put("type", "integer")
                            put("description", "可选倒计时分钟数（如做饭 15 分钟、学习 25 分钟）")
                        })
                    })
                    put("required", JSONArray().apply { put("routine") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.timer.set")
                put("description", "设置倒计时 / 番茄钟 / 提醒（如做饭定时、宝宝午睡提醒、学习25分钟番茄钟），到点响铃并自动切对应场景。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("minutes", JSONObject().apply { put("type", "integer"); put("description", "倒计时分钟数，可选") })
                        put("seconds", JSONObject().apply { put("type", "integer"); put("description", "倒计时秒数，可选") })
                        put("label", JSONObject().apply { put("type", "string"); put("description", "提醒名称，如：做饭、番茄钟、午睡") })
                        put("scene", JSONObject().apply { put("type", "string"); put("description", "可选联动场景：cooking/study/night/sport") })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.timer.control")
                put("description", "查询或取消当前倒计时：status / cancel。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("action", JSONObject().apply { put("type", "string"); put("description", "status / cancel") })
                    })
                    put("required", JSONArray().apply { put("action") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.literacy.open")
                put("description", "打开或关闭平板上的 1-3 岁宝宝识字大卡片模式（带拼音、Emoji、儿歌口诀和温柔慢速朗读）。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("open", JSONObject().apply { put("type", "boolean"); put("description", "true 打开，false 关闭") })
                        put("category", JSONObject().apply { put("type", "string"); put("description", "可选分类：全部/家人/身体/自然/动物/水果/数字") })
                    })
                    put("required", JSONArray().apply { put("open") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.tasks.list")
                put("description", "列出平板上的今日每日任务清单、已完成进度（如 2/5）、连续打卡天数和下一个待办任务。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject())
                })
            })
            put(JSONObject().apply {
                put("name", "self.tasks.add")
                put("description", "新增一条今日每日任务（并同步刷新桌面小组件进度）。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("name", JSONObject().apply { put("type", "string"); put("description", "任务名称，例如：背单词 30 个") })
                        put("minutes", JSONObject().apply { put("type", "integer"); put("description", "预计专注分钟数，默认 20") })
                        put("category", JSONObject().apply { put("type", "string"); put("description", "分类：学习/健康/生活/工作，默认 生活") })
                        put("repeat_daily", JSONObject().apply { put("type", "boolean"); put("description", "是否每日重复，默认 true") })
                    })
                    put("required", JSONArray().apply { put("name") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.tasks.done")
                put("description", "将某条今日每日任务打勾完成或取消完成。会模糊匹配任务名并同步刷新桌面小组件，全部完成时自动庆祝。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("name", JSONObject().apply { put("type", "string"); put("description", "任务名称或关键词，例如：背单词、行测") })
                        put("done", JSONObject().apply { put("type", "boolean"); put("description", "true 完成，false 取消完成，默认 true") })
                    })
                    put("required", JSONArray().apply { put("name") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.tasks.start")
                put("description", "开始执行某条每日任务的专注倒计时（到点自动打勾并刷新小组件）。不传 name 时自动开始下一个未完成任务。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("name", JSONObject().apply { put("type", "string"); put("description", "可选任务名称关键词，留空则开始下一个未完成任务") })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.memory.add")
                put("description", "记录一条本地记忆（存在平板 SD 卡本地，不上传云端），例如用户说“记一下今天想早睡”或“帮我记一下背完单词了”。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("note", JSONObject().apply { put("type", "string"); put("description", "要记住的一句话内容") })
                    })
                    put("required", JSONArray().apply { put("note") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.memory.list")
                put("description", "列出平板本地存储的最近几条本地记忆（含日期、任务完成数、听歌、识字与第一人称小结）。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("days", JSONObject().apply { put("type", "integer"); put("description", "返回最近几天，默认 3") })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.memory.search")
                put("description", "按日期或关键词查询本地记忆，例如“昨天干了什么”、“识字”、“听歌”或“早睡”。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("query", JSONObject().apply { put("type", "string"); put("description", "关键词，如 昨天、今天、歌名、早睡") })
                    })
                })
            })
            put(JSONObject().apply {
                put("name", "self.alarm.list")
                put("description", "列出平板上已设置的所有定点闹钟和固定日程提醒（如 07:30 起床、18:00 接娃、21:30 刷牙早睡）。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject())
                })
            })
            put(JSONObject().apply {
                put("name", "self.alarm.add")
                put("description", "新增一个定点闹钟/固定日程提醒，到点会自动亮屏、角色语音播报并切换对应场景。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("hour", JSONObject().apply { put("type", "integer"); put("description", "小时（0-23）") })
                        put("minute", JSONObject().apply { put("type", "integer"); put("description", "分钟（0-59）") })
                        put("label", JSONObject().apply { put("type", "string"); put("description", "提醒内容，如 起床、接娃、刷牙早睡") })
                        put("repeat", JSONObject().apply { put("type", "string"); put("description", "daily 每天 / weekday 工作日 / once 一次，默认 daily") })
                    })
                    put("required", JSONArray().apply { put("hour"); put("minute"); put("label") })
                })
            })
            put(JSONObject().apply {
                put("name", "self.alarm.delete")
                put("description", "删除或关闭某个定点闹钟。")
                put("inputSchema", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("query", JSONObject().apply { put("type", "string"); put("description", "闹钟名称或时间，如 起床、07:30") })
                    })
                    put("required", JSONArray().apply { put("query") })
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
            "self.device.power" -> {
                val act = args.optString("action").trim()
                val confirm = args.optBoolean("confirm", false)
                val (msg, isErr) = DevicePowerController.execute(context, act, confirm)
                toolTextResult(msg, isErr)
            }
            "self.device.set_media" -> setDeviceMedia(args)
            "self.routine.run" -> {
                val routine = args.optString("routine").trim()
                val mins = if (args.has("timer_minutes") && !args.isNull("timer_minutes")) args.optInt("timer_minutes") else null
                val (msg, isErr) = RoutineManager.runRoutine(context, routine, mins)
                toolTextResult(msg, isErr)
            }
            "self.timer.set" -> {
                val mins = if (args.has("minutes") && !args.isNull("minutes")) args.optInt("minutes") else 0
                val secs = if (args.has("seconds") && !args.isNull("seconds")) args.optInt("seconds") else 0
                val total = mins * 60 + secs
                if (total <= 0) toolTextResult("请提供有效的倒计时分钟数或秒数", true)
                else {
                    val label = args.optString("label").ifBlank { "倒计时" }
                    val scene = args.optString("scene").takeIf { it.isNotBlank() }
                    toolTextResult(TimerManager.startTimer(context, total, label, scene), false)
                }
            }
            "self.timer.control" -> {
                val act = args.optString("action").lowercase().trim()
                val msg = if (act == "cancel" || act == "stop" || act == "取消") TimerManager.cancel() else TimerManager.statusText()
                toolTextResult(msg, false)
            }
            "self.literacy.open" -> {
                val open = args.optBoolean("open", true)
                val cat = args.optString("category").takeIf { it.isNotBlank() }
                if (cat != null) LiteracyState.selectedCategoryFlow.value = cat
                LiteracyState.openFlow.value = open
                toolTextResult(if (open) "已打开宝宝识字大卡片${cat?.let { "（分类：$it）" } ?: ""}" else "已关闭宝宝识字大卡片", false)
            }
            "self.tasks.list" -> {
                DailyTaskManager.ensureLoaded(context)
                val snap = DailyTaskManager.snapshot(context)
                val today = DailyTaskManager.today()
                val text = if (snap.tasks.isEmpty()) {
                    "今天还没有设置每日任务。"
                } else {
                    val lines = snap.tasks.joinToString("\n") { t ->
                        val mark = if (t.isDoneToday(today)) "[已完成]" else "[未完成]"
                        "- $mark ${t.name}（${t.category}，${t.minutes}分钟）"
                    }
                    val streak = if (snap.streakDays > 0) "，已连续打卡 ${snap.streakDays} 天" else ""
                    val next = snap.nextTask?.let { "\n下一个待办：${it.name}" } ?: "\n今日任务已全部完成！"
                    "今日任务进度 ${snap.doneCount}/${snap.totalCount}$streak：\n$lines$next"
                }
                toolTextResult(text, false)
            }
            "self.tasks.add" -> {
                val name = args.optString("name").trim()
                if (name.isEmpty()) {
                    toolTextResult("请提供任务名称", true)
                } else {
                    val minutes = if (args.has("minutes") && !args.isNull("minutes")) args.optInt("minutes", 20) else 20
                    val category = args.optString("category", "生活").ifBlank { "生活" }
                    val repeatDaily = args.optBoolean("repeat_daily", true)
                    val task = DailyTaskManager.addTask(context, name, category, minutes, repeatDaily)
                    if (task != null) {
                        XiaozhiWidgetProvider.refreshAll(context)
                        toolTextResult("已添加每日任务「${task.name}」（${task.category}，${task.minutes}分钟）", false)
                    } else {
                        toolTextResult("添加任务失败", true)
                    }
                }
            }
            "self.tasks.done" -> {
                val query = args.optString("name").trim()
                val done = args.optBoolean("done", true)
                val task = DailyTaskManager.findTaskByQuery(context, query)
                if (task == null) {
                    toolTextResult("没有找到匹配「$query」的任务", true)
                } else {
                    val allDone = DailyTaskManager.setDone(context, task.id, done)
                    XiaozhiWidgetProvider.refreshAll(context)
                    if (done && allDone) SceneAutoDetector.setMcpScene("newyear", "今日任务全部完成")
                    val extra = if (done && allDone) "，恭喜你今日任务全部完成！" else ""
                    toolTextResult("已将「${task.name}」标记为${if (done) "已完成" else "未完成"}$extra", false)
                }
            }
            "self.tasks.start" -> {
                val query = args.optString("name").trim()
                DailyTaskManager.ensureLoaded(context)
                val task = if (query.isNotEmpty()) {
                    DailyTaskManager.findTaskByQuery(context, query)
                } else {
                    DailyTaskManager.snapshot(context).nextTask
                }
                if (task == null) {
                    val msg = if (query.isNotEmpty()) "没有找到匹配「$query」的任务" else "今天没有未完成的待办任务啦！"
                    toolTextResult(msg, query.isNotEmpty())
                } else {
                    DailyTaskManager.runningTaskIdFlow.value = task.id
                    val msg = TimerManager.startTimer(context, task.minutes * 60, task.name)
                    XiaozhiWidgetProvider.refreshAll(context)
                    toolTextResult("已开始任务「${task.name}」：$msg（到点会自动帮你打勾）", false)
                }
            }
            "self.memory.add" -> {
                val note = args.optString("note").trim()
                val entry = LocalMemoryManager.addManualNote(context, note)
                if (entry == null) toolTextResult("请提供要记住的内容", true)
                else toolTextResult("已保存到平板本地记忆（${entry.date}）：$note", false)
            }
            "self.memory.list" -> {
                LocalMemoryManager.ensureLoaded(context)
                val days = args.optInt("days", 3).coerceIn(1, 30)
                val list = LocalMemoryManager.entriesFlow.value.take(days)
                if (list.isEmpty()) {
                    toolTextResult("本地记忆里还没有记录。", false)
                } else {
                    val text = list.joinToString("\n") { e ->
                        "- ${e.date}（${e.role}，任务 ${e.tasksDone}/${e.tasksTotal}）：${e.summary}"
                    }
                    toolTextResult(text, false)
                }
            }
            "self.memory.search" -> {
                val query = args.optString("query").trim()
                val hits = LocalMemoryManager.findByQuery(context, query)
                if (hits.isEmpty()) {
                    toolTextResult("没有找到和「$query」相关的本地记忆。", false)
                } else {
                    val tasksOnly = LocalMemoryManager.tasksOnlyFlow.value
                    val text = hits.joinToString("\n") { e ->
                        LocalMemoryManager.formatForSpeech(e, tasksOnly)
                    }
                    toolTextResult(text, false)
                }
            }
            "self.alarm.list" -> {
                DailyAlarmManager.ensureLoaded(context)
                val list = DailyAlarmManager.alarmsFlow.value
                val text = if (list.isEmpty()) {
                    "当前还没有设置定点闹钟。"
                } else {
                    list.joinToString("\n") { a ->
                        "- ${a.formattedTime()} ${a.label}（${a.repeatLabel()}，${if (a.enabled) "已开启" else "已关闭"}）"
                    }
                }
                toolTextResult(text, false)
            }
            "self.alarm.add" -> {
                val h = args.optInt("hour", 8).coerceIn(0, 23)
                val m = args.optInt("minute", 0).coerceIn(0, 59)
                val label = args.optString("label").trim().ifBlank { "日程提醒" }
                val repeat = args.optString("repeat", "daily").ifBlank { "daily" }
                val alarm = DailyAlarmManager.addAlarm(context, h, m, label, repeat)
                toolTextResult("已添加定点闹钟：${alarm.formattedTime()} ${alarm.label}（${alarm.repeatLabel()}）", false)
            }
            "self.alarm.delete" -> {
                val q = args.optString("query").trim()
                val found = DailyAlarmManager.findByQuery(context, q)
                if (found == null) {
                    toolTextResult("没有找到匹配「$q」的闹钟。", true)
                } else {
                    DailyAlarmManager.deleteAlarm(context, found.id)
                    toolTextResult("已删除闹钟：${found.formattedTime()} ${found.label}", false)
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

    private fun setDeviceMedia(args: JSONObject): JSONObject {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val changes = mutableListOf<String>()

        if (args.has("mute") && !args.isNull("mute") && args.optBoolean("mute")) {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            changes.add("已静音")
        } else if (args.has("volume_percent") && !args.isNull("volume_percent")) {
            val pct = args.optInt("volume_percent").coerceIn(0, 100)
            val target = Math.round(maxVol * pct / 100f)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            changes.add("音量调到 ${pct}%")
        } else if (args.has("volume_delta") && !args.isNull("volume_delta")) {
            val curPct = Math.round(curVol * 100f / maxVol)
            val nextPct = (curPct + args.optInt("volume_delta")).coerceIn(0, 100)
            val target = Math.round(maxVol * nextPct / 100f)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            changes.add("音量调到 ${nextPct}%")
        }

        val curBrightPct = Math.round((DevicePowerController.brightnessOverrideFlow.value ?: 0.5f) * 100f)
        if (args.has("brightness_percent") && !args.isNull("brightness_percent")) {
            val pct = args.optInt("brightness_percent").coerceIn(5, 100)
            DevicePowerController.screenSleepFlow.value = false
            DevicePowerController.brightnessOverrideFlow.value = pct / 100f
            changes.add("屏幕亮度调到 ${pct}%")
        } else if (args.has("brightness_delta") && !args.isNull("brightness_delta")) {
            val nextPct = (curBrightPct + args.optInt("brightness_delta")).coerceIn(5, 100)
            DevicePowerController.screenSleepFlow.value = false
            DevicePowerController.brightnessOverrideFlow.value = nextPct / 100f
            changes.add("屏幕亮度调到 ${nextPct}%")
        }

        return if (changes.isEmpty()) toolTextResult("未提供音量或亮度参数", true)
        else toolTextResult(changes.joinToString("，"), false)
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
