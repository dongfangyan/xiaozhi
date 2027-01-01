package info.dourok.voicebot.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import kotlin.math.roundToInt

/**
 * 三星 P601 内置红外发射器封装 + 精确红外协议编码器
 * 支持协议：
 *   - COOLIX_AC (24-bit×2 国内美的 / 多数米家/小米代工空调 0xB2)
 *   - TCL112_AC (112-bit TCL / 乐华 / 部分米家/长虹系空调)
 *   - MIDEA_AC  (48-bit 美的 / 华凌 / 酷风 0xA1)
 *   - GREE_AC   (67-bit 格力 YAA/YAW1F / 晶弘 / TOSOT)
 *   - NEC_32    (标准 32-bit NEC，电视/风扇/机顶盒通用)
 *   - PRONTO / RAW (自定义原始脉冲或 Pronto Hex)
 */
data class IrSignal(val frequencyHz: Int, val patternUs: IntArray)

class IrTransmitter(context: Context) {
    private val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean = runCatching { manager?.hasIrEmitter() == true }.getOrDefault(false)

    fun transmit(signal: IrSignal): Result<Unit> {
        val mgr = manager ?: return Result.failure(IllegalStateException("当前设备不支持红外服务"))
        if (!hasIrEmitter()) return Result.failure(IllegalStateException("未检测到红外发射器"))
        if (signal.patternUs.isEmpty()) return Result.failure(IllegalArgumentException("红外波形为空"))
        return runCatching {
            mgr.transmit(signal.frequencyHz, signal.patternUs)
            Log.i("IrTransmitter", "Transmitted freq=${signal.frequencyHz}Hz len=${signal.patternUs.size}")
        }
    }
}

enum class AcMode { COOL, HEAT, AUTO, DRY, FAN }
enum class AcFan { AUTO, LOW, MID, HIGH }

object IrEncoders {
    private fun reverseBits8(v: Int): Int {
        var x = v and 0xFF
        var r = 0
        for (i in 0 until 8) {
            r = (r shl 1) or (x and 1)
            x = x shr 1
        }
        return r
    }

    /**
     * 美的 48-bit 空调协议 (参考 IRremoteESP8266 ir_Midea.cpp)
     * Tick=80us, Hdr=4480/4480, BitMark=560, OneSpace=1680, ZeroSpace=560, MSB first
     */
    fun encodeMideaAc(
        power: Boolean,
        mode: AcMode = AcMode.COOL,
        tempC: Int = 26,
        fan: AcFan = AcFan.AUTO
    ): IrSignal {
        val clampedTemp = tempC.coerceIn(17, 30)
        val modeVal = when (mode) {
            AcMode.COOL -> 0
            AcMode.DRY -> 1
            AcMode.AUTO -> 2
            AcMode.HEAT -> 3
            AcMode.FAN -> 4
        }
        val fanVal = when (fan) {
            AcFan.AUTO -> 0
            AcFan.LOW -> 1
            AcFan.MID -> 2
            AcFan.HIGH -> 3
        }
        // Byte 5..0 (MSB first transmission order: Byte5, Byte4, Byte3, Byte2, Byte1, Byte0)
        val byte5 = 0xA1 // Type = Command (001) + header bits
        val byte4 = (if (power) 0x80 else 0x00) or ((fanVal and 0x03) shl 3) or (modeVal and 0x07)
        val byte3 = (clampedTemp - 17) and 0x1F // useFahrenheit = 0 (Celsius)
        val byte2 = 0xFF
        val byte1 = 0xFF
        val sumRaw = (reverseBits8(byte1) + reverseBits8(byte2) + reverseBits8(byte3) +
            reverseBits8(byte4) + reverseBits8(byte5)) and 0xFF
        val byte0 = reverseBits8(sumRaw)

        val bytes = intArrayOf(byte5, byte4, byte3, byte2, byte1, byte0)
        val pulses = ArrayList<Int>((2 + bytes.size * 16 + 2) * 2)
        // 美的 48-bit 协议标准要求连续发送 2 帧（kMideaMinRepeat=1，共 200 ints）
        repeat(2) {
            pulses.add(4480)
            pulses.add(4480)
            for (b in bytes) {
                for (bit in 7 downTo 0) {
                    pulses.add(560)
                    pulses.add(if (((b shr bit) and 1) == 1) 1680 else 560)
                }
            }
            pulses.add(560)
            pulses.add(5250)
        }
        return IrSignal(38000, pulses.toIntArray())
    }

    // COOLIX 温度映射表（参考 IRremoteESP8266 ir_Coolix.h kCoolixTempMap，17..30°C）
    private val COOLIX_TEMP_MAP = intArrayOf(
        0b0000, 0b0001, 0b0011, 0b0010, 0b0110, 0b0111, 0b0101,
        0b0100, 0b1100, 0b1101, 0b1001, 0b1000, 0b1010, 0b1011
    )

    /**
     * COOLIX (0xB2) 空调协议 — 国内美的与多数小米/米家代工空调主力协议
     * 参考 IRremoteESP8266 ir_Coolix.h/.cpp
     * 单帧 100 ints，38kHz，Hdr=4692/4416，BitMark=552，One=1656，Zero=552，MSB first
     */
    fun encodeCoolixAc(
        power: Boolean,
        mode: AcMode = AcMode.COOL,
        tempC: Int = 26,
        fan: AcFan = AcFan.AUTO
    ): IrSignal {
        val bytes = if (!power) {
            intArrayOf(0xB2, 0x7B, 0xE0)
        } else {
            val byte2 = 0xB2
            val fanBits = if (mode == AcMode.AUTO || mode == AcMode.DRY) {
                0b000
            } else {
                when (fan) {
                    AcFan.AUTO -> 0b101
                    AcFan.LOW -> 0b100
                    AcFan.MID -> 0b010
                    AcFan.HIGH -> 0b001
                }
            }
            val byte1 = ((fanBits and 0x07) shl 5) or 0x1F
            val byte0 = if (mode == AcMode.FAN) {
                0xE4 // temp=0b1110, mode=0b01
            } else {
                val modeBits = when (mode) {
                    AcMode.COOL -> 0
                    AcMode.DRY -> 1
                    AcMode.AUTO -> 2
                    AcMode.HEAT -> 3
                    AcMode.FAN -> 0
                }
                val tempBits = COOLIX_TEMP_MAP[tempC.coerceIn(17, 30) - 17]
                ((tempBits and 0x0F) shl 4) or ((modeBits and 0x03) shl 2)
            }
            intArrayOf(byte2, byte1, byte0)
        }

        val pulses = ArrayList<Int>(200)
        // COOLIX / 美的空调接收头强制校验连续 2 帧一致（kCoolixMinRepeat=1，共 200 ints，实测与小米万能遥控一致）
        repeat(2) {
            pulses.add(4450)
            pulses.add(4450)
            for (seg in bytes) {
                for (bit in 7 downTo 0) {
                    pulses.add(540)
                    pulses.add(if (((seg shr bit) and 1) == 1) 1620 else 540)
                }
                val inv = seg xor 0xFF
                for (bit in 7 downTo 0) {
                    pulses.add(540)
                    pulses.add(if (((inv shr bit) and 1) == 1) 1620 else 540)
                }
            }
            pulses.add(540)
            pulses.add(5252)
        }
        return IrSignal(38000, pulses.toIntArray())
    }

    /**
     * TCL112AC 空调协议 — TCL / 乐华 / 部分小米米家/长虹系空调
     * 参考 IRremoteESP8266 ir_Tcl.h/.cpp
     * 38kHz，Hdr=3000/1650，BitMark=500，One=1050，Zero=325，LSB first
     */
    fun encodeTcl112Ac(
        power: Boolean,
        mode: AcMode = AcMode.COOL,
        tempC: Int = 26,
        fan: AcFan = AcFan.AUTO
    ): IrSignal {
        val state = intArrayOf(
            0x23, 0xCB, 0x26, 0x01, 0x00, 0x24, 0x03,
            0x07, 0x40, 0x00, 0x00, 0x00, 0x00, 0x03
        )
        state[5] = if (power) 0x24 else 0x20
        state[6] = when (mode) {
            AcMode.HEAT -> 1
            AcMode.DRY -> 2
            AcMode.COOL -> 3
            AcMode.FAN -> 7
            AcMode.AUTO -> 8
        }
        state[7] = (31 - tempC.coerceIn(16, 31)) and 0x0F
        state[8] = 0x40 or when (fan) {
            AcFan.AUTO -> 0
            AcFan.LOW -> 2
            AcFan.MID -> 3
            AcFan.HIGH -> 5
        }
        var sum = 0
        for (i in 0..12) sum += state[i]
        state[13] = sum and 0xFF

        val pulses = ArrayList<Int>(2 + state.size * 16 + 2)
        pulses.add(3000)
        pulses.add(1650)
        for (b in state) {
            for (bit in 0 until 8) {
                pulses.add(500)
                pulses.add(if (((b shr bit) and 1) == 1) 1050 else 325)
            }
        }
        pulses.add(500)
        pulses.add(15000)
        return IrSignal(38000, pulses.toIntArray())
    }

    /**
     * 红外硬件自检闪灯脉冲：20 组 9000/4500us 长闪（总长 270ms，共 40 ints）
     * 用手机相机对准 P601 顶部红外孔可直观看到紫白光闪烁
     */
    fun encodeHardwareTestPulse(): IrSignal {
        val pulses = IntArray(40) { i -> if (i % 2 == 0) 9000 else 4500 }
        return IrSignal(38000, pulses)
    }

    /**
     * 格力 YAW1F/YAA 67-bit 空调协议 (参考 IRremoteESP8266 ir_Gree.cpp)
     * Hdr=9000/4500, BitMark=620, OneSpace=1600, ZeroSpace=540, MsgSpace=19980, LSB first
     * Checksum: kKelvinatorChecksumStart (10) + low nibbles(0..3) + high nibbles(4..6) mod 16
     */
    fun encodeGreeAc(
        power: Boolean,
        mode: AcMode = AcMode.COOL,
        tempC: Int = 26,
        fan: AcFan = AcFan.AUTO
    ): IrSignal {
        val clampedTemp = tempC.coerceIn(16, 30)
        val modeVal = when (mode) {
            AcMode.AUTO -> 0
            AcMode.COOL -> 1
            AcMode.DRY -> 2
            AcMode.FAN -> 3
            AcMode.HEAT -> 4
        }
        val fanVal = when (fan) {
            AcFan.AUTO -> 0
            AcFan.LOW -> 1
            AcFan.MID -> 2
            AcFan.HIGH -> 3
        }
        val state = IntArray(8)
        state[0] = (modeVal and 0x07) or (if (power) 0x08 else 0x00) or ((fanVal and 0x03) shl 4)
        state[1] = (clampedTemp - 16) and 0x0F
        state[2] = 0x20 // Light = 1
        state[3] = 0x50 // unknown1 = 0b0101
        state[4] = 0x00
        state[5] = 0x20 // unknown2 = 0b100
        state[6] = 0x00

        var sum = 10 // kKelvinatorChecksumStart
        for (i in 0..3) sum += state[i] and 0x0F
        for (i in 4..6) sum += (state[i] shr 4) and 0x0F
        state[7] = (sum and 0x0F) shl 4

        val pulses = ArrayList<Int>(150)
        // Header
        pulses.add(9000)
        pulses.add(4500)
        // Block 1 (bytes 0..3, LSB first)
        for (i in 0..3) {
            val b = state[i]
            for (bit in 0 until 8) {
                pulses.add(620)
                pulses.add(if (((b shr bit) and 1) == 1) 1600 else 540)
            }
        }
        // Footer #1: 0b010 (3 bits, LSB first -> 0, 1, 0)
        pulses.add(620); pulses.add(540)
        pulses.add(620); pulses.add(1600)
        pulses.add(620); pulses.add(540)
        pulses.add(620); pulses.add(19980)

        // Block 2 (bytes 4..7, LSB first)
        for (i in 4..7) {
            val b = state[i]
            for (bit in 0 until 8) {
                pulses.add(620)
                pulses.add(if (((b shr bit) and 1) == 1) 1600 else 540)
            }
        }
        pulses.add(620)
        pulses.add(19980)
        return IrSignal(38000, pulses.toIntArray())
    }

    /**
     * 标准 32-bit NEC 编码（LSB first），适用于电视/风扇/机顶盒/盒子
     * 若 extendedAddress=true 则发送 16-bit 地址（addrLo, addrHi）；否则发送 (addr, ~addr)
     */
    fun encodeNec(
        address: Int,
        command: Int,
        extendedAddress: Boolean = false
    ): IrSignal {
        val bytes = if (extendedAddress) {
            intArrayOf(address and 0xFF, (address shr 8) and 0xFF, command and 0xFF, command.inv() and 0xFF)
        } else {
            intArrayOf(address and 0xFF, address.inv() and 0xFF, command and 0xFF, command.inv() and 0xFF)
        }
        val pulses = ArrayList<Int>(70)
        pulses.add(9000)
        pulses.add(4500)
        for (b in bytes) {
            for (bit in 0 until 8) {
                pulses.add(560)
                pulses.add(if (((b shr bit) and 1) == 1) 1690 else 560)
            }
        }
        pulses.add(560)
        pulses.add(40000)
        return IrSignal(38000, pulses.toIntArray())
    }

    /**
     * 解析 Pronto Hex ("0000 006D ...") 或逗号分隔原始码 ("38000,9000,4500,...")
     */
    fun parseCustomCode(input: String): IrSignal? {
        val cleaned = input.trim().replace("\n", " ").replace("\r", " ")
        if (cleaned.isEmpty()) return null

        // Pronto Hex
        if (cleaned.startsWith("0000", ignoreCase = true)) {
            val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (tokens.size < 6) return null
            val freqWord = tokens[1].toIntOrNull(16) ?: return null
            if (freqWord <= 0) return null
            val freqHz = (1_000_000.0 / (freqWord * 0.241246)).roundToInt()
            val usPerCycle = 1_000_000.0 / freqHz
            val pattern = tokens.drop(4).mapNotNull { hex ->
                val count = hex.toIntOrNull(16) ?: return@mapNotNull null
                (count * usPerCycle).roundToInt().coerceAtLeast(1)
            }.toIntArray()
            return if (pattern.size >= 4) IrSignal(freqHz, pattern) else null
        }

        // Raw CSV: freq,p1,p2,...
        val nums = cleaned.split(Regex("[,，\\s]+"))
            .filter { it.isNotEmpty() }
            .mapNotNull { it.toIntOrNull() }
        if (nums.size < 5) return null
        val freq = if (nums[0] in 20000..60000) nums[0] else 38000
        val pattern = if (nums[0] in 20000..60000) nums.drop(1).toIntArray() else nums.toIntArray()
        return IrSignal(freq, pattern)
    }
}
