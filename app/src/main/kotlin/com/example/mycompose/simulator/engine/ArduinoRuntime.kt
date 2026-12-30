package com.example.mycompose.simulator.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

sealed interface OledDrawCmd {
    data class Text(val x: Int, val y: Int, val size: Int, val text: String, val colorArgb: Long? = null) : OledDrawCmd
    data class Rect(val x: Int, val y: Int, val w: Int, val h: Int, val filled: Boolean, val colorArgb: Long? = null) : OledDrawCmd
    data class Circle(val x: Int, val y: Int, val r: Int, val filled: Boolean, val colorArgb: Long? = null) : OledDrawCmd
    data class Line(val x1: Int, val y1: Int, val x2: Int, val y2: Int, val colorArgb: Long? = null) : OledDrawCmd
    data class Pixel(val x: Int, val y: Int, val colorArgb: Long? = null) : OledDrawCmd
}

data class OledState(
    val initialized: Boolean = false,
    val commands: List<OledDrawCmd> = emptyList(),
    val width: Int = 128,
    val height: Int = 64,
    val bgColorArgb: Long = 0xFF0A192FL
)

data class LcdState(
    val initialized: Boolean = false,
    val backlight: Boolean = true,
    val line0: String = "                    ",
    val line1: String = "                    ",
    val line2: String = "                    ",
    val line3: String = "                    "
)

class HardwareBridge(
    val isEsp32: Boolean,
    val builtinLedPin: Int = if (isEsp32) 2 else 13
) {
    val pinModes = mutableMapOf<String, String>()
    val digitalOut = mutableMapOf<String, Boolean>()
    val pwmOut = mutableMapOf<String, Int>()
    val digitalIn = mutableMapOf<String, Boolean>()
    val analogIn = mutableMapOf<String, Double>() // 0.0 .. 1.0
    val tonePins = mutableMapOf<String, Int>()

    val servoAngles = mutableMapOf<String, Float>()
    val stepperAngles = mutableMapOf<String, Float>()

    var lcdState = LcdState()
    var oledState = OledState()
    var tm1637Text: String = "0000"
    var neoPixelColors: List<Int> = List(12) { 0 }
    var dotMatrixRows: List<Int> = List(8) { 0 }
    private var pendingNeoPixels = IntArray(12) { 0 }

    private val pendingOledCmds = mutableListOf<OledDrawCmd>()
    private var oledCursorX = 0
    private var oledCursorY = 0
    private var oledTextSize = 1
    private var oledTextColorArgb: Long? = null
    private var oledBgColorArgb: Long = 0xFF0A192FL
    private var oledWidth: Int = 128
    private var oledHeight: Int = 64

    private var lcdCursorCol = 0
    private var lcdCursorRow = 0
    private var lcdRows = Array(4) { CharArray(20) { ' ' } }

    // Environmental / digital sensor inputs updated by CircuitSolver
    var dhtTempC: Float = 24.5f
    var dhtHumidity: Float = 52.0f
    var ultrasonicDistanceCm: Float = 85.0f
    val ultrasonicByPin = mutableMapOf<String, Float>()
    var pressureKpa: Float = 101.3f
    var i2cActive: Boolean = false
    var spiActive: Boolean = false

    // Serial & Protocol Analyzer buffers
    private val rxQueue = ArrayDeque<Char>()
    var onSerialOutput: ((String) -> Unit)? = null
    val protocolEvents = mutableListOf<String>()

    // Persistent 512-byte simulated EEPROM + Virtual IoT state
    val eeprom = IntArray(512)
    val virtualSwitches = mutableMapOf<Int, Boolean>()
    val iotTelemetry = mutableMapOf<String, String>()

    // Virtual time
    var virtualMillis: Long = 0L

    fun logProtocol(event: String) {
        protocolEvents.add(event)
        if (protocolEvents.size > 24) {
            protocolEvents.removeAt(0)
        }
    }

    fun enqueueSerialInput(text: String) {
        for (c in text) rxQueue.addLast(c)
    }

    fun serialAvailable(): Int = rxQueue.size

    fun serialRead(): Int = if (rxQueue.isEmpty()) -1 else rxQueue.removeFirst().code

    fun serialReadString(): String {
        val sb = StringBuilder()
        while (rxQueue.isNotEmpty()) sb.append(rxQueue.removeFirst())
        return sb.toString()
    }

    fun emitSerial(text: String) {
        onSerialOutput?.invoke(text)
        val clean = text.trim()
        if (clean.isNotEmpty()) logProtocol("UART> ${clean.take(36)}")
    }

    fun resolvePinName(pinNum: Int): String {
        return if (!isEsp32 && pinNum in 14..19) {
            "A${pinNum - 14}"
        } else {
            pinNum.toString()
        }
    }

    fun setPinMode(pin: Int, mode: Int) {
        val name = resolvePinName(pin)
        val modeStr = when (mode) {
            1 -> "OUTPUT"
            2 -> "INPUT_PULLUP"
            else -> "INPUT"
        }
        pinModes[name] = modeStr
    }

    fun digitalWrite(pin: Int, value: Int) {
        val name = resolvePinName(pin)
        val high = value != 0
        digitalOut[name] = high
        pwmOut[name] = if (high) 255 else 0
    }

    fun analogWrite(pin: Int, value: Int) {
        val name = resolvePinName(pin)
        val clamped = value.coerceIn(0, 255)
        pwmOut[name] = clamped
        digitalOut[name] = clamped >= 128
    }

    fun digitalRead(pin: Int): Int {
        val name = resolvePinName(pin)
        if (pinModes[name] == "OUTPUT") {
            return if (digitalOut[name] == true) 1 else 0
        }
        val input = digitalIn[name]
        return if (input != null) {
            if (input) 1 else 0
        } else {
            if (pinModes[name] == "INPUT_PULLUP") 1 else 0
        }
    }

    fun analogRead(pin: Int): Int {
        val name = resolvePinName(pin)
        val norm = (analogIn[name] ?: 0.0).coerceIn(0.0, 1.0)
        val maxVal = if (isEsp32) 4095 else 1023
        return (norm * maxVal).roundToInt()
    }

    fun tone(pin: Int, freq: Int) {
        val name = resolvePinName(pin)
        tonePins[name] = freq.coerceAtLeast(1)
        digitalOut[name] = true
    }

    fun noTone(pin: Int) {
        val name = resolvePinName(pin)
        tonePins.remove(name)
        digitalOut[name] = false
    }

    fun lcdClear() {
        lcdRows = Array(4) { CharArray(20) { ' ' } }
        lcdCursorCol = 0
        lcdCursorRow = 0
        syncLcd()
    }

    fun lcdSetCursor(col: Int, row: Int) {
        lcdCursorCol = col.coerceIn(0, 19)
        lcdCursorRow = row.coerceIn(0, 3)
    }

    fun lcdPrint(text: String) {
        for (c in text) {
            if (c == '\n') {
                lcdCursorRow = (lcdCursorRow + 1).coerceAtMost(3)
                lcdCursorCol = 0
                continue
            }
            if (lcdCursorCol in 0..19 && lcdCursorRow in 0..3) {
                lcdRows[lcdCursorRow][lcdCursorCol] = c
                lcdCursorCol++
            }
        }
        syncLcd()
    }

    private fun syncLcd() {
        lcdState = lcdState.copy(
            initialized = true,
            line0 = String(lcdRows[0]),
            line1 = String(lcdRows[1]),
            line2 = String(lcdRows[2]),
            line3 = String(lcdRows[3])
        )
    }

    fun setNeoPixel(index: Int, rgb: Int) {
        if (index in pendingNeoPixels.indices) pendingNeoPixels[index] = rgb
    }

    fun clearNeoPixels() {
        pendingNeoPixels = IntArray(12) { 0 }
    }

    fun showNeoPixels() {
        neoPixelColors = pendingNeoPixels.toList()
    }

    fun setMatrixLed(row: Int, col: Int, on: Boolean) {
        if (row !in 0..7 || col !in 0..7) return
        val cur = dotMatrixRows.toMutableList()
        cur[row] = if (on) (cur[row] or (1 shl col)) else (cur[row] and (1 shl col).inv())
        dotMatrixRows = cur
    }

    fun setMatrixRow(row: Int, mask: Int) {
        if (row !in 0..7) return
        val cur = dotMatrixRows.toMutableList()
        cur[row] = mask and 0xFF
        dotMatrixRows = cur
    }

    fun clearMatrix() {
        dotMatrixRows = List(8) { 0 }
    }

    fun oledBegin(width: Int = 128, height: Int = 64, defaultBgArgb: Long = 0xFF0A192FL, defaultFgArgb: Long? = null) {
        oledWidth = width
        oledHeight = height
        oledBgColorArgb = defaultBgArgb
        oledTextColorArgb = defaultFgArgb
        oledState = OledState(
            initialized = true,
            commands = emptyList(),
            width = oledWidth,
            height = oledHeight,
            bgColorArgb = oledBgColorArgb
        )
    }

    fun oledClear(bgArgb: Long? = null) {
        pendingOledCmds.clear()
        oledCursorX = 0
        oledCursorY = 0
        if (bgArgb != null) oledBgColorArgb = bgArgb
    }

    fun oledSetCursor(x: Int, y: Int) {
        oledCursorX = x
        oledCursorY = y
    }

    fun oledSetTextSize(size: Int) {
        oledTextSize = size.coerceIn(1, 5)
    }

    fun oledSetTextColor(colorArgb: Long?) {
        oledTextColorArgb = colorArgb
    }

    fun oledSetSize(width: Int, height: Int) {
        oledWidth = width
        oledHeight = height
    }

    fun oledPrint(text: String, newline: Boolean) {
        val lines = text.split('\n')
        lines.forEachIndexed { idx, part ->
            if (part.isNotEmpty()) {
                pendingOledCmds.add(OledDrawCmd.Text(oledCursorX, oledCursorY, oledTextSize, part, oledTextColorArgb))
                oledCursorX += part.length * 6 * oledTextSize
            }
            if (idx < lines.lastIndex || newline) {
                oledCursorX = 0
                oledCursorY += 9 * oledTextSize
            }
        }
    }

    fun oledAddShape(cmd: OledDrawCmd) {
        pendingOledCmds.add(cmd)
    }

    fun oledDisplay() {
        oledState = OledState(
            initialized = true,
            commands = pendingOledCmds.toList(),
            width = oledWidth,
            height = oledHeight,
            bgColorArgb = oledBgColorArgb
        )
        val txt = pendingOledCmds.filterIsInstance<OledDrawCmd.Text>().firstOrNull()?.text ?: "${pendingOledCmds.size} cmds"
        if (spiActive) logProtocol("SPI> TFT '${txt.take(24)}'") else {
            i2cActive = true
            logProtocol("I2C 0x3C> OLED '${txt.take(22)}'")
        }
    }
}

sealed interface RuntimeObj {
    data class StepperObj(
        val name: String,
        val stepsPerRev: Int,
        val pins: List<Int>,
        var rpm: Int = 10,
        var currentAngle: Float = 0f
    ) : RuntimeObj

    data class ServoObj(
        val name: String,
        var attachedPin: Int = -1,
        var angle: Float = 90f
    ) : RuntimeObj

    data class LcdObj(val name: String) : RuntimeObj
    data class OledObj(val name: String, val autoFlush: Boolean = false, val isColorTft: Boolean = false) : RuntimeObj
    data class Tm1637Obj(val name: String) : RuntimeObj
    data class NeoPixelObj(val name: String, val count: Int = 12) : RuntimeObj
    data class DotMatrixObj(val name: String) : RuntimeObj
    data class DhtObj(val name: String, val pin: Int) : RuntimeObj
    data class BmpObj(val name: String) : RuntimeObj
}

private class ReturnSignal(val value: Any?) : RuntimeException(null, null, false, false)
private class BreakSignal : RuntimeException(null, null, false, false)
private class ContinueSignal : RuntimeException(null, null, false, false)
class SimulationStopSignal : RuntimeException(null, null, false, false)

class ArduinoRuntime(
    private val program: ArduinoProgram,
    val hardware: HardwareBridge,
    private val onDelayStep: suspend (Long) -> Unit,
    private val onSyncState: () -> Unit
) {
    private data class InterruptHook(
        val pin: Int,
        val mode: Int,
        val fnName: String,
        var lastState: Boolean
    )

    private val globalEnv = mutableMapOf<String, Any?>()
    private val callStack = mutableListOf<MutableMap<String, Any?>>()
    private val interrupts = mutableMapOf<Int, InterruptHook>()
    private val avrRegs = mutableMapOf<String, Long>()
    private val uartTxPacketBuf = mutableListOf<Int>()
    private val twiBuf = mutableListOf<Int>()
    private val ssd1306Ram = IntArray(8 * 128)
    private var ssdMemMode = 0
    private var ssdColStart = 0
    private var ssdColEnd = 127
    private var ssdPageStart = 0
    private var ssdPageEnd = 7
    private var ssdCurCol = 0
    private var ssdCurPage = 0
    private var globalInterruptsEnabled = true
    private var stmtBudget = 0
    @Volatile
    var stopped = false

    suspend fun run() {
        initConstants()
        initGlobals()

        // Standard ATmega328P AVR bit-position constants & registers
        val avrBits = mapOf(
            "REFS0" to 6L, "REFS1" to 7L, "ADLAR" to 5L,
            "MUX0" to 0L, "MUX1" to 1L, "MUX2" to 2L, "MUX3" to 3L,
            "ADEN" to 7L, "ADSC" to 6L, "ADATE" to 5L, "ADIF" to 4L, "ADIE" to 3L,
            "ADPS2" to 2L, "ADPS1" to 1L, "ADPS0" to 0L,
            "RXC0" to 7L, "TXC0" to 6L, "UDRE0" to 5L, "RXEN0" to 4L, "TXEN0" to 3L,
            "UCSZ02" to 2L, "UCSZ01" to 2L, "UCSZ00" to 1L, "USBS0" to 3L,
            "WDIF" to 7L, "WDIE" to 6L, "WDP3" to 5L, "WDCE" to 4L, "WDE" to 3L,
            "WDP2" to 2L, "WDP1" to 1L, "WDP0" to 0L, "WDRF" to 3L,
            "SE" to 0L, "SM0" to 1L, "SM1" to 2L, "SM2" to 3L,
            "PRADC" to 0L, "PRUSART0" to 1L, "PRSPI" to 2L, "PRTIM1" to 3L, "PRTIM0" to 5L, "PRTIM2" to 6L, "PRTWI" to 7L,
            "PB0" to 0L, "PB1" to 1L, "PB2" to 2L, "PB3" to 3L, "PB4" to 4L, "PB5" to 5L,
            "PC0" to 0L, "PC1" to 1L, "PC2" to 2L, "PC3" to 3L, "PC4" to 4L, "PC5" to 5L,
            "PD0" to 0L, "PD1" to 1L, "PD2" to 2L, "PD3" to 3L, "PD4" to 4L, "PD5" to 5L, "PD6" to 6L, "PD7" to 7L,
            "TWINT" to 7L, "TWEA" to 6L, "TWSTA" to 5L, "TWSTO" to 4L, "TWWC" to 3L, "TWEN" to 2L, "TWIE" to 0L, "TWPS1" to 1L, "TWPS0" to 0L,
            "SLEEP_MODE_IDLE" to 0L, "SLEEP_MODE_PWR_DOWN" to 2L,
            "WDTO_1S" to 6L, "WDTO_2S" to 7L, "WDTO_4S" to 8L, "WDTO_8S" to 9L
        )
        globalEnv.putAll(avrBits)
        avrRegs.clear()
        avrRegs["UCSR0A"] = (1L shl 5) or (1L shl 6)
        avrRegs["MCUSR"] = 0L

        if (hardware.isEsp32) {
            hardware.emitSerial("rst:0x1 (POWERON_RESET),boot:0x13 (SPI_FAST_FLASH_BOOT)\n")
            hardware.emitSerial("entry 0x400805dc\n")
        }

        val setupFn = program.functions["setup"]
        if (setupFn != null) {
            callFunction(setupFn, emptyList())
            onSyncState()
        }

        val loopFn = program.functions["loop"]
        if (loopFn != null) {
            while (!stopped) {
                pollInterrupts()
                val beforeMillis = hardware.virtualMillis
                callFunction(loopFn, emptyList())
                pollInterrupts()
                onSyncState()
                // If user loop had no delay(), yield 12ms so UI & sensors update smoothly
                if (hardware.virtualMillis == beforeMillis) {
                    cooperativeDelay(12L)
                }
            }
        } else if (setupFn == null) {
            val mainFn = program.functions["main"]
            if (mainFn != null && !stopped) {
                callFunction(mainFn, emptyList())
                onSyncState()
            }
        }
    }

    private fun initConstants() {
        globalEnv["HIGH"] = 1L
        globalEnv["LOW"] = 0L
        globalEnv["INPUT"] = 0L
        globalEnv["OUTPUT"] = 1L
        globalEnv["INPUT_PULLUP"] = 2L
        globalEnv["CHANGE"] = 1L
        globalEnv["FALLING"] = 2L
        globalEnv["RISING"] = 3L
        globalEnv["LED_BUILTIN"] = hardware.builtinLedPin.toLong()
        globalEnv["PI"] = PI
        globalEnv["HALF_PI"] = PI / 2.0
        globalEnv["TWO_PI"] = PI * 2.0
        globalEnv["WHITE"] = 1L
        globalEnv["BLACK"] = 0L
        globalEnv["ILI9341_BLACK"] = 0x0000L
        globalEnv["ILI9341_NAVY"] = 0x000FL
        globalEnv["ILI9341_DARKGREEN"] = 0x03E0L
        globalEnv["ILI9341_DARKCYAN"] = 0x03EFL
        globalEnv["ILI9341_MAROON"] = 0x7800L
        globalEnv["ILI9341_PURPLE"] = 0x780FL
        globalEnv["ILI9341_OLIVE"] = 0x7BE0L
        globalEnv["ILI9341_LIGHTGREY"] = 0xC618L
        globalEnv["ILI9341_DARKGREY"] = 0x7BEFL
        globalEnv["ILI9341_BLUE"] = 0x001FL
        globalEnv["ILI9341_GREEN"] = 0x07E0L
        globalEnv["ILI9341_CYAN"] = 0x07FFL
        globalEnv["ILI9341_RED"] = 0xF800L
        globalEnv["ILI9341_MAGENTA"] = 0xF81FL
        globalEnv["ILI9341_YELLOW"] = 0xFFE0L
        globalEnv["ILI9341_WHITE"] = 0xFFFFL
        globalEnv["ILI9341_ORANGE"] = 0xFD20L
        globalEnv["ILI9341_GREENYELLOW"] = 0xAFE5L
        globalEnv["RED"] = 0xF800L
        globalEnv["GREEN"] = 0x07E0L
        globalEnv["BLUE"] = 0x001FL
        globalEnv["YELLOW"] = 0xFFE0L
        globalEnv["CYAN"] = 0x07FFL
        globalEnv["MAGENTA"] = 0xF81FL
        globalEnv["ORANGE"] = 0xFD20L
        globalEnv["SSD1306_SWITCHCAPVCC"] = 2L
        globalEnv["DHT11"] = 11L
        globalEnv["DHT22"] = 22L

        // Standard ATmega328P AVR bit-position constants & registers
        val avrBits = mapOf(
            "REFS0" to 6L, "REFS1" to 7L, "ADLAR" to 5L,
            "MUX0" to 0L, "MUX1" to 1L, "MUX2" to 2L, "MUX3" to 3L,
            "ADEN" to 7L, "ADSC" to 6L, "ADATE" to 5L, "ADIF" to 4L, "ADIE" to 3L,
            "ADPS2" to 2L, "ADPS1" to 1L, "ADPS0" to 0L,
            "RXC0" to 7L, "TXC0" to 6L, "UDRE0" to 5L, "RXEN0" to 4L, "TXEN0" to 3L,
            "UCSZ02" to 2L, "UCSZ01" to 2L, "UCSZ00" to 1L, "USBS0" to 3L,
            "WDIF" to 7L, "WDIE" to 6L, "WDP3" to 5L, "WDCE" to 4L, "WDE" to 3L,
            "WDP2" to 2L, "WDP1" to 1L, "WDP0" to 0L, "WDRF" to 3L,
            "SE" to 0L, "SM0" to 1L, "SM1" to 2L, "SM2" to 3L,
            "PRADC" to 0L, "PRUSART0" to 1L, "PRSPI" to 2L, "PRTIM1" to 3L, "PRTIM0" to 5L, "PRTIM2" to 6L, "PRTWI" to 7L,
            "PB0" to 0L, "PB1" to 1L, "PB2" to 2L, "PB3" to 3L, "PB4" to 4L, "PB5" to 5L,
            "PC0" to 0L, "PC1" to 1L, "PC2" to 2L, "PC3" to 3L, "PC4" to 4L, "PC5" to 5L,
            "PD0" to 0L, "PD1" to 1L, "PD2" to 2L, "PD3" to 3L, "PD4" to 4L, "PD5" to 5L, "PD6" to 6L, "PD7" to 7L,
            "TWINT" to 7L, "TWEA" to 6L, "TWSTA" to 5L, "TWSTO" to 4L, "TWWC" to 3L, "TWEN" to 2L, "TWIE" to 0L, "TWPS1" to 1L, "TWPS0" to 0L,
            "SLEEP_MODE_IDLE" to 0L, "SLEEP_MODE_PWR_DOWN" to 2L,
            "WDTO_1S" to 6L, "WDTO_2S" to 7L, "WDTO_4S" to 8L, "WDTO_8S" to 9L
        )
        globalEnv.putAll(avrBits)
        avrRegs.clear()
        avrRegs["UCSR0A"] = (1L shl 5) or (1L shl 6)
        avrRegs["MCUSR"] = 0L

        if (hardware.isEsp32) {
            globalEnv["A0"] = 36L
            globalEnv["A3"] = 39L
            globalEnv["A4"] = 32L
            globalEnv["A5"] = 33L
        } else {
            globalEnv["A0"] = 14L
            globalEnv["A1"] = 15L
            globalEnv["A2"] = 16L
            globalEnv["A3"] = 17L
            globalEnv["A4"] = 18L
            globalEnv["A5"] = 19L
        }
    }

    private suspend fun initGlobals() {
        for (decl in program.globals) {
            execVarDecl(decl, globalEnv)
        }
    }

    private suspend fun execVarDecl(decl: Stmt.VarDecl, env: MutableMap<String, Any?>) {
        when (decl.typeName) {
            "Stepper" -> {
                val args = decl.ctorArgs?.map { toInt(evalExpr(it)) } ?: listOf(2048, 8, 9, 10, 11)
                val spr = args.getOrNull(0)?.coerceAtLeast(1) ?: 2048
                val pins = args.drop(1)
                val obj = RuntimeObj.StepperObj(decl.name, spr, pins)
                env[decl.name] = obj
                hardware.stepperAngles[decl.name] = 0f
                return
            }
            "Servo" -> {
                val obj = RuntimeObj.ServoObj(decl.name)
                env[decl.name] = obj
                return
            }
            "LiquidCrystal", "LiquidCrystal_I2C" -> {
                env[decl.name] = RuntimeObj.LcdObj(decl.name)
                return
            }
            "Adafruit_SSD1306", "Adafruit_PCD8544" -> {
                env[decl.name] = RuntimeObj.OledObj(decl.name, autoFlush = false, isColorTft = false)
                return
            }
            "Adafruit_ILI9341", "TFT_eSPI" -> {
                env[decl.name] = RuntimeObj.OledObj(decl.name, autoFlush = true, isColorTft = true)
                return
            }
            "TM1637Display" -> {
                env[decl.name] = RuntimeObj.Tm1637Obj(decl.name)
                return
            }
            "Adafruit_NeoPixel" -> {
                val args = decl.ctorArgs?.map { toInt(evalExpr(it)) } ?: listOf(12)
                env[decl.name] = RuntimeObj.NeoPixelObj(decl.name, (args.getOrNull(0) ?: 12).coerceIn(1, 24))
                return
            }
            "LedControl" -> {
                env[decl.name] = RuntimeObj.DotMatrixObj(decl.name)
                return
            }
            "DHT" -> {
                val args = decl.ctorArgs?.map { toInt(evalExpr(it)) } ?: listOf(4, 22)
                env[decl.name] = RuntimeObj.DhtObj(decl.name, args.getOrNull(0) ?: 4)
                return
            }
            "Adafruit_BMP085", "Adafruit_BMP180" -> {
                env[decl.name] = RuntimeObj.BmpObj(decl.name)
                return
            }
        }

        if (decl.isArray) {
            val initVal = decl.initializer?.let { evalExpr(it) }
            val list = when (initVal) {
                is MutableList<*> -> initVal.toMutableList()
                else -> {
                    val size = decl.arraySize?.let { toInt(evalExpr(it)) } ?: 0
                    MutableList<Any?>(size.coerceAtLeast(0)) { defaultValFor(decl.typeName) }
                }
            }
            env[decl.name] = list
        } else {
            val valRaw = if (decl.initializer != null) {
                coerceType(decl.typeName, evalExpr(decl.initializer))
            } else {
                defaultValFor(decl.typeName)
            }
            env[decl.name] = valRaw
        }
    }

    private fun defaultValFor(typeName: String): Any = when (typeName) {
        "float", "double" -> 0.0
        "bool", "boolean" -> false
        "String" -> ""
        else -> 0L
    }

    private fun coerceType(typeName: String, value: Any?): Any? = when (typeName) {
        "int", "long", "short", "byte", "char", "uint8_t", "uint16_t", "uint32_t",
        "int8_t", "int16_t", "int32_t", "size_t", "word" -> toLong(value)
        "float", "double" -> toDouble(value)
        "bool", "boolean" -> toBool(value)
        "String" -> value?.toString() ?: ""
        else -> value
    }

    private suspend fun callFunction(fn: FuncDecl, args: List<Any?>): Any? {
        val frame = mutableMapOf<String, Any?>()
        fn.params.forEachIndexed { idx, param ->
            frame[param.name] = coerceType(param.typeName, args.getOrNull(idx))
        }
        callStack.add(frame)
        return try {
            execBlock(fn.body, createScope = false)
            null
        } catch (r: ReturnSignal) {
            r.value
        } finally {
            callStack.removeAt(callStack.lastIndex)
        }
    }

    private suspend fun execBlock(block: Stmt.Block, createScope: Boolean = true) {
        if (createScope) callStack.add(mutableMapOf())
        try {
            for (stmt in block.statements) {
                execStmt(stmt)
            }
        } finally {
            if (createScope) callStack.removeAt(callStack.lastIndex)
        }
    }

    private suspend fun execStmt(stmt: Stmt) {
        if (stopped) throw SimulationStopSignal()
        if (++stmtBudget >= 150) {
            stmtBudget = 0
            cooperativeDelay(1L)
        }
        when (stmt) {
            is Stmt.Empty -> {}
            is Stmt.Block -> execBlock(stmt, createScope = true)
            is Stmt.VarDecl -> execVarDecl(stmt, currentScope())
            is Stmt.ExprStmt -> evalExpr(stmt.expr)
            is Stmt.If -> {
                if (toBool(evalExpr(stmt.cond))) {
                    execStmt(stmt.thenBranch)
                } else if (stmt.elseBranch != null) {
                    execStmt(stmt.elseBranch)
                }
            }
            is Stmt.While -> {
                while (!stopped && toBool(evalExpr(stmt.cond))) {
                    try {
                        execStmt(stmt.body)
                    } catch (_: ContinueSignal) {
                        continue
                    } catch (_: BreakSignal) {
                        break
                    }
                }
            }
            is Stmt.DoWhile -> {
                do {
                    try {
                        execStmt(stmt.body)
                    } catch (_: ContinueSignal) {
                        // check cond
                    } catch (_: BreakSignal) {
                        break
                    }
                } while (!stopped && toBool(evalExpr(stmt.cond)))
            }
            is Stmt.For -> {
                callStack.add(mutableMapOf())
                try {
                    if (stmt.init != null) execStmt(stmt.init)
                    while (!stopped && (stmt.cond == null || toBool(evalExpr(stmt.cond)))) {
                        try {
                            execStmt(stmt.body)
                        } catch (_: ContinueSignal) {
                            // run update
                        } catch (_: BreakSignal) {
                            break
                        }
                        if (stmt.update != null) evalExpr(stmt.update)
                    }
                } finally {
                    callStack.removeAt(callStack.lastIndex)
                }
            }
            is Stmt.Switch -> {
                val target = evalExpr(stmt.expr)
                var matched = false
                try {
                    for (c in stmt.cases) {
                        if (!matched) {
                            if (c.value == null || valuesEqual(target, evalExpr(c.value))) {
                                matched = true
                            }
                        }
                        if (matched) {
                            for (s in c.statements) execStmt(s)
                        }
                    }
                } catch (_: BreakSignal) {
                    // exit switch
                }
            }
            is Stmt.Return -> throw ReturnSignal(stmt.value?.let { evalExpr(it) })
            is Stmt.Break -> throw BreakSignal()
            is Stmt.Continue -> throw ContinueSignal()
        }
    }

    private suspend fun evalExpr(expr: Expr): Any? {
        if (stopped) throw SimulationStopSignal()
        return when (expr) {
            is Expr.IntLit -> expr.value
            is Expr.FloatLit -> expr.value
            is Expr.StringLit -> expr.value
            is Expr.BoolLit -> expr.value
            is Expr.ArrayInit -> expr.elements.map { evalExpr(it) }.toMutableList()
            is Expr.Ident -> lookupVar(expr.name)
            is Expr.Cast -> coerceType(expr.targetType, evalExpr(expr.expr))
            is Expr.Ternary -> if (toBool(evalExpr(expr.cond))) evalExpr(expr.thenExpr) else evalExpr(expr.elseExpr)
            is Expr.Unary -> evalUnary(expr)
            is Expr.Postfix -> evalPostfix(expr)
            is Expr.Binary -> evalBinary(expr)
            is Expr.Assign -> evalAssign(expr)
            is Expr.IndexAccess -> {
                val arr = evalExpr(expr.target)
                val idx = toInt(evalExpr(expr.index))
                if (arr is List<*> && idx in arr.indices) arr[idx]
                else if (arr is String && idx in arr.indices) arr[idx].code.toLong()
                else 0L
            }
            is Expr.MemberAccess -> {
                val target = evalExpr(expr.target)
                when {
                    target is String && expr.member == "length" -> target.length.toLong()
                    else -> 0L
                }
            }
            is Expr.Call -> evalCall(expr)
        }
    }

    private suspend fun evalUnary(expr: Expr.Unary): Any? {
        return when (expr.op) {
            "!" -> !toBool(evalExpr(expr.operand))
            "-" -> {
                val v = evalExpr(expr.operand)
                if (v is Double) -v else -toLong(v)
            }
            "~" -> toLong(evalExpr(expr.operand)).inv()
            "++", "--" -> {
                val delta = if (expr.op == "++") 1L else -1L
                val cur = evalExpr(expr.operand)
                val next = if (cur is Double) cur + delta else toLong(cur) + delta
                writeLValue(expr.operand, next)
                next
            }
            else -> 0L
        }
    }

    private suspend fun evalPostfix(expr: Expr.Postfix): Any? {
        val delta = if (expr.op == "++") 1L else -1L
        val cur = evalExpr(expr.operand)
        val next = if (cur is Double) cur + delta else toLong(cur) + delta
        writeLValue(expr.operand, next)
        return cur
    }

    private suspend fun evalBinary(expr: Expr.Binary): Any? {
        if (expr.op == "&&") {
            return toBool(evalExpr(expr.left)) && toBool(evalExpr(expr.right))
        }
        if (expr.op == "||") {
            return toBool(evalExpr(expr.left)) || toBool(evalExpr(expr.right))
        }
        val l = evalExpr(expr.left)
        val r = evalExpr(expr.right)
        if (expr.op == "+" && (l is String || r is String)) {
            return "${formatValue(l)}${formatValue(r)}"
        }
        val useFloat = l is Double || r is Double
        return when (expr.op) {
            "+" -> if (useFloat) toDouble(l) + toDouble(r) else toLong(l) + toLong(r)
            "-" -> if (useFloat) toDouble(l) - toDouble(r) else toLong(l) - toLong(r)
            "*" -> if (useFloat) toDouble(l) * toDouble(r) else toLong(l) * toLong(r)
            "/" -> {
                val denom = toDouble(r)
                if (denom == 0.0) 0L
                else if (useFloat) toDouble(l) / denom
                else toLong(l) / toLong(r)
            }
            "%" -> {
                val denom = toLong(r)
                if (denom == 0L) 0L else toLong(l) % denom
            }
            "==" -> valuesEqual(l, r)
            "!=" -> !valuesEqual(l, r)
            "<" -> if (useFloat) toDouble(l) < toDouble(r) else toLong(l) < toLong(r)
            "<=" -> if (useFloat) toDouble(l) <= toDouble(r) else toLong(l) <= toLong(r)
            ">" -> if (useFloat) toDouble(l) > toDouble(r) else toLong(l) > toLong(r)
            ">=" -> if (useFloat) toDouble(l) >= toDouble(r) else toLong(l) >= toLong(r)
            "&" -> toLong(l) and toLong(r)
            "|" -> toLong(l) or toLong(r)
            "^" -> toLong(l) xor toLong(r)
            "<<" -> toLong(l) shl toInt(r)
            ">>" -> toLong(l) shr toInt(r)
            else -> 0L
        }
    }

    private suspend fun evalAssign(expr: Expr.Assign): Any? {
        val rhs = evalExpr(expr.value)
        val newVal = if (expr.op == "=") {
            rhs
        } else {
            val cur = evalExpr(expr.target)
            if (cur is String && expr.op == "+=") {
                cur + formatValue(rhs)
            } else {
                val isF = cur is Double || rhs is Double
                when (expr.op) {
                    "+=" -> if (isF) toDouble(cur) + toDouble(rhs) else toLong(cur) + toLong(rhs)
                    "-=" -> if (isF) toDouble(cur) - toDouble(rhs) else toLong(cur) - toLong(rhs)
                    "*=" -> if (isF) toDouble(cur) * toDouble(rhs) else toLong(cur) * toLong(rhs)
                    "/=" -> if (toDouble(rhs) == 0.0) 0L else if (isF) toDouble(cur) / toDouble(rhs) else toLong(cur) / toLong(rhs)
                    "|=" -> toLong(cur) or toLong(rhs)
                    "&=" -> toLong(cur) and toLong(rhs)
                    "^=" -> toLong(cur) xor toLong(rhs)
                    else -> rhs
                }
            }
        }
        writeLValue(expr.target, newVal)
        return newVal
    }

    private suspend fun writeLValue(target: Expr, value: Any?) {
        when (target) {
            is Expr.Ident -> {
                if (!writeAvrRegister(target.name, toLong(value))) {
                    setVar(target.name, value)
                }
            }
            is Expr.IndexAccess -> {
                val arr = evalExpr(target.target)
                val idx = toInt(evalExpr(target.index))
                @Suppress("UNCHECKED_CAST")
                if (arr is MutableList<*> && idx in arr.indices) {
                    (arr as MutableList<Any?>)[idx] = value
                }
            }
            else -> {}
        }
    }

    private suspend fun evalCall(expr: Expr.Call): Any? {
        // Member call: obj.method(args)
        if (expr.callee is Expr.MemberAccess) {
            val member = expr.callee.member
            val targetExpr = expr.callee.target
            if (targetExpr is Expr.Ident && targetExpr.name == "Serial") {
                return evalSerialCall(member, expr.args.map { evalExpr(it) })
            }
            if (targetExpr is Expr.Ident && targetExpr.name == "Wire") {
                hardware.i2cActive = true
                if (member == "beginTransmission" && expr.args.isNotEmpty()) {
                    val addr = toInt(evalExpr(expr.args[0]))
                    hardware.logProtocol("I2C 0x${addr.toString(16)}> TX")
                }
                return 0L
            }
            if (targetExpr is Expr.Ident && targetExpr.name == "EEPROM") {
                val args = expr.args.map { evalExpr(it) }
                return when (member) {
                    "read" -> {
                        val a = toInt(args.getOrNull(0)).coerceIn(0, hardware.eeprom.lastIndex)
                        hardware.eeprom[a].toLong()
                    }
                    "write", "update", "put" -> {
                        val a = toInt(args.getOrNull(0)).coerceIn(0, hardware.eeprom.lastIndex)
                        val v = toInt(args.getOrNull(1)) and 0xFF
                        hardware.eeprom[a] = v
                        0L
                    }
                    "length" -> hardware.eeprom.size.toLong()
                    else -> 0L
                }
            }
            if (targetExpr is Expr.Ident && (targetExpr.name == "WiFi" || targetExpr.name == "Blynk" || targetExpr.name == "IoT")) {
                val args = expr.args.map { evalExpr(it) }
                return when (member) {
                    "begin", "connect" -> {
                        hardware.iotTelemetry["WiFi"] = "Connected"
                        hardware.logProtocol("IoT> WiFi Connected")
                        1L
                    }
                    "virtualWrite", "publish" -> {
                        val key = args.getOrNull(0)?.toString() ?: "V0"
                        val v = formatValue(args.getOrNull(1))
                        hardware.iotTelemetry[key] = v
                        hardware.logProtocol("IoT> $key=$v")
                        0L
                    }
                    "virtualRead", "readSwitch" -> {
                        val vPin = toInt(args.getOrNull(0))
                        if (hardware.virtualSwitches[vPin] == true) 1L else 0L
                    }
                    "status" -> 3L // WL_CONNECTED
                    else -> 0L
                }
            }
            val obj = evalExpr(targetExpr)
            val args = expr.args.map { evalExpr(it) }
            return evalObjMethod(obj, member, args)
        }

        if (expr.callee is Expr.Ident) {
            val name = expr.callee.name
            if (name == "attachInterrupt" && expr.args.size >= 3) {
                val pin = toInt(evalExpr(expr.args[0]))
                val fnName = (expr.args[1] as? Expr.Ident)?.name ?: ""
                val mode = toInt(evalExpr(expr.args[2]))
                if (fnName.isNotEmpty()) {
                    interrupts[pin] = InterruptHook(pin, mode, fnName, hardware.digitalRead(pin) != 0)
                    hardware.logProtocol("IRQ> Pin $pin ($fnName)")
                }
                return 0L
            }
            if (name == "detachInterrupt" && expr.args.isNotEmpty()) {
                interrupts.remove(toInt(evalExpr(expr.args[0])))
                return 0L
            }
            val args = expr.args.map { evalExpr(it) }

            // User-defined function first
            program.functions[name]?.let { fn ->
                return callFunction(fn, args)
            }

            // Built-in Arduino functions
            return when (name) {
                "pinMode" -> {
                    hardware.setPinMode(toInt(args.getOrNull(0)), toInt(args.getOrNull(1)))
                    onSyncState()
                    0L
                }
                "digitalWrite" -> {
                    hardware.digitalWrite(toInt(args.getOrNull(0)), toInt(args.getOrNull(1)))
                    onSyncState()
                    0L
                }
                "analogWrite", "ledcWrite" -> {
                    hardware.analogWrite(toInt(args.getOrNull(0)), toInt(args.getOrNull(1)))
                    onSyncState()
                    0L
                }
                "digitalRead" -> hardware.digitalRead(toInt(args.getOrNull(0))).toLong()
                "analogRead" -> hardware.analogRead(toInt(args.getOrNull(0))).toLong()
                "tone" -> {
                    val pin = toInt(args.getOrNull(0))
                    val freq = toInt(args.getOrNull(1)).coerceAtLeast(100)
                    hardware.tone(pin, freq)
                    onSyncState()
                    val dur = args.getOrNull(2)?.let { toLong(it) }
                    if (dur != null && dur > 0) {
                        cooperativeDelay(dur)
                        hardware.noTone(pin)
                        onSyncState()
                    }
                    0L
                }
                "noTone" -> {
                    hardware.noTone(toInt(args.getOrNull(0)))
                    onSyncState()
                    0L
                }
                "delay" -> {
                    val ms = toLong(args.getOrNull(0)).coerceAtLeast(0L)
                    onSyncState()
                    cooperativeDelay(ms)
                    0L
                }
                "_delay_ms" -> {
                    val ms = toLong(args.getOrNull(0)).coerceAtLeast(0L)
                    onSyncState()
                    cooperativeDelay(ms)
                    0L
                }
                "_delay_us" -> {
                    val us = toLong(args.getOrNull(0)).coerceAtLeast(0L)
                    hardware.virtualMillis += us / 1000L
                    0L
                }
                "_BV" -> 1L shl toInt(args.getOrNull(0)).coerceIn(0, 31)
                "cli" -> {
                    globalInterruptsEnabled = false
                    0L
                }
                "sei" -> {
                    globalInterruptsEnabled = true
                    0L
                }
                "wdt_reset", "wdt_disable", "sleep_enable", "sleep_disable", "sleep_bod_disable" -> 0L
                "wdt_enable" -> {
                    avrRegs["WDTCSR"] = (1L shl 6) or toLong(args.getOrNull(0))
                    0L
                }
                "set_sleep_mode" -> {
                    avrRegs["SMCR"] = (avrRegs["SMCR"] ?: 0L) or ((toLong(args.getOrNull(0)) and 0x07L) shl 1)
                    0L
                }
                "sleep_cpu" -> {
                    val wdt = avrRegs["WDTCSR"] ?: 0L
                    val wdp = (((wdt shr 5) and 1L) shl 3) or (wdt and 0x07L)
                    val sleepMs = when (wdp.toInt()) {
                        0 -> 16L
                        1 -> 32L
                        2 -> 64L
                        3 -> 125L
                        4 -> 250L
                        5 -> 500L
                        6 -> 1000L
                        7 -> 2000L
                        8 -> 4000L
                        9 -> 8000L
                        else -> 1000L
                    }
                    onSyncState()
                    cooperativeDelay(sleepMs)
                    if (globalInterruptsEnabled && (wdt and (1L shl 6)) != 0L) {
                        program.functions["ISR_WDT_vect"]?.let { callFunction(it, emptyList()) }
                    }
                    0L
                }
                "delayMicroseconds" -> {
                    val us = toLong(args.getOrNull(0)).coerceAtLeast(0L)
                    hardware.virtualMillis += us / 1000L
                    0L
                }
                "millis" -> hardware.virtualMillis
                "micros" -> hardware.virtualMillis * 1000L
                "digitalPinToInterrupt" -> toLong(args.getOrNull(0))
                "pulseIn" -> {
                    val pin = toInt(args.getOrNull(0))
                    val pinName = hardware.resolvePinName(pin)
                    val dist = hardware.ultrasonicByPin[pinName] ?: hardware.ultrasonicDistanceCm
                    (dist * 58.2f).toLong().coerceIn(100L, 25000L)
                }
                "map" -> {
                    val x = toLong(args.getOrNull(0))
                    val inMin = toLong(args.getOrNull(1))
                    val inMax = toLong(args.getOrNull(2))
                    val outMin = toLong(args.getOrNull(3))
                    val outMax = toLong(args.getOrNull(4))
                    val denom = inMax - inMin
                    if (denom == 0L) outMin else (x - inMin) * (outMax - outMin) / denom + outMin
                }
                "constrain" -> {
                    val x = toDouble(args.getOrNull(0))
                    val a = toDouble(args.getOrNull(1))
                    val b = toDouble(args.getOrNull(2))
                    x.coerceIn(minOf(a, b), maxOf(a, b))
                }
                "min" -> minOf(toDouble(args.getOrNull(0)), toDouble(args.getOrNull(1)))
                "max" -> maxOf(toDouble(args.getOrNull(0)), toDouble(args.getOrNull(1)))
                "abs" -> {
                    val v = args.getOrNull(0)
                    if (v is Double) abs(v) else abs(toLong(v))
                }
                "pow" -> toDouble(args.getOrNull(0)).pow(toDouble(args.getOrNull(1)))
                "sqrt" -> sqrt(toDouble(args.getOrNull(0)).coerceAtLeast(0.0))
                "sin" -> sin(toDouble(args.getOrNull(0)))
                "cos" -> cos(toDouble(args.getOrNull(0)))
                "random" -> {
                    if (args.size >= 2) {
                        val minV = toLong(args[0])
                        val maxV = toLong(args[1])
                        if (maxV > minV) Random.nextLong(minV, maxV) else minV
                    } else {
                        val maxV = toLong(args.getOrNull(0)).coerceAtLeast(1L)
                        Random.nextLong(0L, maxV)
                    }
                }
                "String" -> formatValue(args.getOrNull(0))
                "int" -> toLong(args.getOrNull(0))
                "float" -> toDouble(args.getOrNull(0))
                else -> 0L
            }
        }
        return 0L
    }

    private fun evalSerialCall(method: String, args: List<Any?>): Any? {
        return when (method) {
            "begin" -> 0L
            "print" -> {
                hardware.emitSerial(formatSerialArg(args))
                0L
            }
            "println" -> {
                hardware.emitSerial(formatSerialArg(args) + "\n")
                0L
            }
            "available" -> hardware.serialAvailable().toLong()
            "read" -> hardware.serialRead().toLong()
            "readString", "readStringUntil" -> hardware.serialReadString()
            else -> 0L
        }
    }

    private fun formatSerialArg(args: List<Any?>): String {
        if (args.isEmpty()) return ""
        val v = args[0]
        if (args.size >= 2 && v is Double) {
            val decimals = toInt(args[1]).coerceIn(0, 6)
            return "%.${decimals}f".format(v)
        }
        return formatValue(v)
    }

    private suspend fun evalObjMethod(obj: Any?, method: String, args: List<Any?>): Any? {
        return when (obj) {
            is RuntimeObj.StepperObj -> when (method) {
                "setSpeed" -> {
                    obj.rpm = toInt(args.getOrNull(0)).coerceIn(1, 60)
                    0L
                }
                "step" -> {
                    val totalSteps = toInt(args.getOrNull(0))
                    val dir = if (totalSteps >= 0) 1 else -1
                    val absSteps = abs(totalSteps)
                    val msPerStep = (60_000.0 / (obj.rpm.coerceAtLeast(1) * obj.stepsPerRev)).coerceAtLeast(0.5)
                    val degPerStep = 360f / obj.stepsPerRev.toFloat()
                    val chunk = 16
                    var done = 0
                    while (done < absSteps && !stopped) {
                        val stepCount = minOf(chunk, absSteps - done)
                        // Negative sign matches clockwise top-down UI indicator in Wokwi
                        obj.currentAngle -= dir * stepCount * degPerStep
                        hardware.stepperAngles[obj.name] = obj.currentAngle
                        done += stepCount
                        onSyncState()
                        cooperativeDelay((stepCount * msPerStep).roundToInt().toLong().coerceAtLeast(10L))
                    }
                    0L
                }
                else -> 0L
            }
            is RuntimeObj.ServoObj -> when (method) {
                "attach" -> {
                    obj.attachedPin = toInt(args.getOrNull(0))
                    val pinName = hardware.resolvePinName(obj.attachedPin)
                    hardware.servoAngles[pinName] = obj.angle
                    onSyncState()
                    0L
                }
                "write" -> {
                    obj.angle = toDouble(args.getOrNull(0)).toFloat().coerceIn(0f, 180f)
                    if (obj.attachedPin >= 0) {
                        val pinName = hardware.resolvePinName(obj.attachedPin)
                        hardware.servoAngles[pinName] = obj.angle
                        onSyncState()
                    }
                    0L
                }
                "read" -> obj.angle.toLong()
                else -> 0L
            }
            is RuntimeObj.LcdObj -> when (method) {
                "begin", "init" -> {
                    hardware.lcdClear()
                    onSyncState()
                    0L
                }
                "backlight" -> {
                    hardware.lcdState = hardware.lcdState.copy(backlight = true)
                    onSyncState()
                    0L
                }
                "noBacklight" -> {
                    hardware.lcdState = hardware.lcdState.copy(backlight = false)
                    onSyncState()
                    0L
                }
                "clear" -> {
                    hardware.lcdClear()
                    onSyncState()
                    0L
                }
                "setCursor" -> {
                    hardware.lcdSetCursor(toInt(args.getOrNull(0)), toInt(args.getOrNull(1)))
                    0L
                }
                "print" -> {
                    hardware.lcdPrint(formatSerialArg(args))
                    onSyncState()
                    0L
                }
                else -> 0L
            }
            is RuntimeObj.OledObj -> when (method) {
                "begin", "init" -> {
                    if (obj.isColorTft) {
                        hardware.spiActive = true
                        hardware.oledBegin(width = 240, height = 320, defaultBgArgb = 0xFF0A192FL, defaultFgArgb = 0xFFFFFFFFL)
                    } else {
                        hardware.oledBegin(width = 128, height = 64)
                    }
                    onSyncState()
                    true
                }
                "clearDisplay", "fillScreen" -> {
                    val bgArgb = if (obj.isColorTft && args.isNotEmpty()) decodeDisplayColor(args[0], true) else null
                    hardware.oledClear(bgArgb)
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "setCursor" -> {
                    hardware.oledSetCursor(toInt(args.getOrNull(0)), toInt(args.getOrNull(1)))
                    0L
                }
                "setTextSize" -> {
                    hardware.oledSetTextSize(toInt(args.getOrNull(0)))
                    0L
                }
                "setTextColor" -> {
                    if (obj.isColorTft && args.isNotEmpty()) {
                        hardware.oledSetTextColor(decodeDisplayColor(args[0], true))
                    }
                    0L
                }
                "setRotation" -> {
                    if (obj.isColorTft) {
                        val rot = toInt(args.getOrNull(0)) % 4
                        if (rot == 1 || rot == 3) hardware.oledSetSize(320, 240)
                        else hardware.oledSetSize(240, 320)
                    }
                    0L
                }
                "setContrast" -> 0L
                "print" -> {
                    hardware.oledPrint(formatSerialArg(args), newline = false)
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "println" -> {
                    hardware.oledPrint(formatSerialArg(args), newline = true)
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "drawRect", "fillRect" -> {
                    val c = args.getOrNull(4)?.let { decodeDisplayColor(it, obj.isColorTft) }
                    hardware.oledAddShape(
                        OledDrawCmd.Rect(
                            toInt(args.getOrNull(0)),
                            toInt(args.getOrNull(1)),
                            toInt(args.getOrNull(2)),
                            toInt(args.getOrNull(3)),
                            filled = method == "fillRect",
                            colorArgb = c
                        )
                    )
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "drawRoundRect", "fillRoundRect" -> {
                    val c = args.getOrNull(5)?.let { decodeDisplayColor(it, obj.isColorTft) }
                    hardware.oledAddShape(
                        OledDrawCmd.Rect(
                            toInt(args.getOrNull(0)),
                            toInt(args.getOrNull(1)),
                            toInt(args.getOrNull(2)),
                            toInt(args.getOrNull(3)),
                            filled = method == "fillRoundRect",
                            colorArgb = c
                        )
                    )
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "drawCircle", "fillCircle" -> {
                    val c = args.getOrNull(3)?.let { decodeDisplayColor(it, obj.isColorTft) }
                    hardware.oledAddShape(
                        OledDrawCmd.Circle(
                            toInt(args.getOrNull(0)),
                            toInt(args.getOrNull(1)),
                            toInt(args.getOrNull(2)),
                            filled = method == "fillCircle",
                            colorArgb = c
                        )
                    )
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "drawLine" -> {
                    val c = args.getOrNull(4)?.let { decodeDisplayColor(it, obj.isColorTft) }
                    hardware.oledAddShape(
                        OledDrawCmd.Line(
                            toInt(args.getOrNull(0)),
                            toInt(args.getOrNull(1)),
                            toInt(args.getOrNull(2)),
                            toInt(args.getOrNull(3)),
                            colorArgb = c
                        )
                    )
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "drawPixel" -> {
                    val c = args.getOrNull(2)?.let { decodeDisplayColor(it, obj.isColorTft) }
                    hardware.oledAddShape(
                        OledDrawCmd.Pixel(
                            toInt(args.getOrNull(0)),
                            toInt(args.getOrNull(1)),
                            colorArgb = c
                        )
                    )
                    if (obj.autoFlush) { hardware.oledDisplay(); onSyncState() }
                    0L
                }
                "display" -> {
                    hardware.oledDisplay()
                    onSyncState()
                    0L
                }
                else -> 0L
            }
            is RuntimeObj.Tm1637Obj -> when (method) {
                "clear" -> {
                    hardware.tm1637Text = "    "
                    onSyncState()
                    0L
                }
                "showNumberDec", "showNumberDecEx" -> {
                    val num = toInt(args.getOrNull(0)).coerceIn(-999, 9999)
                    hardware.tm1637Text = num.toString().padStart(4, ' ')
                    onSyncState()
                    0L
                }
                else -> 0L
            }
            is RuntimeObj.NeoPixelObj -> when (method) {
                "begin" -> 0L
                "clear" -> {
                    hardware.clearNeoPixels()
                    0L
                }
                "Color" -> {
                    val r = toInt(args.getOrNull(0)).coerceIn(0, 255)
                    val g = toInt(args.getOrNull(1)).coerceIn(0, 255)
                    val b = toInt(args.getOrNull(2)).coerceIn(0, 255)
                    ((0xFF shl 24) or (r shl 16) or (g shl 8) or b).toLong()
                }
                "setPixelColor" -> {
                    val idx = toInt(args.getOrNull(0))
                    val rgb = if (args.size >= 4) {
                        val r = toInt(args[1]).coerceIn(0, 255)
                        val g = toInt(args[2]).coerceIn(0, 255)
                        val b = toInt(args[3]).coerceIn(0, 255)
                        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    } else {
                        val c = toLong(args.getOrNull(1)).toInt()
                        c or (0xFF shl 24)
                    }
                    hardware.setNeoPixel(idx, rgb)
                    0L
                }
                "show" -> {
                    hardware.showNeoPixels()
                    onSyncState()
                    0L
                }
                "numPixels" -> obj.count.toLong()
                else -> 0L
            }
            is RuntimeObj.DotMatrixObj -> when (method) {
                "clearDisplay" -> {
                    hardware.clearMatrix()
                    onSyncState()
                    0L
                }
                "setLed" -> {
                    hardware.setMatrixLed(toInt(args.getOrNull(1)), toInt(args.getOrNull(2)), toBool(args.getOrNull(3)))
                    onSyncState()
                    0L
                }
                "setRow" -> {
                    hardware.setMatrixRow(toInt(args.getOrNull(1)), toInt(args.getOrNull(2)))
                    onSyncState()
                    0L
                }
                else -> 0L
            }
            is RuntimeObj.DhtObj -> when (method) {
                "begin" -> 0L
                "readTemperature" -> hardware.dhtTempC.toDouble()
                "readHumidity" -> hardware.dhtHumidity.toDouble()
                else -> 0.0
            }
            is RuntimeObj.BmpObj -> when (method) {
                "begin" -> { hardware.i2cActive = true; true }
                "readPressure" -> { hardware.i2cActive = true; (hardware.pressureKpa * 1000.0).toDouble() }
                "readTemperature" -> hardware.dhtTempC.toDouble()
                "readAltitude" -> 44330.0 * (1.0 - (hardware.pressureKpa / 101.325).pow(0.1903))
                else -> 0.0
            }
            is String -> when (method) {
                "length" -> obj.length.toLong()
                "toInt" -> obj.trim().toLongOrNull() ?: 0L
                "toFloat" -> obj.trim().toDoubleOrNull() ?: 0.0
                "trim" -> obj.trim()
                "toUpperCase" -> obj.uppercase()
                "toLowerCase" -> obj.lowercase()
                "indexOf" -> obj.indexOf(args.getOrNull(0)?.toString() ?: "").toLong()
                else -> 0L
            }
            else -> 0L
        }
    }

    private suspend fun cooperativeDelay(ms: Long) {
        if (stopped) throw SimulationStopSignal()
        onDelayStep(ms)
        hardware.virtualMillis += ms
        pollInterrupts()
        if (stopped) throw SimulationStopSignal()
    }

    private suspend fun pollInterrupts() {
        if (interrupts.isEmpty() || stopped) return
        for (hook in interrupts.values.toList()) {
            val cur = hardware.digitalRead(hook.pin) != 0
            val triggered = when (hook.mode) {
                3 -> !hook.lastState && cur // RISING
                2 -> hook.lastState && !cur // FALLING
                else -> hook.lastState != cur // CHANGE
            }
            hook.lastState = cur
            if (triggered) {
                program.functions[hook.fnName]?.let { callFunction(it, emptyList()) }
            }
        }
    }

    private fun currentScope(): MutableMap<String, Any?> =
        callStack.lastOrNull() ?: globalEnv

    private fun lookupVar(name: String): Any? {
        readAvrRegister(name)?.let { return it }
        for (i in callStack.lastIndex downTo 0) {
            if (callStack[i].containsKey(name)) return callStack[i][name]
        }
        return globalEnv[name] ?: 0L
    }

    private fun readAvrRegister(name: String): Long? = when (name) {
        "UCSR0A" -> (avrRegs["UCSR0A"] ?: 0L) or (1L shl 5) or (1L shl 6)
        "TWCR" -> (avrRegs["TWCR"] ?: 0L) or (1L shl 7)
        "ADMUX", "ADCSRA", "ADCL", "ADCH", "ADC", "ADCW",
        "UCSR0B", "UCSR0C", "UBRR0H", "UBRR0L", "UDR0",
        "TWBR", "TWSR", "TWDR",
        "WDTCSR", "MCUSR", "SMCR", "PRR",
        "DDRB", "PORTB", "PINB", "DDRD", "PORTD", "PIND", "DDRC", "PORTC", "PINC" ->
            avrRegs[name] ?: 0L
        else -> null
    }

    private fun writeAvrRegister(name: String, value: Long): Boolean {
        val masked = value and 0xFFL
        when (name) {
            "DDRB" -> {
                avrRegs["DDRB"] = masked
                for (bit in 0..5) {
                    if ((masked and (1L shl bit)) != 0L) hardware.setPinMode(8 + bit, 1)
                }
                return true
            }
            "PORTB" -> {
                avrRegs["PORTB"] = masked
                for (bit in 0..5) {
                    val isHigh = if ((masked and (1L shl bit)) != 0L) 1 else 0
                    hardware.digitalWrite(8 + bit, isHigh)
                }
                onSyncState()
                return true
            }
            "DDRD" -> {
                avrRegs["DDRD"] = masked
                for (bit in 2..7) {
                    if ((masked and (1L shl bit)) != 0L) hardware.setPinMode(bit, 1)
                }
                return true
            }
            "PORTD" -> {
                avrRegs["PORTD"] = masked
                for (bit in 2..7) {
                    val isHigh = if ((masked and (1L shl bit)) != 0L) 1 else 0
                    hardware.digitalWrite(bit, isHigh)
                }
                onSyncState()
                return true
            }
            "ADMUX" -> {
                avrRegs["ADMUX"] = masked
                return true
            }
            "ADCSRA" -> {
                var next = masked
                // ADSC (bit 6) starts ADC conversion if ADEN (bit 7) is enabled
                if ((masked and (1L shl 7)) != 0L && (masked and (1L shl 6)) != 0L) {
                    val mux = ((avrRegs["ADMUX"] ?: 0L) and 0x07L).toInt()
                    val adcSample = hardware.analogRead(14 + mux).coerceIn(0, 1023).toLong()
                    avrRegs["ADC"] = adcSample
                    avrRegs["ADCW"] = adcSample
                    avrRegs["ADCL"] = adcSample and 0xFFL
                    avrRegs["ADCH"] = (adcSample shr 8) and 0x03L
                    next = (masked and (1L shl 6).inv()) or (1L shl 4) // Clear ADSC, set ADIF
                }
                avrRegs["ADCSRA"] = next
                return true
            }
            "UDR0" -> {
                val b = (value and 0xFFL).toInt()
                avrRegs["UDR0"] = b.toLong()
                if (uartTxPacketBuf.isNotEmpty() || b == 0xAA) {
                    uartTxPacketBuf.add(b)
                    if (uartTxPacketBuf.size == 8) {
                        val hex = uartTxPacketBuf.joinToString(" ") { "%02X".format(it) }
                        val pressKpa = (uartTxPacketBuf[2] shl 8) or uartTxPacketBuf[3]
                        val flags = uartTxPacketBuf[4]
                        val seq = uartTxPacketBuf[5]
                        hardware.emitSerial("[UART 8B] $hex | P=${pressKpa}kPa Flg=0x%02X Seq=$seq\n".format(flags))
                        hardware.logProtocol("UART0> 8B PKT #$seq (${pressKpa}kPa)")
                        uartTxPacketBuf.clear()
                    }
                } else if (b == '\n'.code || b == '\r'.code || b in 0x20..0x7E) {
                    hardware.emitSerial(b.toChar().toString())
                }
                return true
            }
            "TWBR", "TWSR", "TWDR" -> {
                avrRegs[name] = masked
                return true
            }
            "TWCR" -> {
                avrRegs["TWCR"] = masked or (1L shl 7)
                if ((masked and (1L shl 7)) != 0L && (masked and (1L shl 2)) != 0L) {
                    val isStart = (masked and (1L shl 5)) != 0L
                    val isStop = (masked and (1L shl 4)) != 0L
                    when {
                        isStart -> {
                            twiBuf.clear()
                            avrRegs["TWSR"] = 0x08L
                        }
                        isStop -> {
                            flushTwiFrame()
                            twiBuf.clear()
                            avrRegs["TWSR"] = 0xF8L
                        }
                        else -> {
                            val b = (avrRegs["TWDR"] ?: 0L).toInt() and 0xFF
                            twiBuf.add(b)
                            avrRegs["TWSR"] = if (twiBuf.size == 1) 0x18L else 0x28L
                        }
                    }
                }
                return true
            }
            "UCSR0A", "UCSR0B", "UCSR0C", "UBRR0H", "UBRR0L",
            "WDTCSR", "MCUSR", "SMCR", "PRR", "DDRC", "PORTC" -> {
                avrRegs[name] = masked
                return true
            }
            else -> return false
        }
    }

    private fun flushTwiFrame() {
        if (twiBuf.size < 2) return
        val addr = twiBuf[0]
        if (addr != 0x78 && addr != 0x7A) return // SSD1306 I2C 0x3C / 0x3D write address
        hardware.i2cActive = true
        val ctrl = twiBuf[1]
        if (ctrl == 0x00) {
            var i = 2
            while (i < twiBuf.size) {
                val cmd = twiBuf[i++]
                when (cmd) {
                    0x20 -> if (i < twiBuf.size) ssdMemMode = twiBuf[i++] and 0x03
                    0x21 -> if (i + 1 < twiBuf.size) {
                        ssdColStart = twiBuf[i++].coerceIn(0, 127)
                        ssdColEnd = twiBuf[i++].coerceIn(0, 127)
                        ssdCurCol = ssdColStart
                    }
                    0x22 -> if (i + 1 < twiBuf.size) {
                        ssdPageStart = twiBuf[i++].coerceIn(0, 7)
                        ssdPageEnd = twiBuf[i++].coerceIn(0, 7)
                        ssdCurPage = ssdPageStart
                    }
                    0x8D, 0xD5, 0xA8, 0xD3, 0xDA, 0x81, 0xD9, 0xDB -> if (i < twiBuf.size) i++
                    0xAF -> hardware.oledBegin(128, 64)
                    0xAE -> {
                        hardware.oledClear()
                        hardware.oledDisplay()
                        onSyncState()
                    }
                    in 0x00..0x0F -> ssdCurCol = (ssdCurCol and 0xF0) or (cmd and 0x0F)
                    in 0x10..0x1F -> ssdCurCol = (ssdCurCol and 0x0F) or ((cmd and 0x0F) shl 4)
                    in 0xB0..0xB7 -> ssdCurPage = cmd and 0x07
                }
            }
        } else if (ctrl == 0x40) {
            for (k in 2 until twiBuf.size) {
                val p = ssdCurPage.coerceIn(0, 7)
                val c = ssdCurCol.coerceIn(0, 127)
                ssd1306Ram[p * 128 + c] = twiBuf[k] and 0xFF
                ssdCurCol++
                if (ssdCurCol > ssdColEnd || ssdCurCol > 127) {
                    ssdCurCol = ssdColStart
                    if (ssdMemMode != 2) {
                        ssdCurPage++
                        if (ssdCurPage > ssdPageEnd || ssdCurPage > 7) {
                            ssdCurPage = ssdPageStart
                        }
                    }
                }
            }
            flushSsd1306ToOled()
        }
    }

    private fun flushSsd1306ToOled() {
        hardware.oledClear()
        for (y in 0 until 64) {
            val page = y ushr 3
            val bitMask = 1 shl (y and 7)
            val rowOffset = page * 128
            var runStart = -1
            for (x in 0 until 128) {
                val on = (ssd1306Ram[rowOffset + x] and bitMask) != 0
                if (on && runStart < 0) {
                    runStart = x
                } else if (!on && runStart >= 0) {
                    hardware.oledAddShape(OledDrawCmd.Rect(runStart, y, x - runStart, 1, filled = true))
                    runStart = -1
                }
            }
            if (runStart >= 0) {
                hardware.oledAddShape(OledDrawCmd.Rect(runStart, y, 128 - runStart, 1, filled = true))
            }
        }
        hardware.oledDisplay()
        onSyncState()
    }

    private fun setVar(name: String, value: Any?) {
        for (i in callStack.lastIndex downTo 0) {
            if (callStack[i].containsKey(name)) {
                callStack[i][name] = value
                return
            }
        }
        globalEnv[name] = value
    }

    private fun toLong(v: Any?): Long = when (v) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is Boolean -> if (v) 1L else 0L
        is String -> v.toLongOrNull() ?: 0L
        else -> 0L
    }

    private fun toInt(v: Any?): Int = toLong(v).toInt()

    private fun decodeDisplayColor(v: Any?, isColorTft: Boolean): Long? {
        if (!isColorTft) {
            val c = toLong(v)
            return if (c == 0L) 0xFF0A192FL else null
        }
        val raw = toLong(v)
        if (raw == 1L) return 0xFFFFFFFFL
        if (raw > 0xFFFFL) return raw or 0xFF000000L
        val r = (((raw shr 11) and 0x1FL) * 255L) / 31L
        val g = (((raw shr 5) and 0x3FL) * 255L) / 63L
        val b = ((raw and 0x1FL) * 255L) / 31L
        return 0xFF000000L or (r shl 16) or (g shl 8) or b
    }

    private fun toDouble(v: Any?): Double = when (v) {
        is Double -> v
        is Float -> v.toDouble()
        is Long -> v.toDouble()
        is Int -> v.toDouble()
        is Boolean -> if (v) 1.0 else 0.0
        is String -> v.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }

    private fun toBool(v: Any?): Boolean = when (v) {
        is Boolean -> v
        is Long -> v != 0L
        is Int -> v != 0
        is Double -> v != 0.0
        is String -> v.isNotEmpty()
        else -> v != null
    }

    private fun valuesEqual(a: Any?, b: Any?): Boolean {
        if (a is String || b is String) return formatValue(a) == formatValue(b)
        if (a is Double || b is Double) return abs(toDouble(a) - toDouble(b)) < 1e-9
        return toLong(a) == toLong(b)
    }

    private fun formatValue(v: Any?): String = when (v) {
        null -> ""
        is Double -> {
            if (v % 1.0 == 0.0) String.format("%.2f", v) else String.format("%.2f", v)
        }
        else -> v.toString()
    }
}
