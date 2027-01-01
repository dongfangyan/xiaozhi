package info.dourok.voicebot.device

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

class XiaozhiDeviceAdminReceiver : DeviceAdminReceiver()

object DevicePowerController {
    private const val TAG = "DevicePowerController"

    /** 通知 UI 层是否保持常亮 / 是否进入极暗睡眠息屏态 */
    val screenSleepFlow = MutableStateFlow(false)
    /** 语音调节的临时屏幕亮度（0.05f..1.0f，null 表示跟随系统） */
    val brightnessOverrideFlow = MutableStateFlow<Float?>(null)

    fun adminComponent(context: Context): ComponentName =
        ComponentName(context, XiaozhiDeviceAdminReceiver::class.java)

    fun isAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        return runCatching { dpm.isAdminActive(adminComponent(context)) }.getOrDefault(false)
    }

    fun requestEnableAdmin(context: Context) {
        runCatching {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent(context))
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "开启后可直接对小智说“息屏/关屏/锁屏”瞬间熄灭屏幕省电")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure { Log.w(TAG, "Failed to request device admin", it) }
    }

    fun hasSuBinary(): Boolean {
        return listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su").any {
            File(it).exists()
        }
    }

    /**
     * 执行息屏 / 锁屏 / 亮屏 / 关机 / 重启
     */
    fun execute(context: Context, action: String, confirm: Boolean): Pair<String, Boolean> {
        val act = action.lowercase().trim()
        return when (act) {
            "screen_off", "lock", "sleep", "息屏", "关屏", "锁屏", "休眠" -> {
                screenSleepFlow.value = true
                if (isAdminActive(context)) {
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                    runCatching { dpm.lockNow() }.fold(
                        onSuccess = { "已为你锁屏息屏，按电源键可随时唤醒。" to false },
                        onFailure = { "锁屏失败：${it.message}，已切换为极暗省电模式并关闭常亮。" to false }
                    )
                } else {
                    "已关闭屏幕常亮并调到极暗省电模式。若想语音瞬间真锁屏息屏，可在系统设置 → 安全 → 设备管理应用中启用「小智AI」。" to false
                }
            }

            "wake", "screen_on", "亮屏", "取消息屏", "保持常亮" -> {
                screenSleepFlow.value = false
                "已恢复屏幕常亮模式。" to false
            }

            "shutdown", "power_off", "关机" -> {
                if (!confirm) {
                    "为防止误触发，真正关机后需要手动按电源键才能重新开机。请再说一次“确认关机”执行（或说“息屏”先关屏省电）。" to false
                } else if (hasSuBinary()) {
                    runSuCommand("svc power shutdown || reboot -p").fold(
                        onSuccess = { "正在关闭平板电源，晚安！" to false },
                        onFailure = { "关机指令执行失败（${it.message}）。已改为关闭常亮并进入极暗省电模式。" to true }
                    )
                } else {
                    screenSleepFlow.value = true
                    "当前系统未安装 su（Root 管理器），普通应用无权直接断电关机。我已先帮你关闭屏幕常亮并调到极暗省电模式；如需语音真关机，请先为平板安装 Magisk 授权。" to true
                }
            }

            "reboot", "restart", "重启" -> {
                if (!confirm) {
                    "重启平板会让小智暂时断开约 1 分钟。请说“确认重启”执行。" to false
                } else if (hasSuBinary()) {
                    runSuCommand("svc power reboot || reboot").fold(
                        onSuccess = { "正在重启平板，稍后见！" to false },
                        onFailure = { "重启指令执行失败：${it.message}" to true }
                    )
                } else {
                    "当前系统未安装 su（Root 管理器），普通应用无权直接重启平板。如需语音真重启，请先为平板安装 Magisk 授权。" to true
                }
            }

            else -> "不支持的电源指令：$action（支持 screen_off / lock / wake / shutdown / reboot）" to true
        }
    }

    private fun runSuCommand(cmd: String): Result<Unit> = runCatching {
        val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
        val code = proc.waitFor()
        if (code != 0) throw IllegalStateException("exit code=$code")
    }
}
