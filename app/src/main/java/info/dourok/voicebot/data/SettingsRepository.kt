package info.dourok.voicebot.data

import android.content.SharedPreferences
import androidx.core.content.edit
import info.dourok.voicebot.data.model.MqttConfig
import info.dourok.voicebot.data.model.TransportType
import javax.inject.Inject
import javax.inject.Singleton

interface SettingsRepository {
    var transportType: TransportType
    var mqttConfig: MqttConfig?
    var webSocketUrl: String?
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val sp: SharedPreferences
) : SettingsRepository {
    override var transportType: TransportType
        get() {
            val saved = sp.getString("transport_type", TransportType.WebSockets.name)
            return runCatching { TransportType.valueOf(saved ?: TransportType.WebSockets.name) }
                .getOrDefault(TransportType.WebSockets)
        }
        set(value) {
            sp.edit { putString("transport_type", value.name) }
        }

    override var mqttConfig: MqttConfig? = null

    override var webSocketUrl: String?
        get() = sp.getString("websocket_url", "wss://api.tenclass.net/xiaozhi/v1/")
        set(value) {
            sp.edit { putString("websocket_url", value) }
        }
}
