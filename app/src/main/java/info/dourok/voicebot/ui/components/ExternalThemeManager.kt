package info.dourok.voicebot.ui.components

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.util.Log
import info.dourok.voicebot.ui.DeviceState
import org.json.JSONObject
import java.io.File

data class ExternalThemePack(
    val id: String,
    val label: String,
    val dir: File,
    val defaultThemeName: String,
    val emotions: List<String>,
    val scenes: List<String>,
    val emotionFiles: Map<String, File>,
    val sceneFiles: Map<String, File>,
    val loopFile: File? = null,
    val fallbackFile: File
) {
    fun resolveFile(
        emotion: String,
        deviceState: DeviceState,
        scene: String?,
        useLoop: Boolean = false
    ): File {
        if (scene != null) {
            sceneFiles[scene.lowercase()]?.let { return it }
        }
        val emo = emotion.lowercase()
        // 非 neutral 的具体情绪（疑惑/思考/开心/伤心/惊讶等）优先于通用的 speaking/listening 动画
        if (emo != "neutral") {
            emotionFiles[emo]?.let { return it }
        }
        if (deviceState == DeviceState.SPEAKING) {
            emotionFiles["speaking"]?.let { return it }
        }
        if (deviceState == DeviceState.LISTENING) {
            emotionFiles["listening"]?.let { return it }
        }
        if (useLoop && loopFile != null) {
            return loopFile
        }
        return emotionFiles["neutral"]
            ?: emotionFiles["happy"]
            ?: fallbackFile
    }
}

object ExternalThemeManager {
    private const val TAG = "ExternalThemeManager"
    private const val FOLDER_NAME = "XiaozhiThemes"
    private const val PREF_NAME = "app_prefs"
    private const val KEY_CUSTOM_DIR = "custom_theme_dir"

    fun getCustomThemeDir(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_DIR, null)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    fun setCustomThemeDir(context: Context, path: String?) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().apply {
            if (path.isNullOrBlank()) remove(KEY_CUSTOM_DIR) else putString(KEY_CUSTOM_DIR, path.trim())
            apply()
        }
    }

    /**
     * 将系统目录选择器（OpenDocumentTree）返回的 Uri 转为真实文件系统路径
     */
    fun resolveTreeUriToPath(treeUri: Uri): String? {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri) ?: return null
            val parts = docId.split(":", limit = 2)
            val vol = parts[0]
            val rel = if (parts.size > 1) parts[1].trimStart('/') else ""
            val base = if (vol.equals("primary", ignoreCase = true)) {
                Environment.getExternalStorageDirectory().absolutePath
            } else {
                "/storage/$vol"
            }
            if (rel.isEmpty()) base else "$base/$rel"
        }.getOrNull()
    }

    /**
     * 扫描用户自定义目录、内置存储与所有外置 SD 卡上的 XiaozhiThemes/<packId>/ 主题包
     * 支持放 theme.json 自定义显示名与默认配色；不放也能自动识别 <prefix>_*.webp
     */
    fun scanPacks(context: Context): List<ExternalThemePack> {
        val roots = linkedSetOf<File>()
        getCustomThemeDir(context)?.let { roots.add(File(it)) }
        roots.add(File(Environment.getExternalStorageDirectory(), FOLDER_NAME))

        // 扫描 /storage/<VOLUME>/XiaozhiThemes
        runCatching {
            val storageDir = File("/storage")
            storageDir.listFiles()?.forEach { vol ->
                val name = vol.name
                if (vol.isDirectory && name != "emulated" && name != "self" && name != "enc_emulated") {
                    roots.add(File(vol, FOLDER_NAME))
                }
            }
        }

        // 兜底：通过 getExternalFilesDirs 推导外置 SD 卡根目录
        runCatching {
            context.getExternalFilesDirs(null).forEach { dir ->
                val path = dir?.absolutePath ?: return@forEach
                val idx = path.indexOf("/Android/data/")
                if (idx > 0) {
                    roots.add(File(path.substring(0, idx), FOLDER_NAME))
                }
            }
        }

        val packs = linkedMapOf<String, ExternalThemePack>()
        for (root in roots) {
            if (!root.exists() || !root.isDirectory) continue
            val children = root.listFiles() ?: continue
            for (packDir in children.sortedBy { it.name }) {
                if (!packDir.isDirectory) continue
                val packId = packDir.name.lowercase()
                if (packs.containsKey(packId)) continue
                parsePack(packDir)?.let { pack ->
                    packs[packId] = pack
                    Log.i(
                        TAG,
                        "Loaded external theme pack '${pack.id}' (${pack.label}): " +
                            "${pack.emotions.size} emotions, ${pack.scenes.size} scenes from ${packDir.absolutePath}"
                    )
                }
            }
        }
        return packs.values.toList()
    }

    private fun parsePack(packDir: File): ExternalThemePack? {
        val webps = packDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("webp", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()
        if (webps.isEmpty()) return null

        val packId = packDir.name.lowercase()
        var label = packDir.name
        var defaultThemeName = "CYBER_CYAN"

        val manifest = File(packDir, "theme.json")
        if (manifest.exists() && manifest.isFile) {
            runCatching {
                val obj = JSONObject(manifest.readText())
                label = obj.optString("label", label).ifBlank { label }
                defaultThemeName = obj.optString("deskTheme", defaultThemeName).ifBlank { defaultThemeName }
            }
        }

        val emotionFiles = linkedMapOf<String, File>()
        val sceneFiles = linkedMapOf<String, File>()
        var loopFile: File? = null
        val prefix = "${packId}_"

        for (file in webps) {
            val stem = file.nameWithoutExtension.lowercase().replace('-', '_')
            val trimmed = if (stem.startsWith(prefix)) stem.removePrefix(prefix) else stem
            when {
                trimmed == "loop" -> loopFile = file
                trimmed.startsWith("scene_") -> {
                    val sceneKey = trimmed.removePrefix("scene_")
                    if (sceneKey.isNotBlank()) sceneFiles[sceneKey] = file
                }
                trimmed.isNotBlank() -> emotionFiles[trimmed] = file
            }
        }

        if (emotionFiles.isEmpty() && sceneFiles.isEmpty()) return null
        val fallback = emotionFiles["neutral"]
            ?: emotionFiles["happy"]
            ?: emotionFiles.values.firstOrNull()
            ?: sceneFiles.values.first()

        return ExternalThemePack(
            id = packId,
            label = label,
            dir = packDir,
            defaultThemeName = defaultThemeName,
            emotions = emotionFiles.keys.toList(),
            scenes = sceneFiles.keys.toList(),
            emotionFiles = emotionFiles,
            sceneFiles = sceneFiles,
            loopFile = loopFile,
            fallbackFile = fallback
        )
    }
}
