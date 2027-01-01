package info.dourok.voicebot.device

import android.content.Context
import android.os.Environment
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.util.Locale

/**
 * 基于 Vosk（armeabi-v7a）的纯离线中文语音识别引擎
 * 模型默认从内置存储或任意外置 SD 卡的 XiaozhiModels/vosk-model-small-cn-0.22 读取（零 APK 模型体积！）
 */
object OfflineVoiceRecognizer {
    private const val TAG = "OfflineVoice"
    private const val MODEL_FOLDER = "vosk-model-small-cn-0.22"

    val isAvailableFlow = MutableStateFlow(false)
    val isListeningFlow = MutableStateFlow(false)
    val statusTextFlow = MutableStateFlow("未加载离线语音模型")

    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    fun findModelDir(context: Context): File? {
        val candidates = linkedSetOf<File>()
        candidates.add(File(Environment.getExternalStorageDirectory(), "XiaozhiModels/$MODEL_FOLDER"))
        runCatching {
            File("/storage").listFiles()?.forEach { vol ->
                if (vol.isDirectory && vol.name !in setOf("emulated", "self", "enc_emulated")) {
                    candidates.add(File(vol, "XiaozhiModels/$MODEL_FOLDER"))
                }
            }
        }
        runCatching {
            context.getExternalFilesDirs(null).forEach { dir ->
                val path = dir?.absolutePath ?: return@forEach
                val idx = path.indexOf("/Android/data/")
                if (idx > 0) {
                    candidates.add(File(path.substring(0, idx), "XiaozhiModels/$MODEL_FOLDER"))
                }
            }
        }
        return candidates.firstOrNull { dir ->
            dir.exists() && dir.isDirectory && File(dir, "am").exists()
        }
    }

    fun speakLocal(context: Context, text: String) {
        if (text.isBlank()) return
        runCatching {
            if (tts == null) {
                tts = TextToSpeech(context.applicationContext) { status ->
                    ttsReady = (status == TextToSpeech.SUCCESS)
                    if (ttsReady) {
                        tts?.language = Locale.SIMPLIFIED_CHINESE
                        tts?.setSpeechRate(0.95f)
                        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "offline_reply")
                    }
                }
            } else if (ttsReady) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "offline_reply")
            }
        }.onFailure {
            Log.w(TAG, "Local TTS unavailable: ${it.message}")
        }
    }

    suspend fun ensureModelLoaded(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (model != null) {
            isAvailableFlow.value = true
            return@withContext true
        }
        val dir = findModelDir(context)
        if (dir == null) {
            isAvailableFlow.value = false
            statusTextFlow.value = "未找到 SD 卡离线语音模型"
            Log.w(TAG, "Vosk model directory not found")
            return@withContext false
        }
        runCatching {
            statusTextFlow.value = "正在加载离线语音模型..."
            Log.i(TAG, "Loading Vosk model from ${dir.absolutePath}")
            model = Model(dir.absolutePath)
            isAvailableFlow.value = true
            statusTextFlow.value = "离线语音就绪"
            true
        }.onFailure { e ->
            Log.e(TAG, "Failed to load Vosk model", e)
            isAvailableFlow.value = false
            statusTextFlow.value = "离线模型加载失败：${e.message}"
        }.getOrDefault(false)
    }

    fun startListening(
        context: Context,
        onPartial: (String) -> Unit = {},
        onFinalResult: (String) -> Unit
    ): Boolean {
        val loadedModel = model ?: return false
        stopListening()
        return runCatching {
            val rec = Recognizer(loadedModel, 16000.0f)
            val svc = SpeechService(rec, 16000.0f)
            svc.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    val text = extractText(hypothesis, "partial")
                    if (text.isNotEmpty()) onPartial(text)
                }

                override fun onResult(hypothesis: String?) {
                    val text = extractText(hypothesis, "text")
                    if (text.isNotEmpty()) onFinalResult(text)
                }

                override fun onFinalResult(hypothesis: String?) {
                    val text = extractText(hypothesis, "text")
                    if (text.isNotEmpty()) onFinalResult(text)
                }

                override fun onError(exception: Exception?) {
                    Log.w(TAG, "Vosk error: ${exception?.message}")
                    statusTextFlow.value = "离线识别异常：${exception?.message}"
                    isListeningFlow.value = false
                }

                override fun onTimeout() {
                    isListeningFlow.value = false
                }
            })
            speechService = svc
            isListeningFlow.value = true
            statusTextFlow.value = "离线语音聆听中（可说：几点了/放歌/开空调）"
            true
        }.onFailure { e ->
            Log.e(TAG, "Failed to start Vosk SpeechService", e)
            statusTextFlow.value = "无法启动离线录音：${e.message}"
            isListeningFlow.value = false
        }.getOrDefault(false)
    }

    fun stopListening() {
        runCatching {
            speechService?.stop()
            speechService?.shutdown()
        }
        speechService = null
        isListeningFlow.value = false
    }

    fun release() {
        stopListening()
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
        ttsReady = false
        runCatching { model?.close() }
        model = null
    }

    private fun extractText(jsonStr: String?, key: String): String {
        if (jsonStr.isNullOrBlank()) return ""
        return runCatching {
            JSONObject(jsonStr).optString(key, "").replace(Regex("\\s+"), "").trim()
        }.getOrDefault("")
    }
}
