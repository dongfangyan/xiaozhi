package info.dourok.voicebot.music

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

data class QuarkEntry(
    val fid: String,
    val fileName: String,
    val isDir: Boolean,
    val size: Long
)

/**
 * 夸克云盘（pan.quark.cn）轻量直连客户端
 * 注意：绝不在日志中打印用户的 Cookie
 */
object QuarkDriveClient {
    private const val TAG = "QuarkDrive"
    private const val PREF_NAME = "app_prefs"
    private const val KEY_COOKIE = "quark_cookie"
    private const val KEY_DIR_FID = "quark_dir_fid"
    private const val KEY_DIR_NAME = "quark_dir_name"
    private const val KEY_CACHED_TRACKS = "quark_cached_tracks"

    private const val REFERER = "https://pan.quark.cn/"
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private val AUDIO_EXTS = setOf("mp3", "m4a", "flac", "wav", "ogg", "aac")

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getSavedCookie(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COOKIE, "") ?: ""

    fun saveCookie(context: Context, cookie: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_COOKIE, cookie.trim())
        }
    }

    fun getSavedDir(context: Context): Pair<String, String> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return (sp.getString(KEY_DIR_FID, "0") ?: "0") to (sp.getString(KEY_DIR_NAME, "根目录") ?: "根目录")
    }

    fun saveDir(context: Context, fid: String, name: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_DIR_FID, fid)
            putString(KEY_DIR_NAME, name)
        }
    }

    fun loadCachedTracks(context: Context): List<MusicTrack> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_TRACKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val fid = obj.optString("fid")
                val title = obj.optString("title")
                val ext = obj.optString("ext", "mp3")
                if (fid.isBlank() || title.isBlank()) return@mapNotNull null
                MusicTrack(
                    id = "quark_$fid",
                    title = title,
                    artist = "夸克云盘",
                    pathOrUrl = fid,
                    sourceLabel = "夸克云盘",
                    isRemote = true,
                    isQuarkFid = true,
                    fileExt = ext
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCachedTracks(context: Context, tracks: List<MusicTrack>) {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(JSONObject().apply {
                put("fid", t.pathOrUrl)
                put("title", t.title)
                put("ext", t.fileExt)
            })
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_CACHED_TRACKS, arr.toString())
        }
    }

    fun listFolder(cookie: String, dirFid: String = "0"): Result<List<QuarkEntry>> = runCatching {
        val cleanCookie = cookie.trim()
        if (cleanCookie.isEmpty()) throw IllegalArgumentException("请先填写并保存夸克网盘 Cookie")
        val url = "https://drive-pc.quark.cn/1/clouddrive/file/sort" +
            "?pr=ucpro&fr=pc&pdir_fid=$dirFid&_page=1&_size=100&_fetch_total=1&_sort=file_type:asc,updated_at:desc"
        val req = Request.Builder()
            .url(url)
            .header("Cookie", cleanCookie)
            .header("Referer", REFERER)
            .header("User-Agent", UA)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("请求失败 (${resp.code})，请确认 Cookie 是否有效")
            }
            val json = JSONObject(bodyStr)
            val status = json.optInt("status", resp.code)
            val code = json.optInt("code", 0)
            if (status != 200 || code != 0) {
                val msg = json.optString("message", "Cookie 已失效或无权限")
                throw IllegalStateException("夸克返回异常: $msg")
            }
            val listArr = json.optJSONObject("data")?.optJSONArray("list") ?: JSONArray()
            val entries = mutableListOf<QuarkEntry>()
            for (i in 0 until listArr.length()) {
                val item = listArr.optJSONObject(i) ?: continue
                val fid = item.optString("fid")
                val fileName = item.optString("file_name")
                val isDir = item.optBoolean("dir", false) || item.optInt("file_type", -1) == 0
                val size = item.optLong("size", 0L)
                if (fid.isNotBlank() && fileName.isNotBlank()) {
                    entries.add(QuarkEntry(fid = fid, fileName = fileName, isDir = isDir, size = size))
                }
            }
            entries
        }
    }

    fun syncAudioFromFolder(
        context: Context,
        cookie: String,
        dirFid: String,
        dirName: String,
        maxDepth: Int = 2
    ): Result<List<MusicTrack>> = runCatching {
        val result = mutableListOf<MusicTrack>()
        val visited = mutableSetOf<String>()

        fun walk(fid: String, depth: Int) {
            if (!visited.add(fid) || depth > maxDepth || result.size >= 200) return
            val entries = listFolder(cookie, fid).getOrThrow()
            for (e in entries) {
                if (e.isDir) {
                    if (depth < maxDepth) walk(e.fid, depth + 1)
                } else {
                    val ext = e.fileName.substringAfterLast('.', "").lowercase(Locale.getDefault())
                    if (ext in AUDIO_EXTS) {
                        val title = e.fileName.substringBeforeLast('.').ifBlank { e.fileName }
                        result.add(
                            MusicTrack(
                                id = "quark_${e.fid}",
                                title = title,
                                artist = "夸克云盘",
                                pathOrUrl = e.fid,
                                sourceLabel = "夸克云盘",
                                isRemote = true,
                                isQuarkFid = true,
                                fileExt = ext
                            )
                        )
                    }
                }
            }
        }

        walk(dirFid, 0)
        saveDir(context, dirFid, dirName)
        saveCachedTracks(context, result)
        Log.i(TAG, "Synced ${result.size} audio tracks from Quark folder=$dirName")
        result
    }

    /**
     * 获取直链并用带 Cookie/Referer 的 OkHttp 流式下载到单一复用缓存文件
     * 避开 Android 10 MediaPlayer 对夸克 CDN 请求头与跳转的兼容问题
     */
    fun downloadTrackToTempFile(
        context: Context,
        cookie: String,
        fid: String,
        ext: String = "mp3"
    ): Result<File> = runCatching {
        val cleanCookie = cookie.trim()
        if (cleanCookie.isEmpty()) throw IllegalStateException("未配置夸克云盘 Cookie")

        val apiUrl = "https://drive-pc.quark.cn/1/clouddrive/file/download?pr=ucpro&fr=pc"
        val payload = JSONObject().apply {
            put("fids", JSONArray().apply { put(fid) })
        }.toString()

        val req = Request.Builder()
            .url(apiUrl)
            .header("Cookie", cleanCookie)
            .header("Referer", REFERER)
            .header("User-Agent", UA)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        var downloadUrl = ""
        var mergedCookie = cleanCookie
        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("获取下载链接失败 (${resp.code})")
            }
            val extraCookies = resp.headers("Set-Cookie")
                .mapNotNull { it.substringBefore(';').trim().takeIf { kv -> kv.contains('=') } }
            if (extraCookies.isNotEmpty()) {
                mergedCookie = "$cleanCookie; ${extraCookies.joinToString("; ")}"
            }
            val json = JSONObject(bodyStr)
            val status = json.optInt("status", resp.code)
            val code = json.optInt("code", 0)
            if (status != 200 || code != 0) {
                throw IllegalStateException("夸克接口返回错误: ${json.optString("message", "请重新更新 Cookie")}")
            }
            val dataArr = json.optJSONArray("data")
            downloadUrl = dataArr?.optJSONObject(0)?.optString("download_url").orEmpty()
        }

        if (downloadUrl.isBlank()) {
            throw IllegalStateException("未能获取到夸克歌曲直链，请确认文件存在且 Cookie 有效")
        }

        val safeExt = ext.lowercase(Locale.getDefault()).takeIf { it in AUDIO_EXTS } ?: "mp3"
        val tmpFile = File(context.cacheDir, "quark_now_playing.$safeExt")
        val dlReq = Request.Builder()
            .url(downloadUrl)
            .header("Cookie", mergedCookie)
            .header("Referer", REFERER)
            .header("User-Agent", UA)
            .get()
            .build()

        client.newCall(dlReq).execute().use { dlResp ->
            if (!dlResp.isSuccessful) {
                throw IllegalStateException("拉取云盘音频失败 (${dlResp.code})")
            }
            val body = dlResp.body ?: throw IllegalStateException("云盘音频响应为空")
            tmpFile.outputStream().use { out ->
                body.byteStream().use { input ->
                    input.copyTo(out, bufferSize = 32 * 1024)
                }
            }
        }
        Log.i(TAG, "Downloaded Quark audio fid=$fid size=${tmpFile.length()}")
        tmpFile
    }
}
