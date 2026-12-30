package com.example.mycompose.simulator.engine

import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.WireConnection
import kotlin.math.abs

/**
 * Interactive user-adjustable input states on components during a live simulation.
 */
data class ComponentInputState(
    val pressed: Boolean = false,       // Pushbutton / Touch / Shake
    val switchOn: Boolean = false,      // Slide switch / Flame / Obstacle / Magnet
    val analogLevel: Float = 0.5f,      // 0f..1f for Pot, LDR, MQ2, Soil, Rain, Sound, Pressure
    val analogLevelY: Float = 0.5f,     // Second axis (Joystick Y / IMU pitch)
    val distanceCm: Float = 85f,        // HC-SR04 Ultrasonic (2..400 cm)
    val motionDetected: Boolean = false,// PIR sensor
    val tempC: Float = 24.5f,           // DHT22 / NTC / DS18B20 temperature
    val humidity: Float = 52f,          // DHT22 humidity
    val cameraSceneIndex: Int = 0,      // Camera viewfinder simulated scene
    val rfidTagActive: Boolean = false, // MFRC522 RFID tag tap
    val airLeak: Boolean = false,       // Air pressure leak / release hiss
    val lastKeyPressed: String = ""     // 4x4 Keypad
)

/**
 * Computed output visuals for components on the canvas.
 */
data class ComponentOutputState(
    val ledBrightness: Float = 0f,
    val rgbRed: Float = 0f,
    val rgbGreen: Float = 0f,
    val rgbBlue: Float = 0f,
    val buzzerActive: Boolean = false,
    val buzzerFreqHz: Int = 0,
    val relayActive: Boolean = false,
    val servoAngle: Float = 90f,
    val stepperAngle: Float = 0f,
    val lcdState: LcdState = LcdState(),
    val oledState: OledState = OledState(),
    val sevenSegMask: Int = 0,
    val barGraphLevels: List<Boolean> = List(10) { false },
    val neoPixelColors: List<Int> = List(12) { 0 },
    val dotMatrixRows: List<Int> = List(8) { 0 },
    val tm1637Text: String = "0000",
    val cameraActive: Boolean = false,
    val cameraFlashOn: Boolean = false,
    val cameraSceneIndex: Int = 0,
    val airFlowActive: Boolean = false,
    val airFlowLevel: Float = 0f,
    val motorRpm: Float = 0f,
    val logicOutputHigh: Boolean = false
)

data class SimulationSnapshot(
    val virtualMillis: Long = 0L,
    val outputs: Map<String, ComponentOutputState> = emptyMap(),
    val boardBuiltinLed: Boolean = false,
    val boardTxActive: Boolean = false,
    val pinVoltages: Map<String, Float> = emptyMap(),
    val pinPwmDuty: Map<String, Int> = emptyMap(),
    val totalCurrentMa: Float = 0f,
    val safetyWarnings: List<String> = emptyList(),
    val i2cActive: Boolean = false,
    val spiActive: Boolean = false,
    val protocolEvents: List<String> = emptyList(),
    val iotTelemetry: Map<String, String> = emptyMap()
)

/**
 * Resolves electrical nets across wires, resistors, and switches, then synchronizes
 * analog/digital sensor inputs into HardwareBridge and output states back to UI.
 */
object CircuitSolver {

    private data class NodeRef(val partId: String, val pin: String)

    fun solve(
        diagram: CircuitDiagram,
        hardware: HardwareBridge,
        inputs: Map<String, ComponentInputState>
    ): SimulationSnapshot {
        val partMap = diagram.parts.associateBy { it.id }
        val parent = mutableMapOf<NodeRef, NodeRef>()

        fun find(n: NodeRef): NodeRef {
            val p = parent.getOrPut(n) { n }
            if (p == n) return n
            val root = find(p)
            parent[n] = root
            return root
        }

        fun union(a: NodeRef, b: NodeRef) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) parent[ra] = rb
        }

        // 1. Wire connections
        for (w in diagram.wires) {
            union(
                NodeRef(w.fromPartId, canonicalPin(partMap[w.fromPartId], w.fromPin)),
                NodeRef(w.toPartId, canonicalPin(partMap[w.toPartId], w.toPin))
            )
        }

        // 2. Internal component bridges
        for (part in diagram.parts) {
            when (part.type) {
                ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_MEGA -> {
                    union(NodeRef(part.id, "GND.1"), NodeRef(part.id, "GND.2"))
                    union(NodeRef(part.id, "GND.1"), NodeRef(part.id, "GND.3"))
                }
                ComponentType.ARDUINO_NANO, ComponentType.ESP32_DEVKIT -> {
                    union(NodeRef(part.id, "GND.1"), NodeRef(part.id, "GND.2"))
                }
                ComponentType.ESP32_CAM -> {
                    union(NodeRef(part.id, "GND.1"), NodeRef(part.id, "GND.2"))
                    union(NodeRef(part.id, "GND.1"), NodeRef(part.id, "GND.3"))
                }
                ComponentType.RASPBERRY_PI_PICO, ComponentType.RASPBERRY_PI_4 -> {
                    for (g in 1..8) union(NodeRef(part.id, "GND.1"), NodeRef(part.id, "GND.$g"))
                    if (part.type == ComponentType.RASPBERRY_PI_4) {
                        union(NodeRef(part.id, "5V.1"), NodeRef(part.id, "5V.2"))
                        union(NodeRef(part.id, "3.3V.1"), NodeRef(part.id, "3.3V.2"))
                    }
                }
                ComponentType.RESISTOR -> {
                    union(NodeRef(part.id, "1"), NodeRef(part.id, "2"))
                }
                ComponentType.PUSHBUTTON -> {
                    union(NodeRef(part.id, "1.l"), NodeRef(part.id, "1.r"))
                    union(NodeRef(part.id, "2.l"), NodeRef(part.id, "2.r"))
                    if (inputs[part.id]?.pressed == true) {
                        union(NodeRef(part.id, "1.l"), NodeRef(part.id, "2.l"))
                    }
                }
                ComponentType.SLIDE_SWITCH -> {
                    if (inputs[part.id]?.switchOn == true) union(NodeRef(part.id, "2"), NodeRef(part.id, "3"))
                    else union(NodeRef(part.id, "2"), NodeRef(part.id, "1"))
                }
                ComponentType.DIP_SWITCH_8 -> {
                    if (inputs[part.id]?.switchOn == true) {
                        for (i in 1..8) union(NodeRef(part.id, "A$i"), NodeRef(part.id, "B$i"))
                    }
                }
                ComponentType.BREADBOARD -> {
                    // Horizontal power rails + vertical 5-hole terminal columns
                    for (c in 2..10) {
                        union(NodeRef(part.id, "tp.1"), NodeRef(part.id, "tp.$c"))
                        union(NodeRef(part.id, "tn.1"), NodeRef(part.id, "tn.$c"))
                        union(NodeRef(part.id, "bp.1"), NodeRef(part.id, "bp.$c"))
                        union(NodeRef(part.id, "bn.1"), NodeRef(part.id, "bn.$c"))
                    }
                    for (c in 1..10) {
                        union(NodeRef(part.id, "b.$c"), NodeRef(part.id, "e.$c"))
                        union(NodeRef(part.id, "f.$c"), NodeRef(part.id, "j.$c"))
                    }
                }
                else -> {}
            }
        }

        val netVoltage = mutableMapOf<NodeRef, Double>()
        val netIsGround = mutableSetOf<NodeRef>()
        val netFreq = mutableMapOf<NodeRef, Int>()

        // Power from external Batteries (3V, 5V, 9V, 12V)
        for (part in diagram.parts) {
            if (part.type in setOf(
                    ComponentType.BATTERY_3V,
                    ComponentType.BATTERY_5V,
                    ComponentType.BATTERY_9V,
                    ComponentType.BATTERY_12V
                )
            ) {
                val gndRoot = find(NodeRef(part.id, "GND"))
                netIsGround.add(gndRoot)
                netVoltage[gndRoot] = 0.0
                netVoltage[find(NodeRef(part.id, "VCC"))] = 1.0
            }
        }

        val board = diagram.parts.firstOrNull {
            it.type in setOf(
                ComponentType.ARDUINO_UNO,
                ComponentType.ARDUINO_NANO,
                ComponentType.ARDUINO_MEGA,
                ComponentType.ESP32_DEVKIT,
                ComponentType.ESP32_CAM,
                ComponentType.RASPBERRY_PI_PICO,
                ComponentType.RASPBERRY_PI_4
            )
        }

        val boardPinsByNet = mutableMapOf<NodeRef, MutableList<String>>()
        if (board != null) {
            val powerPins = listOf("5V", "5V.1", "5V.2", "3.3V", "3.3V.1", "3.3V.2", "3V3", "VIN", "VCC", "VBUS", "VSYS")
            for (p in powerPins) {
                netVoltage[find(NodeRef(board.id, p))] = 1.0
            }
            val gndRoot = find(NodeRef(board.id, "GND.1"))
            netIsGround.add(gndRoot)
            netVoltage[gndRoot] = 0.0

            for (pinSpec in board.getPins()) {
                val cPin = canonicalPin(board, pinSpec.id)
                if (cPin in powerPins || cPin.startsWith("GND") || cPin.startsWith("RESET") || cPin == "REF" || cPin == "EN" || cPin == "RUN" || cPin == "3V3_EN" || cPin == "ADC_VREF") continue
                boardPinsByNet.getOrPut(find(NodeRef(board.id, cPin))) { mutableListOf() }.add(cPin)
                val mode = hardware.pinModes[cPin]
                if (mode == "OUTPUT" || hardware.pwmOut.containsKey(cPin) || hardware.digitalOut.containsKey(cPin)) {
                    val pwm = hardware.pwmOut[cPin]
                    val dig = hardware.digitalOut[cPin]
                    val v = when {
                        pwm != null -> pwm / 255.0
                        dig == true -> 1.0
                        dig == false -> 0.0
                        else -> null
                    }
                    if (v != null) {
                        netVoltage[find(NodeRef(board.id, cPin))] = v
                    }
                }
                hardware.tonePins[cPin]?.let { f ->
                    netFreq[find(NodeRef(board.id, cPin))] = f
                }
            }
        }

        // Sensor active outputs into nets & HardwareBridge
        for (part in diagram.parts) {
            val inp = inputs[part.id] ?: ComponentInputState()
            when (part.type) {
                ComponentType.POTENTIOMETER -> {
                    netVoltage[find(NodeRef(part.id, "SIG"))] = inp.analogLevel.toDouble()
                }
                ComponentType.ANALOG_JOYSTICK -> {
                    netVoltage[find(NodeRef(part.id, "HORZ"))] = inp.analogLevel.toDouble()
                    netVoltage[find(NodeRef(part.id, "VERT"))] = inp.analogLevelY.toDouble()
                    netVoltage[find(NodeRef(part.id, "SEL"))] = if (inp.pressed) 0.0 else 1.0
                }
                ComponentType.ROTARY_ENCODER -> {
                    netVoltage[find(NodeRef(part.id, "SW"))] = if (inp.pressed) 0.0 else 1.0
                    netVoltage[find(NodeRef(part.id, "CLK"))] = if (inp.analogLevel > 0.5f) 1.0 else 0.0
                    netVoltage[find(NodeRef(part.id, "DT"))] = if (inp.analogLevelY > 0.5f) 1.0 else 0.0
                }
                ComponentType.LDR_SENSOR, ComponentType.SOIL_MOISTURE,
                ComponentType.RAIN_SENSOR, ComponentType.SOUND_SENSOR -> {
                    netVoltage[find(NodeRef(part.id, "AO"))] = inp.analogLevel.toDouble()
                    netVoltage[find(NodeRef(part.id, "DO"))] = if (inp.analogLevel < 0.45f) 1.0 else 0.0
                }
                ComponentType.FLAME_SENSOR -> {
                    netVoltage[find(NodeRef(part.id, "AO"))] = inp.analogLevel.toDouble()
                    netVoltage[find(NodeRef(part.id, "DO"))] = if (inp.analogLevel > 0.55f) 0.0 else 1.0
                }
                ComponentType.MQ2_GAS -> {
                    netVoltage[find(NodeRef(part.id, "AOUT"))] = inp.analogLevel.toDouble()
                    netVoltage[find(NodeRef(part.id, "DOUT"))] = if (inp.analogLevel > 0.5f) 1.0 else 0.0
                }
                ComponentType.NTC_TEMP -> {
                    val norm = ((inp.tempC + 20f) / 100f).coerceIn(0f, 1f)
                    netVoltage[find(NodeRef(part.id, "OUT"))] = norm.toDouble()
                }
                ComponentType.PIR_MOTION -> {
                    netVoltage[find(NodeRef(part.id, "OUT"))] = if (inp.motionDetected) 1.0 else 0.0
                }
                ComponentType.TOUCH_TTP223 -> {
                    netVoltage[find(NodeRef(part.id, "SIG"))] = if (inp.pressed) 1.0 else 0.0
                }
                ComponentType.IR_OBSTACLE, ComponentType.HALL_MAGNETIC, ComponentType.VIBRATION_SW420 -> {
                    netVoltage[find(NodeRef(part.id, "OUT"))] = if (inp.switchOn || inp.pressed) 1.0 else 0.0
                }
                ComponentType.IR_RECEIVER -> {
                    netVoltage[find(NodeRef(part.id, "DAT"))] = if (inp.pressed) 0.0 else 1.0
                }
                ComponentType.DHT22, ComponentType.DS18B20_TEMP -> {
                    hardware.dhtTempC = inp.tempC
                    hardware.dhtHumidity = inp.humidity
                }
                ComponentType.ULTRASONIC_HCSR04 -> {
                    hardware.ultrasonicDistanceCm = inp.distanceCm
                    listOf("TRIG", "ECHO").forEach { pinName ->
                        boardPinsByNet[find(NodeRef(part.id, pinName))]?.forEach { bp ->
                            hardware.ultrasonicByPin[bp] = inp.distanceCm
                        }
                    }
                }
                ComponentType.HX711_LOAD_CELL -> {
                    netVoltage[find(NodeRef(part.id, "DT"))] = inp.analogLevel.toDouble()
                }
                ComponentType.COLOR_TCS3200 -> {
                    netVoltage[find(NodeRef(part.id, "OUT"))] = inp.analogLevel.toDouble()
                }
                ComponentType.AIR_PRESSURE_MPS20N -> {
                    netVoltage[find(NodeRef(part.id, "OUT"))] = inp.analogLevel.toDouble()
                    netVoltage[find(NodeRef(part.id, "DO"))] = if (inp.analogLevel > 0.55f) 1.0 else 0.0
                    hardware.pressureKpa = inp.analogLevel * 400f
                }
                ComponentType.BMP180_PRESSURE -> {
                    hardware.pressureKpa = 80f + inp.analogLevel * 60f
                }
                else -> {}
            }
        }

        // Propagate H-bridge L298N OUT1/OUT2 voltages so TT Motors or 4WD Car Chassis can be driven via OUT1/OUT2
        for (part in diagram.parts) {
            if (part.type == ComponentType.DC_MOTOR_L298N) {
                val in1 = (netVoltage[find(NodeRef(part.id, "IN1"))] ?: 0.0) >= 0.5
                val in2 = (netVoltage[find(NodeRef(part.id, "IN2"))] ?: 0.0) >= 0.5
                val ena = netVoltage[find(NodeRef(part.id, "ENA"))] ?: 1.0
                if (in1 && !in2) {
                    netVoltage[find(NodeRef(part.id, "OUT1"))] = ena
                    netVoltage[find(NodeRef(part.id, "OUT2"))] = 0.0
                } else if (!in1 && in2) {
                    netVoltage[find(NodeRef(part.id, "OUT1"))] = 0.0
                    netVoltage[find(NodeRef(part.id, "OUT2"))] = ena
                } else {
                    netVoltage[find(NodeRef(part.id, "OUT1"))] = 0.0
                    netVoltage[find(NodeRef(part.id, "OUT2"))] = 0.0
                }
            }
        }

        // Evaluate Logic Gates (AND, OR, NOT) after initial wire/board/sensor voltages
        for (part in diagram.parts) {
            when (part.type) {
                ComponentType.LOGIC_AND -> {
                    val a = (netVoltage[find(NodeRef(part.id, "A"))] ?: 0.0) >= 0.5
                    val b = (netVoltage[find(NodeRef(part.id, "B"))] ?: 0.0) >= 0.5
                    netVoltage[find(NodeRef(part.id, "Y"))] = if (a && b) 1.0 else 0.0
                }
                ComponentType.LOGIC_OR -> {
                    val a = (netVoltage[find(NodeRef(part.id, "A"))] ?: 0.0) >= 0.5
                    val b = (netVoltage[find(NodeRef(part.id, "B"))] ?: 0.0) >= 0.5
                    netVoltage[find(NodeRef(part.id, "Y"))] = if (a || b) 1.0 else 0.0
                }
                ComponentType.LOGIC_NOT -> {
                    val inpV = (netVoltage[find(NodeRef(part.id, "IN"))] ?: 0.0) >= 0.5
                    netVoltage[find(NodeRef(part.id, "OUT"))] = if (!inpV) 1.0 else 0.0
                }
                else -> {}
            }
        }

        // Feed board input pins back into HardwareBridge
        val pinVoltages = mutableMapOf<String, Float>()
        if (board != null) {
            val logicVolts = if (board.type in setOf(
                    ComponentType.ESP32_DEVKIT, ComponentType.ESP32_CAM,
                    ComponentType.RASPBERRY_PI_PICO, ComponentType.RASPBERRY_PI_4
                )
            ) 3.3f else 5.0f
            for (pinSpec in board.getPins()) {
                val cPin = canonicalPin(board, pinSpec.id)
                val mode = hardware.pinModes[cPin]
                if (mode != "OUTPUT") {
                    val root = find(NodeRef(board.id, cPin))
                    val v = netVoltage[root]
                    if (v != null) {
                        hardware.analogIn[cPin] = v
                        hardware.digitalIn[cPin] = v >= 0.5
                        pinVoltages[cPin] = (v * logicVolts).toFloat()
                    } else if (root in netIsGround) {
                        hardware.analogIn[cPin] = 0.0
                        hardware.digitalIn[cPin] = false
                    } else {
                        hardware.analogIn[cPin] = 0.0
                        hardware.digitalIn[cPin] = (mode == "INPUT_PULLUP")
                    }
                } else {
                    val v = (hardware.pwmOut[cPin]?.div(255f)) ?: if (hardware.digitalOut[cPin] == true) 1f else 0f
                    if (v > 0.01f) pinVoltages[cPin] = v * logicVolts
                }
            }
        }

        // Safety checks (short circuit / LED without series resistor)
        val warnings = mutableListOf<String>()
        if (board != null) {
            val gndRoot = find(NodeRef(board.id, "GND.1"))
            val powerPins = listOf("5V", "5V.1", "3.3V", "3.3V.1", "3V3", "VIN")
            if (powerPins.any { find(NodeRef(board.id, it)) == gndRoot }) {
                warnings.add("Short Circuit: Power rail connected directly to GND!")
            }
        }
        val resistorNets = diagram.parts.filter { it.type == ComponentType.RESISTOR }
            .flatMap { listOf(find(NodeRef(it.id, "1")), find(NodeRef(it.id, "2"))) }
            .toSet()

        // Compute component output visuals
        val outputs = mutableMapOf<String, ComponentOutputState>()
        for (part in diagram.parts) {
            val inp = inputs[part.id] ?: ComponentInputState()
            when (part.type) {
                ComponentType.LED -> {
                    val va = netVoltage[find(NodeRef(part.id, "A"))] ?: 0.0
                    val vcRoot = find(NodeRef(part.id, "C"))
                    val vc = if (vcRoot in netIsGround) 0.0 else (netVoltage[vcRoot] ?: 1.0)
                    val diff = (va - vc).coerceIn(0.0, 1.0)
                    outputs[part.id] = ComponentOutputState(ledBrightness = diff.toFloat())
                    if (diff > 0.3 && find(NodeRef(part.id, "A")) !in resistorNets && find(NodeRef(part.id, "C")) !in resistorNets) {
                        warnings.add("No series resistor on LED '${part.id}' (recommended 220Ω–330Ω).")
                    }
                }
                ComponentType.RGB_LED -> {
                    val comRoot = find(NodeRef(part.id, "COM"))
                    val comV = if (comRoot in netIsGround) 0.0 else (netVoltage[comRoot] ?: 0.0)
                    val r = abs((netVoltage[find(NodeRef(part.id, "R"))] ?: 0.0) - comV).toFloat().coerceIn(0f, 1f)
                    val g = abs((netVoltage[find(NodeRef(part.id, "G"))] ?: 0.0) - comV).toFloat().coerceIn(0f, 1f)
                    val b = abs((netVoltage[find(NodeRef(part.id, "B"))] ?: 0.0) - comV).toFloat().coerceIn(0f, 1f)
                    outputs[part.id] = ComponentOutputState(rgbRed = r, rgbGreen = g, rgbBlue = b)
                }
                ComponentType.NEOPIXEL_RING -> {
                    val v = netVoltage[find(NodeRef(part.id, "DIN"))] ?: 0.0
                    outputs[part.id] = ComponentOutputState(
                        ledBrightness = v.toFloat(),
                        neoPixelColors = hardware.neoPixelColors
                    )
                }
                ComponentType.BUZZER -> {
                    val r1 = find(NodeRef(part.id, "1"))
                    val r2 = find(NodeRef(part.id, "2"))
                    val v1 = if (r1 in netIsGround) 0.0 else (netVoltage[r1] ?: 0.0)
                    val v2 = if (r2 in netIsGround) 0.0 else (netVoltage[r2] ?: 0.0)
                    val f1 = netFreq[r1] ?: 0
                    val f2 = netFreq[r2] ?: 0
                    val active = abs(v2 - v1) >= 0.4 || f1 > 0 || f2 > 0
                    val freq = maxOf(f1, f2).let { if (it > 0) it else if (active) 1000 else 0 }
                    outputs[part.id] = ComponentOutputState(buzzerActive = active, buzzerFreqHz = freq)
                }
                ComponentType.RELAY_MODULE -> {
                    val vin = netVoltage[find(NodeRef(part.id, "IN"))] ?: 0.0
                    outputs[part.id] = ComponentOutputState(relayActive = vin >= 0.5)
                }
                ComponentType.SERVO -> {
                    var angle = 90f
                    val pwmRoot = find(NodeRef(part.id, "PWM"))
                    if (board != null) {
                        for (p in board.getPins()) {
                            val cPin = canonicalPin(board, p.id)
                            if (find(NodeRef(board.id, cPin)) == pwmRoot) {
                                hardware.servoAngles[cPin]?.let { angle = it }
                            }
                        }
                    }
                    outputs[part.id] = ComponentOutputState(servoAngle = angle)
                }
                ComponentType.STEPPER_28BYJ48 -> {
                    val angle = hardware.stepperAngles.values.firstOrNull() ?: 0f
                    outputs[part.id] = ComponentOutputState(stepperAngle = angle)
                }
                ComponentType.LCD_16X2, ComponentType.LCD_20X4 -> {
                    outputs[part.id] = ComponentOutputState(lcdState = hardware.lcdState)
                }
                ComponentType.OLED_SSD1306, ComponentType.TFT_ILI9341, ComponentType.NOKIA_5110 -> {
                    outputs[part.id] = ComponentOutputState(oledState = hardware.oledState)
                }
                ComponentType.SEVEN_SEGMENT -> {
                    val segNames = listOf("A", "B", "C", "D", "E", "F", "G")
                    var mask = 0
                    segNames.forEachIndexed { idx, seg ->
                        val v = netVoltage[find(NodeRef(part.id, seg))] ?: 0.0
                        if (v >= 0.5) mask = mask or (1 shl idx)
                    }
                    outputs[part.id] = ComponentOutputState(sevenSegMask = mask)
                }
                ComponentType.FOUR_DIGIT_7SEG -> {
                    outputs[part.id] = ComponentOutputState(tm1637Text = hardware.tm1637Text)
                }
                ComponentType.LED_DOT_MATRIX -> {
                    outputs[part.id] = ComponentOutputState(dotMatrixRows = hardware.dotMatrixRows)
                }
                ComponentType.LED_BAR_GRAPH -> {
                    val levels = (1..10).map { i ->
                        val va = netVoltage[find(NodeRef(part.id, "A$i"))] ?: 0.0
                        val cRoot = find(NodeRef(part.id, "C$i"))
                        val vc = if (cRoot in netIsGround) 0.0 else (netVoltage[cRoot] ?: 1.0)
                        (va - vc) >= 0.4
                    }
                    outputs[part.id] = ComponentOutputState(barGraphLevels = levels)
                }
                ComponentType.ESP32_CAM -> {
                    val flashOn = (hardware.digitalOut["4"] == true) || ((hardware.pwmOut["4"] ?: 0) > 100)
                    outputs[part.id] = ComponentOutputState(
                        cameraActive = true,
                        cameraFlashOn = flashOn,
                        cameraSceneIndex = inp.cameraSceneIndex
                    )
                }
                ComponentType.CAMERA_OV7670 -> {
                    outputs[part.id] = ComponentOutputState(
                        cameraActive = true,
                        cameraSceneIndex = inp.cameraSceneIndex
                    )
                }
                ComponentType.AIR_PRESSURE_MPS20N, ComponentType.BMP180_PRESSURE -> {
                    val leak = inp.airLeak || inp.analogLevel > 0.65f
                    val lvl = if (inp.airLeak) inp.analogLevel.coerceAtLeast(0.45f)
                    else if (inp.analogLevel > 0.65f) ((inp.analogLevel - 0.60f) / 0.40f).coerceIn(0.2f, 1f)
                    else 0f
                    outputs[part.id] = ComponentOutputState(airFlowActive = leak, airFlowLevel = lvl)
                }
                ComponentType.DC_MOTOR_L298N -> {
                    val in1 = (netVoltage[find(NodeRef(part.id, "IN1"))] ?: 0.0) >= 0.5
                    val in2 = (netVoltage[find(NodeRef(part.id, "IN2"))] ?: 0.0) >= 0.5
                    val ena = netVoltage[find(NodeRef(part.id, "ENA"))] ?: 1.0
                    val rpm = when {
                        in1 && !in2 -> ena.toFloat()
                        !in1 && in2 -> -ena.toFloat()
                        else -> 0f
                    }
                    outputs[part.id] = ComponentOutputState(motorRpm = rpm)
                }
                ComponentType.DC_TT_MOTOR -> {
                    val vp = netVoltage[find(NodeRef(part.id, "M+"))] ?: 0.0
                    val vm = netVoltage[find(NodeRef(part.id, "M-"))] ?: 0.0
                    val motorRpm = (vp - vm).toFloat().coerceIn(-1f, 1f)
                    val directBoardDrive = board != null &&
                        listOf("M+", "M-").any { p -> boardPinsByNet.containsKey(find(NodeRef(part.id, p))) } &&
                        diagram.parts.none { it.type == ComponentType.DC_MOTOR_L298N }
                    if (directBoardDrive) {
                        warnings.add("Direct GPIO drive on motor '${part.id}'! Use an L298N Motor Driver + Battery.")
                    }
                    outputs[part.id] = ComponentOutputState(motorRpm = motorRpm)
                }
                ComponentType.CAR_CHASSIS_4WD -> {
                    val vl = netVoltage[find(NodeRef(part.id, "LEFT"))] ?: 0.0
                    val vr = netVoltage[find(NodeRef(part.id, "RIGHT"))] ?: 0.0
                    val steerV = netVoltage[find(NodeRef(part.id, "STEER"))] ?: 0.5
                    val avg = ((vl + vr) * 0.5).toFloat().coerceIn(-1f, 1f)
                    val steerDeg = ((vl - vr) * 45.0 + (steerV - 0.5) * 90.0 + 90.0).toFloat().coerceIn(20f, 160f)
                    outputs[part.id] = ComponentOutputState(motorRpm = avg, servoAngle = steerDeg)
                }
                ComponentType.HELI_BLDC_ROTOR -> {
                    val vccOk = (netVoltage[find(NodeRef(part.id, "VCC"))] ?: 1.0) >= 0.3
                    val pwm = (netVoltage[find(NodeRef(part.id, "PWM"))] ?: 0.0).toFloat().coerceIn(0f, 1f)
                    val dir = if ((netVoltage[find(NodeRef(part.id, "DIR"))] ?: 0.0) >= 0.5) -1f else 1f
                    outputs[part.id] = ComponentOutputState(motorRpm = if (vccOk) pwm * dir else 0f)
                }
                ComponentType.QUAD_DRONE_FC -> {
                    val vccOk = (netVoltage[find(NodeRef(part.id, "VCC"))] ?: 1.0) >= 0.3
                    val m1 = (netVoltage[find(NodeRef(part.id, "M1"))] ?: 0.0).toFloat().coerceIn(0f, 1f)
                    val m2 = (netVoltage[find(NodeRef(part.id, "M2"))] ?: 0.0).toFloat().coerceIn(0f, 1f)
                    val m3 = (netVoltage[find(NodeRef(part.id, "M3"))] ?: 0.0).toFloat().coerceIn(0f, 1f)
                    val m4 = (netVoltage[find(NodeRef(part.id, "M4"))] ?: 0.0).toFloat().coerceIn(0f, 1f)
                    val avgThrust = (m1 + m2 + m3 + m4) / 4f
                    val rollDeg = ((m1 + m3) - (m2 + m4)) * 22f + 90f
                    outputs[part.id] = ComponentOutputState(
                        motorRpm = if (vccOk) avgThrust else 0f,
                        servoAngle = rollDeg.coerceIn(60f, 120f)
                    )
                }
                ComponentType.LOGIC_AND, ComponentType.LOGIC_OR, ComponentType.LOGIC_NOT -> {
                    val outPin = if (part.type == ComponentType.LOGIC_NOT) "OUT" else "Y"
                    val high = (netVoltage[find(NodeRef(part.id, outPin))] ?: 0.0) >= 0.5
                    outputs[part.id] = ComponentOutputState(logicOutputHigh = high)
                }
                else -> {}
            }
        }

        val builtinPin = when (board?.type) {
            ComponentType.ESP32_DEVKIT -> "2"
            ComponentType.ESP32_CAM -> "4"
            ComponentType.RASPBERRY_PI_PICO -> "25"
            ComponentType.RASPBERRY_PI_4 -> "17"
            else -> "13"
        }
        val builtinLed = (hardware.digitalOut[builtinPin] == true) || ((hardware.pwmOut[builtinPin] ?: 0) >= 128)
        val pinPwmDuty = hardware.pwmOut.mapValues { (_, duty) -> ((duty * 100f) / 255f).toInt().coerceIn(0, 100) }

        var totalCurrentMa = when (board?.type) {
            ComponentType.ESP32_DEVKIT, ComponentType.ESP32_CAM -> 115f
            ComponentType.RASPBERRY_PI_4 -> 420f
            ComponentType.RASPBERRY_PI_PICO -> 65f
            ComponentType.ARDUINO_MEGA -> 55f
            ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_NANO -> 42f
            else -> 0f
        }
        for (part in diagram.parts) {
            val out = outputs[part.id] ?: continue
            totalCurrentMa += out.ledBrightness * 18f
            totalCurrentMa += (out.rgbRed + out.rgbGreen + out.rgbBlue) * 16f
            if (out.buzzerActive) totalCurrentMa += 30f
            if (out.relayActive) totalCurrentMa += 70f
            if (kotlin.math.abs(out.motorRpm) > 0.05f) totalCurrentMa += 280f * kotlin.math.abs(out.motorRpm)
            if (part.type == ComponentType.SERVO) totalCurrentMa += 45f
            if (out.oledState.initialized) totalCurrentMa += if (part.type == ComponentType.TFT_ILI9341) 65f else 22f
            if (out.lcdState.initialized) totalCurrentMa += 28f
        }

        return SimulationSnapshot(
            virtualMillis = hardware.virtualMillis,
            outputs = outputs,
            boardBuiltinLed = builtinLed,
            boardTxActive = hardware.protocolEvents.isNotEmpty(),
            pinVoltages = pinVoltages,
            pinPwmDuty = pinPwmDuty,
            totalCurrentMa = totalCurrentMa,
            safetyWarnings = warnings.distinct(),
            i2cActive = hardware.i2cActive || hardware.lcdState.initialized || hardware.oledState.initialized,
            spiActive = hardware.spiActive,
            protocolEvents = hardware.protocolEvents.toList(),
            iotTelemetry = hardware.iotTelemetry.toMap()
        )
    }

    private fun canonicalPin(part: CircuitComponent?, pin: String): String {
        if (part == null) return pin
        return when (part.type) {
            ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_NANO, ComponentType.ARDUINO_MEGA,
            ComponentType.ESP32_DEVKIT, ComponentType.ESP32_CAM,
            ComponentType.RASPBERRY_PI_PICO, ComponentType.RASPBERRY_PI_4 -> if (pin == "GND") "GND.1" else pin
            else -> pin
        }
    }
}

object CircuitSafetyFixer {
    private val powerPins = setOf("5V", "5V.1", "5V.2", "3.3V", "3.3V.1", "3.3V.2", "3V3", "VIN", "+")
    private val groundPins = setOf("GND", "GND.1", "GND.2", "GND.3", "GND.4", "GND.5", "GND.6", "GND.7", "GND.8", "-")

    fun fixDiagram(diagram: CircuitDiagram): Pair<CircuitDiagram, Int> {
        var fixCount = 0
        val partMap = diagram.parts.associateBy { it.id }.toMutableMap()
        val wires = diagram.wires.toMutableList()
        val newParts = diagram.parts.toMutableList()

        // 1. Remove direct power-to-ground short wires
        val iter = wires.iterator()
        while (iter.hasNext()) {
            val w = iter.next()
            val isPowerGroundShort =
                (w.fromPin in powerPins && w.toPin in groundPins) ||
                    (w.fromPin in groundPins && w.toPin in powerPins)
            if (isPowerGroundShort) {
                iter.remove()
                fixCount++
            }
        }

        // 2. Insert 220-ohm series resistors for any LED whose anode/cathode lacks a resistor
        val resistorIds = newParts.filter { it.type == ComponentType.RESISTOR }.map { it.id }.toMutableSet()
        for (led in diagram.parts.filter { it.type == ComponentType.LED }) {
            val anodeWireIdx = wires.indexOfFirst {
                (it.fromPartId == led.id && it.fromPin == "A") || (it.toPartId == led.id && it.toPin == "A")
            }
            if (anodeWireIdx < 0) continue
            val aw = wires[anodeWireIdx]
            val otherPartId = if (aw.fromPartId == led.id) aw.toPartId else aw.fromPartId
            val otherPin = if (aw.fromPartId == led.id) aw.toPin else aw.fromPin
            val hasResistorAlready = otherPartId in resistorIds || wires.any {
                ((it.fromPartId == led.id && it.fromPin == "C") || (it.toPartId == led.id && it.toPin == "C")) &&
                    (it.fromPartId in resistorIds || it.toPartId in resistorIds)
            }
            if (!hasResistorAlready) {
                val resId = "res_fix_${newParts.size + 1}"
                val resPart = CircuitComponent(
                    id = resId,
                    type = ComponentType.RESISTOR,
                    x = (led.x - 44f).coerceAtLeast(12f),
                    y = led.y + 18f,
                    attrs = mapOf("value" to "220")
                )
                newParts.add(resPart)
                partMap[resId] = resPart
                resistorIds.add(resId)
                wires.removeAt(anodeWireIdx)
                wires.add(WireConnection("wf_${wires.size + 1}", otherPartId, otherPin, resId, "1", aw.colorName))
                wires.add(WireConnection("wf_${wires.size + 2}", resId, "2", led.id, "A", aw.colorName))
                fixCount++
            }
        }

        return diagram.copy(parts = newParts, wires = wires) to fixCount
    }
}
