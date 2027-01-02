package info.dourok.voicebot.music

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.edit
import info.dourok.voicebot.device.LocalMemoryManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val pathOrUrl: String,
    val sourceLabel: String,
    val isRemote: Boolean = false,
    val isQuarkFid: Boolean = false,
    val fileExt: String = "mp3"
)

data class PlaybackState(
    val tracks: List<MusicTrack> = emptyList(),
    val currentTrack: MusicTrack? = null,
    val isPlaying: Boolean = false,
    val statusText: String = "未在播放"
)

/**
 * 统一音乐库与播放器（本地音乐 + 夸克下载目录 + 夸克云盘直连 + 自定义在线直链）
 */
object LocalMusicPlayer {
    private const val TAG = "LocalMusicPlayer"
    private const val PREF_NAME = "app_prefs"
    private const val KEY_CUSTOM_URLS = "custom_music_tracks"
    private const val MIN_AUDIO_BYTES = 30 * 1024L
    private val AUDIO_EXTS = setOf("mp3", "m4a", "flac", "wav", "ogg", "aac")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaPlayer: MediaPlayer? = null
    private var loadJob: Job? = null
    private var isDucked = false

    private val _stateFlow = MutableStateFlow(PlaybackState())
    val stateFlow: StateFlow<PlaybackState> = _stateFlow

    fun scanTracks(context: Context): List<MusicTrack> {
        val result = mutableListOf<MusicTrack>()
        val seenPaths = mutableSetOf<String>()

        // 1. 夸克云盘已同步曲库
        QuarkDriveClient.loadCachedTracks(context).forEach { t ->
            if (seenPaths.add("quark:${t.pathOrUrl}")) result.add(t)
        }

        // 2. 自定义在线 / AList 直链
        loadCustomUrlTracks(context).forEach { t ->
            if (seenPaths.add("url:${t.pathOrUrl}")) result.add(t)
        }

        // 3. 夸克 App 本地下载目录
        val quarkDirs = listOf(
            "/sdcard/Quark/Download",
            "/sdcard/Quark/CloudDrive",
            "/sdcard/Quark/Downloads",
            "/sdcard/Android/data/com.quark.browser/files/Download",
            "/sdcard/Android/data/com.quark.browser/files/Quark/Download"
        )
        quarkDirs.forEach { dir ->
            scanDirRecursive(File(dir), "夸克下载", 0, 3, result, seenPaths)
        }

        // 4. 常见本地音乐目录
        scanDirRecursive(File("/sdcard/Music"), "本地音乐", 0, 3, result, seenPaths)
        scanDirRecursive(File("/sdcard/Download"), "下载目录", 0, 3, result, seenPaths)

        // 4.5 外置 SD 卡音乐目录（自动遍历 /storage/<卷ID>/，确保未入 MediaStore 的 MP3/WAV 也能立即找到）
        runCatching {
            val storageRoot = File("/storage")
            storageRoot.listFiles()?.forEach { vol ->
                if (!vol.isDirectory) return@forEach
                val n = vol.name.lowercase(Locale.getDefault())
                if (n == "emulated" || n == "self" || n.startsWith(".")) return@forEach
                listOf("Music", "Download", "Downloads", "Quark/Download", "夸克下载").forEach { sub ->
                    val dir = File(vol, sub)
                    if (dir.exists() && dir.isDirectory) {
                        scanDirRecursive(dir, "SD卡音乐", 0, 3, result, seenPaths)
                    }
                }
            }
        }.onFailure {
            Log.w(TAG, "External SD scan failed: ${it.message}")
        }

        // 5. MediaStore 补充扫描（按路径去重）
        runCatching {
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.IS_MUSIC
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val isMusicIdx = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                while (cursor.moveToNext()) {
                    val path = if (dataIdx >= 0) cursor.getString(dataIdx) ?: continue else continue
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val isMusic = if (isMusicIdx >= 0) cursor.getInt(isMusicIdx) != 0 else true
                    if (!isMusic || size < MIN_AUDIO_BYTES) continue
                    val lower = path.lowercase(Locale.getDefault())
                    if (lower.contains("/notifications/") || lower.contains("/ringtones/") || lower.contains("/alarms/")) continue
                    if (!seenPaths.add(path)) continue
                    val f = File(path)
                    if (!f.exists() || !f.isFile) continue
                    val ext = f.extension.lowercase(Locale.getDefault())
                    if (ext !in AUDIO_EXTS) continue
                    val rawTitle = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty() else ""
                    val title = rawTitle.ifBlank { f.nameWithoutExtension }
                    val rawArtist = if (artistIdx >= 0) cursor.getString(artistIdx).orEmpty() else ""
                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "本地音频" else rawArtist
                    val source = if (lower.contains("quark")) "夸克下载" else "系统媒体库"
                    result.add(
                        MusicTrack(
                            id = "local_${path.hashCode()}",
                            title = title,
                            artist = artist,
                            pathOrUrl = path,
                            sourceLabel = source,
                            isRemote = false,
                            fileExt = ext
                        )
                    )
                }
            }
        }.onFailure {
            Log.w(TAG, "MediaStore query failed: ${it.message}")
        }

        _stateFlow.value = _stateFlow.value.copy(tracks = result)
        Log.i(TAG, "Scanned total ${result.size} tracks")
        return result
    }

    private fun scanDirRecursive(
        dir: File,
        sourceLabel: String,
        depth: Int,
        maxDepth: Int,
        out: MutableList<MusicTrack>,
        seenPaths: MutableSet<String>
    ) {
        if (depth > maxDepth || !dir.exists() || !dir.isDirectory) return
        val files = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (f in files) {
            if (f.isDirectory) {
                if (!f.name.startsWith(".")) {
                    scanDirRecursive(f, sourceLabel, depth + 1, maxDepth, out, seenPaths)
                }
            } else if (f.isFile && f.length() >= MIN_AUDIO_BYTES) {
                val ext = f.extension.lowercase(Locale.getDefault())
                if (ext in AUDIO_EXTS && seenPaths.add(f.absolutePath)) {
                    out.add(
                        MusicTrack(
                            id = "file_${f.absolutePath.hashCode()}",
                            title = f.nameWithoutExtension,
                            artist = sourceLabel,
                            pathOrUrl = f.absolutePath,
                            sourceLabel = sourceLabel,
                            isRemote = false,
                            fileExt = ext
                        )
                    )
                }
            }
        }
    }

    fun loadCustomUrlTracks(context: Context): List<MusicTrack> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_URLS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id", UUID.randomUUID().toString())
                val title = obj.optString("title")
                val url = obj.optString("url")
                if (title.isBlank() || url.isBlank()) return@mapNotNull null
                MusicTrack(
                    id = id,
                    title = title,
                    artist = "在线直链",
                    pathOrUrl = url,
                    sourceLabel = "在线直链",
                    isRemote = true
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addCustomUrlTrack(context: Context, title: String, url: String) {
        val list = loadCustomUrlTracks(context).toMutableList()
        val cleanUrl = url.trim()
        val cleanTitle = title.trim().ifBlank { cleanUrl.substringAfterLast('/').substringBefore('?') }
        list.add(
            MusicTrack(
                id = "url_${UUID.randomUUID()}",
                title = cleanTitle,
                artist = "在线直链",
                pathOrUrl = cleanUrl,
                sourceLabel = "在线直链",
                isRemote = true
            )
        )
        saveCustomUrlTracks(context, list)
        scanTracks(context)
    }

    fun removeCustomUrlTrack(context: Context, id: String) {
        val next = loadCustomUrlTracks(context).filterNot { it.id == id }
        saveCustomUrlTracks(context, next)
        scanTracks(context)
    }

    private fun saveCustomUrlTracks(context: Context, list: List<MusicTrack>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("url", t.pathOrUrl)
            })
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_CUSTOM_URLS, arr.toString())
        }
    }

    fun playTrack(context: Context, track: MusicTrack): Result<String> {
        val appCtx = context.applicationContext
        loadJob?.cancel()
        releasePlayer()

        if (track.isQuarkFid) {
            val cookie = QuarkDriveClient.getSavedCookie(appCtx)
            if (cookie.isBlank()) {
                val msg = "未配置夸克云盘 Cookie，请先在「音乐」页填写并保存"
                _stateFlow.value = _stateFlow.value.copy(currentTrack = track, isPlaying = false, statusText = msg)
                return Result.failure(IllegalStateException(msg))
            }
            _stateFlow.value = _stateFlow.value.copy(
                currentTrack = track,
                isPlaying = false,
                statusText = "正在从夸克云盘加载「${track.title}」..."
            )
            loadJob = scope.launch {
                QuarkDriveClient.downloadTrackToTempFile(appCtx, cookie, track.pathOrUrl, track.fileExt).fold(
                    onSuccess = { tmpFile ->
                        startMediaPlayer(appCtx, track, tmpFile.absolutePath, isHttpUrl = false)
                    },
                    onFailure = { e ->
                        Log.e(TAG, "Quark load failed", e)
                        _stateFlow.value = _stateFlow.value.copy(
                            isPlaying = false,
                            statusText = "云盘加载失败：${e.message}"
                        )
                    }
                )
            }
            return Result.success("正在从夸克云盘加载并播放「${track.title}」")
        }

        val isHttp = track.pathOrUrl.startsWith("http://", true) || track.pathOrUrl.startsWith("https://", true)
        return startMediaPlayer(appCtx, track, track.pathOrUrl, isHttpUrl = isHttp)
    }

    @Synchronized
    private fun startMediaPlayer(
        appCtx: Context,
        track: MusicTrack,
        dataSource: String,
        isHttpUrl: Boolean
    ): Result<String> = runCatching {
        releasePlayer()
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(dataSource)
            setOnCompletionListener {
                next(appCtx)
            }
            setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                _stateFlow.value = _stateFlow.value.copy(
                    isPlaying = false,
                    statusText = "播放出错 ($what/$extra)"
                )
                true
            }
        }
        val vol = if (isDucked) 0.18f else 1.0f
        mp.setVolume(vol, vol)
        mediaPlayer = mp

        if (isHttpUrl) {
            _stateFlow.value = _stateFlow.value.copy(
                currentTrack = track,
                isPlaying = false,
                statusText = "正在缓冲「${track.title}」..."
            )
            mp.setOnPreparedListener {
                it.start()
                LocalMemoryManager.recordTrackPlayed(appCtx, track.title)
                _stateFlow.value = _stateFlow.value.copy(
                    currentTrack = track,
                    isPlaying = true,
                    statusText = "正在播放 · ${track.sourceLabel}"
                )
            }
            mp.prepareAsync()
            "正在缓冲并播放「${track.title}」"
        } else {
            mp.prepare()
            mp.start()
            LocalMemoryManager.recordTrackPlayed(appCtx, track.title)
            _stateFlow.value = _stateFlow.value.copy(
                currentTrack = track,
                isPlaying = true,
                statusText = "正在播放 · ${track.sourceLabel}"
            )
            "正在播放「${track.title}」（${track.sourceLabel}）"
        }
    }.onFailure { e ->
        Log.e(TAG, "startMediaPlayer failed", e)
        _stateFlow.value = _stateFlow.value.copy(
            isPlaying = false,
            statusText = "播放失败：${e.message}"
        )
    }

    fun playByQuery(context: Context, query: String): Result<String> {
        var list = _stateFlow.value.tracks
        if (list.isEmpty()) list = scanTracks(context)
        if (list.isEmpty()) {
            return Result.failure(IllegalStateException("曲库为空。请把 MP3 放入平板 /sdcard/Music、夸克下载目录，或在「音乐」页配置夸克云盘 Cookie 同步曲库。"))
        }
        val rawQuery = query.trim().replace(Regex("[《》\"'“”‘’]"), "")
            .replace(Regex("^(播放|放一首|放首|来一首|来首|听一首|听首|我想听|给我放|帮我放|放歌|听歌|放点)"), "")
            .trim()
        val q = rawQuery.lowercase(Locale.getDefault())
        val compactQ = q.replace(Regex("[\\s\\-_.()（）]"), "")
        val target = if (q.isEmpty() || q.contains("随机") || q.contains("随便") || q.contains("来一首") || q.contains("一首歌") || q.contains("歌")) {
            if (q.length <= 4 && (q.isEmpty() || q.contains("随机") || q.contains("随便") || q.contains("歌"))) {
                list.random()
            } else {
                list.firstOrNull { it.title.equals(rawQuery, ignoreCase = true) }
                    ?: list.firstOrNull { it.title.lowercase(Locale.getDefault()).contains(q) }
                    ?: list.firstOrNull { it.title.lowercase(Locale.getDefault()).replace(Regex("[\\s\\-_.()（）]"), "").contains(compactQ) }
                    ?: list.firstOrNull { it.artist.lowercase(Locale.getDefault()).contains(q) || it.pathOrUrl.lowercase(Locale.getDefault()).contains(q) }
            }
        } else {
            list.firstOrNull { it.title.equals(rawQuery, ignoreCase = true) }
                ?: list.firstOrNull { it.title.lowercase(Locale.getDefault()).contains(q) }
                ?: list.firstOrNull { it.title.lowercase(Locale.getDefault()).replace(Regex("[\\s\\-_.()（）]"), "").contains(compactQ) }
                ?: list.firstOrNull { it.artist.lowercase(Locale.getDefault()).contains(q) || it.pathOrUrl.lowercase(Locale.getDefault()).contains(q) }
        }
        if (target == null) {
            val sample = list.take(6).joinToString("、") { it.title }
            return Result.failure(IllegalStateException("没有找到「$query」。曲库里有：$sample"))
        }
        return playTrack(context, target)
    }

    @Synchronized
    fun pause(): String {
        val mp = mediaPlayer ?: return "当前没有在播放音乐"
        return if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            mp.pause()
            _stateFlow.value = _stateFlow.value.copy(isPlaying = false, statusText = "已暂停")
            "已暂停播放「${_stateFlow.value.currentTrack?.title ?: ""}」"
        } else {
            "当前已经是暂停状态"
        }
    }

    @Synchronized
    fun resume(): String {
        val mp = mediaPlayer ?: return "当前没有已暂停的歌曲"
        return runCatching {
            mp.start()
            _stateFlow.value = _stateFlow.value.copy(
                isPlaying = true,
                statusText = "正在播放 · ${_stateFlow.value.currentTrack?.sourceLabel ?: ""}"
            )
            "已继续播放「${_stateFlow.value.currentTrack?.title ?: ""}」"
        }.getOrElse { "继续播放失败：${it.message}" }
    }

    @Synchronized
    fun stop(): String {
        loadJob?.cancel()
        val prev = _stateFlow.value.currentTrack?.title
        releasePlayer()
        _stateFlow.value = _stateFlow.value.copy(isPlaying = false, statusText = "已停止")
        return if (!prev.isNullOrBlank()) "已停止播放「$prev」" else "已停止音乐"
    }

    fun next(context: Context): Result<String> {
        val list = _stateFlow.value.tracks.ifEmpty { scanTracks(context) }
        if (list.isEmpty()) return Result.failure(IllegalStateException("曲库为空"))
        val curIdx = list.indexOfFirst { it.id == _stateFlow.value.currentTrack?.id }
        val nextTrack = list[(curIdx + 1).mod(list.size)]
        return playTrack(context, nextTrack)
    }

    fun previous(context: Context): Result<String> {
        val list = _stateFlow.value.tracks.ifEmpty { scanTracks(context) }
        if (list.isEmpty()) return Result.failure(IllegalStateException("曲库为空"))
        val curIdx = list.indexOfFirst { it.id == _stateFlow.value.currentTrack?.id }
        val prevTrack = if (curIdx <= 0) list.last() else list[curIdx - 1]
        return playTrack(context, prevTrack)
    }

    @Synchronized
    fun setDucked(ducked: Boolean) {
        isDucked = ducked
        val vol = if (ducked) 0.18f else 1.0f
        runCatching { mediaPlayer?.setVolume(vol, vol) }
    }

    @Synchronized
    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
