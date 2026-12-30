package com.example.mycompose.simulator.ui.screens

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mycompose.simulator.engine.ArduinoParser
import com.example.mycompose.simulator.engine.ArduinoRuntime
import com.example.mycompose.simulator.engine.CircuitSafetyFixer
import com.example.mycompose.simulator.engine.CircuitSolver
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.ComponentOutputState
import com.example.mycompose.simulator.engine.HardwareBridge
import com.example.mycompose.simulator.engine.MicroPythonRuntime
import com.example.mycompose.simulator.engine.SimulationSnapshot
import com.example.mycompose.simulator.engine.SimulationStopSignal
import com.example.mycompose.simulator.mcp.SimulatorBridgeHooks
import com.example.mycompose.simulator.mcp.SimulatorBridgeServer
import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.DiagramJsonCodec
import com.example.mycompose.simulator.model.WireConnection
import com.example.mycompose.simulator.ui.components.AppIcon
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.components.TopHeader3D
import com.example.mycompose.simulator.ui.components.drawHardwareComponent
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.CanvasBgDark
import com.example.mycompose.simulator.ui.theme.CanvasBgLight
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.LabBgTop
import com.example.mycompose.simulator.ui.theme.LabCardSocket
import com.example.mycompose.simulator.ui.theme.LabCardTop
import com.example.mycompose.simulator.ui.theme.LabDockBg
import com.example.mycompose.simulator.ui.theme.NeonCyan
import com.example.mycompose.simulator.ui.theme.NeonPurple
import com.example.mycompose.simulator.ui.theme.NeonTeal
import com.example.mycompose.simulator.ui.theme.SerialBg
import com.example.mycompose.simulator.ui.theme.SimAddBlue
import com.example.mycompose.simulator.ui.theme.SimPlayGreen
import com.example.mycompose.simulator.ui.theme.SimPurple
import com.example.mycompose.simulator.ui.theme.TextPrimary
import com.example.mycompose.simulator.ui.theme.TextSecondary
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SimMainTab(val label: String) {
    SIMULATION("Simulation"),
    ARENA("Test Arena"),
    CODE("Code")
}

private enum class SimRunState {
    STOPPED,
    RUNNING,
    PAUSED
}

private val displayAndCameraTypes = setOf(
    ComponentType.LCD_16X2,
    ComponentType.LCD_20X4,
    ComponentType.OLED_SSD1306,
    ComponentType.TFT_ILI9341,
    ComponentType.NOKIA_5110,
    ComponentType.LED_DOT_MATRIX,
    ComponentType.SEVEN_SEGMENT,
    ComponentType.FOUR_DIGIT_7SEG,
    ComponentType.LED_BAR_GRAPH,
    ComponentType.ESP32_CAM,
    ComponentType.CAMERA_OV7670
)

@Composable
fun SimulatorScreen(
    title: String,
    initialDiagram: CircuitDiagram,
    initialSketch: String,
    defaultSpeed: Float,
    darkCanvas: Boolean,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onSaveChanges: ((CircuitDiagram, String) -> Unit)? = null,
    onAutoSaveProject: ((String, CircuitDiagram, String) -> Unit)? = null,
    onBridgeOpen: ((String?, String?) -> Boolean)? = null
) {
    val scope = rememberCoroutineScope()

    var diagram by remember(initialDiagram) { mutableStateOf(initialDiagram) }
    var sketchCode by remember(initialSketch) { mutableStateOf(initialSketch) }
    var activeTab by remember { mutableStateOf(SimMainTab.SIMULATION) }

    var undoStack by remember { mutableStateOf<List<CircuitDiagram>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<CircuitDiagram>>(emptyList()) }
    fun commitDiagram(next: CircuitDiagram) {
        undoStack = (undoStack + diagram).takeLast(25)
        redoStack = emptyList()
        diagram = next
    }

    var runState by remember { mutableStateOf(SimRunState.STOPPED) }
    var simSpeed by remember { mutableFloatStateOf(defaultSpeed) }
    var snapshot by remember { mutableStateOf(SimulationSnapshot()) }
    var compileError by remember { mutableStateOf<String?>(null) }

    // Oscilloscope / 4-Ch Logic Analyzer & IoT Dashboard state
    var showLabPanel by remember { mutableStateOf(false) }
    var showIoTDialog by remember { mutableStateOf(false) }
    var autoTankPhysics by remember { mutableStateOf(true) }
    var waveformSamples by remember { mutableStateOf<List<Float>>(emptyList()) }
    var multiChannelSamples by remember { mutableStateOf<Map<String, List<Float>>>(emptyMap()) }

    // Serial monitor state
    var serialText by remember { mutableStateOf("") }
    var serialExpanded by remember { mutableStateOf(false) }
    var serialAutoScroll by remember { mutableStateOf(true) }
    var serialInput by remember { mutableStateOf("") }

    // Interactive component inputs
    val componentInputs = remember { mutableStateMapOf<String, ComponentInputState>() }

    // Selection, wire tool, pan & zoom
    var selectedPartId by remember { mutableStateOf<String?>(null) }
    var selectedWireId by remember { mutableStateOf<String?>(null) }
    var infoPartId by remember { mutableStateOf<String?>(null) }
    var inspectedDisplayId by remember { mutableStateOf<String?>(null) }
    var wireMode by remember { mutableStateOf(false) }
    var pendingPin by remember { mutableStateOf<Pair<String, String>?>(null) }
    var activeWireColor by remember { mutableStateOf("green") }
    var showAddPicker by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Active runtime job & bridge
    var simJob by remember { mutableStateOf<Job?>(null) }
    var currentRuntime by remember { mutableStateOf<ArduinoRuntime?>(null) }
    var currentPyRuntime by remember { mutableStateOf<MicroPythonRuntime?>(null) }
    var currentHardware by remember { mutableStateOf<HardwareBridge?>(null) }

    // Continuous real-time piezo buzzer + arena proximity radar + air hiss + DC motor gear + rotor AudioTrack synthesizer
    var arenaBeepHz by remember { mutableStateOf(0) }
    LaunchedEffect(activeTab) {
        if (activeTab != SimMainTab.ARENA) arenaBeepHz = 0
    }
    val circuitBuzzerFreq = if (runState == SimRunState.RUNNING && soundEnabled) {
        snapshot.outputs.values.firstOrNull { it.buzzerActive }?.let {
            if (it.buzzerFreqHz > 0) it.buzzerFreqHz else 1000
        } ?: 0
    } else 0
    val activeBuzzerFreq = if (soundEnabled) {
        maxOf(circuitBuzzerFreq, if (activeTab == SimMainTab.ARENA) arenaBeepHz else 0)
    } else 0
    val activeAirFlowLevel = if (runState == SimRunState.RUNNING && soundEnabled) {
        snapshot.outputs.values.firstOrNull { it.airFlowActive }?.airFlowLevel ?: 0f
    } else 0f
    val activeMotorDrive = if (runState == SimRunState.RUNNING && soundEnabled) {
        diagram.parts.filter {
            it.type in setOf(ComponentType.DC_MOTOR_L298N, ComponentType.DC_TT_MOTOR, ComponentType.CAR_CHASSIS_4WD)
        }.maxOfOrNull { kotlin.math.abs(snapshot.outputs[it.id]?.motorRpm ?: 0f) }?.coerceIn(0f, 1f) ?: 0f
    } else 0f
    val activeRotorDrive = if (runState == SimRunState.RUNNING && soundEnabled) {
        diagram.parts.filter {
            it.type in setOf(ComponentType.HELI_BLDC_ROTOR, ComponentType.QUAD_DRONE_FC)
        }.maxOfOrNull { kotlin.math.abs(snapshot.outputs[it.id]?.motorRpm ?: 0f) }?.coerceIn(0f, 1f) ?: 0f
    } else 0f

    LaunchedEffect(activeBuzzerFreq, activeAirFlowLevel, activeMotorDrive, activeRotorDrive) {
        if (activeBuzzerFreq <= 0 && activeAirFlowLevel <= 0.01f && activeMotorDrive <= 0.05f && activeRotorDrive <= 0.05f) {
            return@LaunchedEffect
        }
        withContext(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                track = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    minBuf,
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                val chunk = ShortArray(1024)
                var phase = 0.0
                var motorPhase = 0.0
                var rotorLfoPhase = 0.0
                var rotorTurbinePhase = 0.0
                val step = if (activeBuzzerFreq > 0) 2.0 * PI * activeBuzzerFreq.coerceIn(150, 4000) / sampleRate else 0.0
                val motorStep = 2.0 * PI * (68.0 + 135.0 * activeMotorDrive) / sampleRate
                val rotorLfoStep = 2.0 * PI * (15.0 + 22.0 * activeRotorDrive) / sampleRate
                val rotorTurbineStep = 2.0 * PI * (140.0 + 210.0 * activeRotorDrive) / sampleRate
                var lfsr = 0xACE1
                var lpNoise = 0.0
                track.play()
                while (isActive) {
                    for (i in chunk.indices) {
                        var sample = 0.0
                        if (activeBuzzerFreq > 0) {
                            val s = sin(phase)
                            val v = if (s >= 0.0) 0.65 * s + 0.35 else 0.65 * s - 0.35
                            sample += v * 4800.0
                            phase += step
                            if (phase >= 2.0 * PI) phase -= 2.0 * PI
                        }
                        if (activeAirFlowLevel > 0.01f || activeRotorDrive > 0.05f) {
                            val bit = ((lfsr shr 0) xor (lfsr shr 2) xor (lfsr shr 3) xor (lfsr shr 5)) and 1
                            lfsr = (lfsr shr 1) or (bit shl 15)
                            val white = ((lfsr and 0xFF) / 128.0) - 1.0
                            lpNoise = lpNoise * 0.68 + white * 0.32
                            if (activeAirFlowLevel > 0.01f) {
                                sample += lpNoise * (4600.0 * activeAirFlowLevel)
                            }
                        }
                        if (activeMotorDrive > 0.05f) {
                            val growl = 0.65 * sin(motorPhase) + 0.35 * sin(motorPhase * 2.0)
                            sample += growl * (3200.0 * activeMotorDrive)
                            motorPhase += motorStep
                            if (motorPhase >= 2.0 * PI) motorPhase -= 2.0 * PI
                        }
                        if (activeRotorDrive > 0.05f) {
                            val chop = 0.55 + 0.45 * sin(rotorLfoPhase)
                            val turbine = sin(rotorTurbinePhase) * 1400.0
                            sample += (lpNoise * 2800.0 * chop + turbine * chop) * activeRotorDrive
                            rotorLfoPhase += rotorLfoStep
                            if (rotorLfoPhase >= 2.0 * PI) rotorLfoPhase -= 2.0 * PI
                            rotorTurbinePhase += rotorTurbineStep
                            if (rotorTurbinePhase >= 2.0 * PI) rotorTurbinePhase -= 2.0 * PI
                        }
                        chunk[i] = sample.toInt().coerceIn(-32000, 32000).toShort()
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {}
            }
        }
    }

    fun fitToScreen(targetSize: IntSize, targetDiagram: CircuitDiagram) {
        if (targetSize.width <= 0 || targetSize.height <= 0 || targetDiagram.parts.isEmpty()) return
        val minX = targetDiagram.parts.minOf { it.x } - 30f
        val minY = targetDiagram.parts.minOf { it.y } - 30f
        val maxX = targetDiagram.parts.maxOf { it.x + it.type.defaultWidth } + 30f
        val maxY = targetDiagram.parts.maxOf { it.y + it.type.defaultHeight } + 30f
        val cw = (maxX - minX).coerceAtLeast(120f)
        val ch = (maxY - minY).coerceAtLeast(120f)
        val z = minOf(targetSize.width / cw, targetSize.height / ch).coerceIn(0.4f, 2.2f) * 0.90f
        canvasZoom = z
        canvasPan = Offset(
            (targetSize.width - cw * z) / 2f - minX * z,
            (targetSize.height - ch * z) / 2f - minY * z
        )
    }

    fun zoomAroundCenter(factor: Float) {
        val cx = (canvasSize.width / 2f).coerceAtLeast(1f)
        val cy = (canvasSize.height / 2f).coerceAtLeast(1f)
        val center = Offset(cx, cy)
        val oldZoom = canvasZoom
        val newZoom = (oldZoom * factor).coerceIn(0.35f, 5.0f)
        val worldBefore = (center - canvasPan) / oldZoom
        canvasZoom = newZoom
        canvasPan = center - worldBefore * newZoom
    }

    fun stopSimulation() {
        currentRuntime?.stopped = true
        currentPyRuntime?.stopped = true
        simJob?.cancel()
        simJob = null
        currentRuntime = null
        currentPyRuntime = null
        currentHardware = null
        runState = SimRunState.STOPPED
        snapshot = SimulationSnapshot()
        multiChannelSamples = emptyMap()
    }

    fun startSimulation() {
        stopSimulation()
        compileError = null
        val isPython = MicroPythonRuntime.isMicroPython(sketchCode)
        val program = if (!isPython) {
            try {
                ArduinoParser.parse(sketchCode)
            } catch (e: Exception) {
                compileError = e.message ?: "Syntax error in sketch.ino"
                return
            }
        } else null

        val isEsp32 = diagram.parts.any {
            it.type == ComponentType.ESP32_DEVKIT || it.type == ComponentType.ESP32_CAM
        }
        val builtinPin = when {
            diagram.parts.any { it.type == ComponentType.RASPBERRY_PI_PICO } -> 25
            diagram.parts.any { it.type == ComponentType.RASPBERRY_PI_4 } -> 17
            diagram.parts.any { it.type == ComponentType.ESP32_CAM } -> 4
            isEsp32 -> 2
            else -> 13
        }
        val hw = HardwareBridge(isEsp32 = isEsp32, builtinLedPin = builtinPin)
        serialText = ""
        hw.onSerialOutput = { text ->
            scope.launch(Dispatchers.Main) {
                val combined = serialText + text
                serialText = if (combined.length > 6000) combined.takeLast(6000) else combined
                if (text.isNotBlank() && !serialExpanded) {
                    serialExpanded = true
                }
            }
        }

        snapshot = CircuitSolver.solve(diagram, hw, componentInputs.toMap())

        val isRuntimeStopped = {
            (currentRuntime?.stopped == true) || (currentPyRuntime?.stopped == true)
        }
        val onDelayStep: suspend (Long) -> Unit = { ms ->
            var remaining = ms
            while (remaining > 0 && !isRuntimeStopped() && scope.isActive) {
                while (!isRuntimeStopped() && scope.isActive) {
                    val isPaused = withContext(Dispatchers.Main) { runState == SimRunState.PAUSED }
                    if (!isPaused) break
                    delay(40L)
                }
                if (isRuntimeStopped()) break
                val slice = minOf(remaining, 25L)
                val realDelay = (slice / simSpeed).toLong().coerceAtLeast(1L)
                delay(realDelay)
                remaining -= slice
                withContext(Dispatchers.Main) {
                    if (!isRuntimeStopped()) {
                        snapshot = CircuitSolver.solve(diagram, hw, componentInputs.toMap())
                    }
                }
            }
        }
        val onSyncState: () -> Unit = {
            scope.launch(Dispatchers.Main) {
                if (!isRuntimeStopped()) {
                    snapshot = CircuitSolver.solve(diagram, hw, componentInputs.toMap())
                }
            }
        }

        if (isPython) {
            val pyRt = MicroPythonRuntime(sketchCode, hw, onDelayStep, onSyncState)
            currentPyRuntime = pyRt
            currentRuntime = null
        } else {
            val rt = ArduinoRuntime(program!!, hw, onDelayStep, onSyncState)
            currentRuntime = rt
            currentPyRuntime = null
        }

        currentHardware = hw
        runState = SimRunState.RUNNING
        selectedPartId = null
        wireMode = false
        pendingPin = null

        simJob = scope.launch(Dispatchers.Default) {
            try {
                if (isPython) currentPyRuntime?.run() else currentRuntime?.run()
            } catch (_: SimulationStopSignal) {
            } catch (e: Exception) {
                scope.launch(Dispatchers.Main) {
                    compileError = "Runtime error: ${e.message}"
                    stopSimulation()
                }
            }
        }
    }

    LaunchedEffect(initialDiagram, initialSketch) {
        stopSimulation()
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            fitToScreen(canvasSize, initialDiagram)
        }
    }

    LaunchedEffect(runState) {
        while (runState == SimRunState.RUNNING) {
            currentHardware?.let { hw ->
                val solved = CircuitSolver.solve(diagram, hw, componentInputs.toMap())
                snapshot = solved
                val sample = solved.pinVoltages.values.maxOrNull()
                    ?: if (solved.boardBuiltinLed) 5.0f else 0f
                waveformSamples = (waveformSamples + sample).takeLast(48)

                // Multi-channel Logic Analyzer capture (up to 4 signal pins)
                val trackedPins = (multiChannelSamples.keys + solved.pinVoltages.keys
                    .filter { it !in setOf("5V", "5V.1", "3.3V", "3.3V.1", "3V3", "VIN") })
                    .distinct()
                    .take(4)
                if (trackedPins.isNotEmpty()) {
                    val updatedCh = mutableMapOf<String, List<Float>>()
                    for (pin in trackedPins) {
                        val cur = solved.pinVoltages[pin] ?: 0f
                        updatedCh[pin] = ((multiChannelSamples[pin] ?: emptyList()) + cur).takeLast(48)
                    }
                    multiChannelSamples = updatedCh
                }

                // Closed-loop Air Tank Physics: compressor relay pressurizes, relief servo/leak depressurizes
                if (autoTankPhysics) {
                    val airPart = diagram.parts.firstOrNull { it.type == ComponentType.AIR_PRESSURE_MPS20N }
                    val hasActuator = diagram.parts.any { it.type == ComponentType.RELAY_MODULE || it.type == ComponentType.SERVO }
                    if (airPart != null && hasActuator) {
                        val curInput = componentInputs[airPart.id] ?: ComponentInputState()
                        val pumpOn = diagram.parts.filter { it.type == ComponentType.RELAY_MODULE }
                            .any { solved.outputs[it.id]?.relayActive == true }
                        val valveOpen = diagram.parts.filter { it.type == ComponentType.SERVO }
                            .any { (solved.outputs[it.id]?.servoAngle ?: 0f) > 45f }
                        var delta = 0f
                        if (pumpOn) delta += 0.012f
                        if (valveOpen) delta -= 0.018f
                        if (curInput.airLeak) delta -= 0.014f
                        if (delta != 0f) {
                            componentInputs[airPart.id] = curInput.copy(
                                analogLevel = (curInput.analogLevel + delta).coerceIn(0.05f, 0.96f)
                            )
                        }
                    }
                }
            }
            delay(60L)
        }
    }

    DisposableEffect(Unit) {
        fun <T> onUiThread(block: () -> T): T =
            if (Looper.myLooper() == Looper.getMainLooper()) block() else runBlocking(Dispatchers.Main) { block() }

        SimulatorBridgeServer.hooks = object : SimulatorBridgeHooks {
            override fun getStatusJson(): String = onUiThread {
                SimulatorBridgeServer.formatStatusJson(
                    screen = "Simulator",
                    title = title,
                    runningState = runState.name,
                    diagram = diagram,
                    snapshot = snapshot,
                    serialText = serialText
                )
            }
            override fun getSerialText(): String = onUiThread { serialText }
            override fun openItemOrBoard(itemId: String?, boardName: String?): Boolean = onUiThread {
                onBridgeOpen?.invoke(itemId, boardName) ?: false
            }
            override fun addComponent(typeName: String, id: String?, x: Float, y: Float): String = onUiThread {
                val type = ComponentType.entries.find { it.name.equals(typeName, ignoreCase = true) }
                    ?: return@onUiThread "Unknown type $typeName"
                val requestedId = id?.ifBlank { null }
                val existingIds = diagram.parts.map { it.id }.toSet()
                val partId = if (requestedId != null && requestedId !in existingIds) {
                    requestedId
                } else {
                    val prefix = requestedId ?: type.name.lowercase().take(6)
                    var n = diagram.parts.size + 1
                    var candidate = "${prefix}_$n"
                    while (candidate in existingIds) {
                        n++
                        candidate = "${prefix}_$n"
                    }
                    candidate
                }
                val next = diagram.copy(parts = diagram.parts + CircuitComponent(partId, type, x, y))
                commitDiagram(next)
                onAutoSaveProject?.invoke(title, next, sketchCode)
                partId
            }
            override fun connectWire(fromPart: String, fromPin: String, toPart: String, toPin: String, color: String): String = onUiThread {
                val wId = "w_${diagram.wires.size + 1}_${System.currentTimeMillis() % 1000}"
                val next = diagram.copy(wires = diagram.wires + WireConnection(wId, fromPart, fromPin, toPart, toPin, color))
                commitDiagram(next)
                onAutoSaveProject?.invoke(title, next, sketchCode)
                wId
            }
            override fun setSketch(code: String): Boolean = onUiThread {
                sketchCode = code
                onAutoSaveProject?.invoke(title, diagram, code)
                true
            }
            override fun controlSim(action: String): String = onUiThread {
                when (action.lowercase()) {
                    "start" -> {
                        onAutoSaveProject?.invoke(title, diagram, sketchCode)
                        startSimulation()
                    }
                    "stop" -> stopSimulation()
                    "pause" -> runState = if (runState == SimRunState.RUNNING) SimRunState.PAUSED else SimRunState.RUNNING
                }
                runState.name
            }
            override fun setInput(
                partId: String,
                analogLevel: Float?,
                airLeak: Boolean?,
                pressed: Boolean?,
                switchOn: Boolean?,
                distanceCm: Float?,
                tempC: Float?,
                motion: Boolean?
            ): Boolean = onUiThread {
                val cur = componentInputs[partId] ?: ComponentInputState()
                componentInputs[partId] = cur.copy(
                    analogLevel = analogLevel ?: cur.analogLevel,
                    airLeak = airLeak ?: cur.airLeak,
                    pressed = pressed ?: cur.pressed,
                    switchOn = switchOn ?: cur.switchOn,
                    distanceCm = distanceCm ?: cur.distanceCm,
                    tempC = tempC ?: cur.tempC,
                    motionDetected = motion ?: cur.motionDetected
                )
                true
            }
            override fun removeComponent(partId: String): Boolean = onUiThread {
                val exists = diagram.parts.any { it.id == partId }
                if (exists) {
                    val next = diagram.copy(
                        parts = diagram.parts.filterNot { it.id == partId },
                        wires = diagram.wires.filterNot { it.fromPartId == partId || it.toPartId == partId }
                    )
                    commitDiagram(next)
                    onAutoSaveProject?.invoke(title, next, sketchCode)
                }
                exists
            }
            override fun removeWire(fromPart: String, fromPin: String, toPart: String, toPin: String): Boolean = onUiThread {
                val before = diagram.wires.size
                val remaining = diagram.wires.filterNot { w ->
                    (w.fromPartId == fromPart && w.fromPin == fromPin && w.toPartId == toPart && w.toPin == toPin) ||
                        (w.fromPartId == toPart && w.fromPin == toPin && w.toPartId == fromPart && w.toPin == fromPin)
                }
                if (remaining.size != before) {
                    val next = diagram.copy(wires = remaining)
                    commitDiagram(next)
                    onAutoSaveProject?.invoke(title, next, sketchCode)
                    true
                } else false
            }
            override fun moveComponent(partId: String, x: Float, y: Float): Boolean = onUiThread {
                val exists = diagram.parts.any { it.id == partId }
                if (exists) {
                    val next = diagram.copy(
                        parts = diagram.parts.map { if (it.id == partId) it.copy(x = x, y = y) else it }
                    )
                    commitDiagram(next)
                    onAutoSaveProject?.invoke(title, next, sketchCode)
                }
                exists
            }
            override fun autoFixCircuit(): String = onUiThread {
                val (fixed, count) = CircuitSafetyFixer.fixDiagram(diagram)
                if (count > 0) {
                    commitDiagram(fixed)
                    onAutoSaveProject?.invoke(title, fixed, sketchCode)
                    "Applied $count safety fix(es)"
                } else {
                    "No safety issues found"
                }
            }
            override fun saveProjectNamed(name: String): Boolean = onUiThread {
                onAutoSaveProject?.invoke(name, diagram, sketchCode)
                true
            }
            override fun getDisplaySummaryJson(): String = onUiThread {
                val outs = snapshot.outputs
                val lcdTexts = outs.values.filter { it.lcdState.initialized }
                    .joinToString(" | ") { out ->
                        listOf(out.lcdState.line0, out.lcdState.line1, out.lcdState.line2, out.lcdState.line3)
                            .map { it.trimEnd() }
                            .filter { it.isNotEmpty() }
                            .joinToString(" / ")
                    }
                val oledTexts = outs.values.filter { it.oledState.initialized }
                    .joinToString(" | ") {
                        it.oledState.commands.filterIsInstance<com.example.mycompose.simulator.engine.OledDrawCmd.Text>()
                            .joinToString(" ") { t -> t.text }
                    }
                val segText = outs.values.map { it.tm1637Text }.firstOrNull { it != "0000" } ?: ""
                val proto = snapshot.protocolEvents.takeLast(5).joinToString(" ; ")
                fun jEsc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                """{"ok":true,"totalCurrentMa":${"%.1f".format(snapshot.totalCurrentMa)},"i2c":${snapshot.i2cActive},"spi":${snapshot.spiActive},"lcd":"${jEsc(lcdTexts)}","oledOrTft":"${jEsc(oledTexts)}","seg7":"${jEsc(segText)}","protocol":"${jEsc(proto)}"}"""
            }
        }
        onDispose {
            stopSimulation()
        }
    }

    BackHandler {
        when {
            showMoreMenu -> showMoreMenu = false
            showAddPicker -> showAddPicker = false
            showIoTDialog -> showIoTDialog = false
            showLabPanel -> showLabPanel = false
            inspectedDisplayId != null -> inspectedDisplayId = null
            infoPartId != null -> infoPartId = null
            showLeaveDialog -> showLeaveDialog = false
            wireMode -> {
                wireMode = false
                pendingPin = null
            }
            activeTab != SimMainTab.SIMULATION -> activeTab = SimMainTab.SIMULATION
            else -> {
                onSaveChanges?.invoke(diagram, sketchCode)
                if (runState != SimRunState.STOPPED) {
                    showLeaveDialog = true
                } else {
                    onBack()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LabBgTop)
    ) {
        // 3D Top App Bar
        TopHeader3D(
            title = title,
            subtitle = if (runState == SimRunState.RUNNING) "Engine Live • ${diagram.parts.size} Parts" else "${diagram.parts.size} Parts • ${diagram.wires.size} Wires",
            accentColor = NeonCyan,
            leading = {
                Surface(
                    onClick = {
                        onSaveChanges?.invoke(diagram, sketchCode)
                        if (runState != SimRunState.STOPPED) {
                            showLeaveDialog = true
                        } else {
                            onBack()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = LabCardTop,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Box(modifier = Modifier.padding(8.dp)) {
                        AppIcon(AppIconType.BACK, tint = TextPrimary, size = 18.dp)
                    }
                }
            },
            trailing = {
                if (onSaveChanges != null) {
                    Surface(
                        onClick = { onSaveChanges(diagram, sketchCode) },
                        shape = RoundedCornerShape(10.dp),
                        color = ArduinoTeal.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, NeonTeal)
                    ) {
                        Text(
                            text = "Save",
                            color = NeonTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        )

        // Context-aware tabs: show Test Arena for robotics, motors, air pressure & buzzer/sensor rigs
        val hasArenaSupport = diagram.parts.any {
            it.type in setOf(
                ComponentType.DC_MOTOR_L298N,
                ComponentType.DC_TT_MOTOR,
                ComponentType.CAR_CHASSIS_4WD,
                ComponentType.HELI_BLDC_ROTOR,
                ComponentType.QUAD_DRONE_FC,
                ComponentType.SERVO,
                ComponentType.STEPPER_28BYJ48,
                ComponentType.AIR_PRESSURE_MPS20N,
                ComponentType.BMP180_PRESSURE,
                ComponentType.BUZZER
            )
        }
        val visibleTabs = if (hasArenaSupport) SimMainTab.entries else listOf(SimMainTab.SIMULATION, SimMainTab.CODE)
        if (!hasArenaSupport && activeTab == SimMainTab.ARENA) {
            activeTab = SimMainTab.SIMULATION
        }
        val selectedTabIdx = visibleTabs.indexOf(activeTab).coerceAtLeast(0)

        TabRow(
            selectedTabIndex = selectedTabIdx,
            containerColor = LabDockBg,
            contentColor = NeonCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIdx]),
                    color = NeonCyan,
                    height = 3.dp
                )
            }
        ) {
            visibleTabs.forEach { t ->
                Tab(
                    selected = activeTab == t,
                    onClick = { activeTab = t },
                    text = {
                        Text(
                            text = t.label,
                            fontSize = 13.sp,
                            fontWeight = if (activeTab == t) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (activeTab == t) NeonCyan else TextSecondary
                        )
                    }
                )
            }
        }

        if (activeTab == SimMainTab.CODE) {
            CodeEditorView(
                sketchCode = sketchCode,
                diagramJson = remember(diagram) { DiagramJsonCodec.encode(diagram) },
                onSketchChange = { sketchCode = it },
                onApplyDiagramJson = { jsonStr ->
                    try {
                        val parsed = DiagramJsonCodec.decode(jsonStr)
                        if (parsed.parts.isEmpty()) {
                            "Error: No valid parts found in JSON"
                        } else {
                            diagram = parsed
                            fitToScreen(canvasSize, parsed)
                            null
                        }
                    } catch (e: Exception) {
                        "Error: ${e.message}"
                    }
                },
                modifier = Modifier.weight(1f)
            )
        } else if (activeTab == SimMainTab.ARENA) {
            MotionTestArena(
                diagram = diagram,
                snapshot = snapshot,
                isRunning = runState == SimRunState.RUNNING,
                componentInputs = componentInputs,
                onFeedbackUltrasonic = { distMap ->
                    distMap.forEach { (partId, distCm) ->
                        val cur = componentInputs[partId] ?: ComponentInputState()
                        componentInputs[partId] = cur.copy(distanceCm = distCm)
                    }
                },
                onUpdatePartInput = { partId, nextState ->
                    componentInputs[partId] = nextState
                },
                onProximityBeep = { hz -> arenaBeepHz = hz },
                onStartSim = { startSimulation() },
                onStopSim = { stopSimulation() },
                modifier = Modifier.weight(1f)
            )
        } else {
            // 3D Raised Simulation Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LabCardTop)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (runState == SimRunState.STOPPED) {
                    Surface(
                        onClick = { startSimulation() },
                        shape = CircleShape,
                        color = SimPlayGreen,
                        shadowElevation = 5.dp,
                        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(AppIconType.PLAY, tint = Color.White, size = 20.dp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = { showAddPicker = true },
                        shape = CircleShape,
                        color = SimAddBlue,
                        shadowElevation = 5.dp,
                        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(AppIconType.ADD, tint = Color.White, size = 20.dp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = {
                            wireMode = !wireMode
                            pendingPin = null
                        },
                        shape = CircleShape,
                        color = if (wireMode) SimPurple else LabCardSocket,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, if (wireMode) NeonPurple else CardBorder),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(AppIconType.WIRE, tint = Color.White, size = 19.dp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box {
                        Surface(
                            onClick = { showMoreMenu = true },
                            shape = CircleShape,
                            color = LabCardSocket,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AppIcon(AppIconType.MORE_VERT, tint = Color.White, size = 19.dp)
                            }
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Undo (${undoStack.size})") },
                                enabled = undoStack.isNotEmpty(),
                                onClick = {
                                    undoStack.lastOrNull()?.let { prev ->
                                        redoStack = redoStack + diagram
                                        undoStack = undoStack.dropLast(1)
                                        diagram = prev
                                    }
                                    showMoreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Redo (${redoStack.size})") },
                                enabled = redoStack.isNotEmpty(),
                                onClick = {
                                    redoStack.lastOrNull()?.let { next ->
                                        undoStack = undoStack + diagram
                                        redoStack = redoStack.dropLast(1)
                                        diagram = next
                                    }
                                    showMoreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Fit to Screen") },
                                onClick = {
                                    fitToScreen(canvasSize, diagram)
                                    showMoreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reset Original Circuit") },
                                onClick = {
                                    commitDiagram(initialDiagram)
                                    sketchCode = initialSketch
                                    selectedPartId = null
                                    selectedWireId = null
                                    fitToScreen(canvasSize, initialDiagram)
                                    showMoreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear All Wires") },
                                onClick = {
                                    commitDiagram(diagram.copy(wires = emptyList()))
                                    selectedWireId = null
                                    showMoreMenu = false
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        onClick = { showIoTDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1565C0)
                    ) {
                        Text(
                            text = "IoT",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        onClick = { showLabPanel = !showLabPanel },
                        shape = RoundedCornerShape(14.dp),
                        color = if (showLabPanel) ArduinoTeal else Color(0xFF37474F)
                    ) {
                        Text(
                            text = if (showLabPanel) "Lab: ON" else "Lab Tools",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Surface(
                        onClick = { startSimulation() },
                        shape = CircleShape,
                        color = SimPlayGreen,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(AppIconType.RESTART, tint = Color.White, size = 20.dp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = { stopSimulation() },
                        shape = CircleShape,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(AppIconType.STOP, tint = Color.White, size = 18.dp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = {
                            runState = if (runState == SimRunState.RUNNING) SimRunState.PAUSED else SimRunState.RUNNING
                        },
                        shape = CircleShape,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AppIcon(
                                if (runState == SimRunState.PAUSED) AppIconType.PLAY else AppIconType.PAUSE,
                                tint = Color.White,
                                size = 19.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    val totalMs = snapshot.virtualMillis
                    val mins = (totalMs / 60_000).toString().padStart(2, '0')
                    val secs = ((totalMs / 1000) % 60).toString().padStart(2, '0')
                    val ms = (totalMs % 1000).toString().padStart(3, '0')
                    Text(
                        text = "$mins:$secs.$ms",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonCyan
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Surface(
                        onClick = { showIoTDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1565C0)
                    ) {
                        Text(
                            text = "IoT",
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Surface(
                        onClick = { showLabPanel = !showLabPanel },
                        shape = RoundedCornerShape(14.dp),
                        color = if (showLabPanel) ArduinoTeal else Color(0xFF37474F)
                    ) {
                        Text(
                            text = "Lab",
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Surface(
                        onClick = {
                            simSpeed = when {
                                simSpeed < 0.9f -> 1.0f
                                simSpeed < 1.5f -> 2.0f
                                else -> 0.5f
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = LabCardSocket,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = "${(simSpeed * 100).roundToInt()}%",
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            compileError?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFEBEE))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = err,
                        color = Color(0xFFC62828),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        compileError = null
                        activeTab = SimMainTab.CODE
                    }) {
                        Text("Edit Code", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (wireMode && runState == SimRunState.STOPPED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SimPurple.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (pendingPin == null) "Wire Mode: Tap a source pin"
                        else "Connecting from ${pendingPin!!.first}:${pendingPin!!.second} — tap target pin",
                        fontSize = 12.sp,
                        color = SimPurple,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    listOf("green", "red", "black", "blue", "orange", "yellow").forEach { cName ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(wireColorFromName(cName))
                                .clickable { activeWireColor = cName }
                        )
                    }
                }
            }

            // Selected wire quick bar (color & delete)
            val selWireId = selectedWireId
            if (selWireId != null && runState == SimRunState.STOPPED) {
                val selWire = diagram.wires.find { it.id == selWireId }
                if (selWire != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF282C34))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wire ${selWire.fromPartId}:${selWire.fromPin} → ${selWire.toPartId}:${selWire.toPin}",
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        listOf("green", "red", "black", "blue", "orange", "yellow").forEach { cName ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.5.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(wireColorFromName(cName))
                                    .clickable {
                                        commitDiagram(
                                            diagram.copy(
                                                wires = diagram.wires.map {
                                                    if (it.id == selWireId) it.copy(colorName = cName) else it
                                                }
                                            )
                                        )
                                    }
                            )
                        }
                        IconButton(onClick = {
                            commitDiagram(diagram.copy(wires = diagram.wires.filterNot { it.id == selWireId }))
                            selectedWireId = null
                        }) {
                            AppIcon(AppIconType.DELETE, tint = Color(0xFFEF5350), size = 18.dp)
                        }
                        IconButton(onClick = { selectedWireId = null }) {
                            AppIcon(AppIconType.CLOSE, tint = Color.White, size = 18.dp)
                        }
                    }
                }
            }

            // Safety Warning Banner with 1-Click Auto-Fix
            if (runState != SimRunState.STOPPED && snapshot.safetyWarnings.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3E0))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚠ ${snapshot.safetyWarnings.first()}",
                        color = Color(0xFFE65100),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            val (fixed, count) = CircuitSafetyFixer.fixDiagram(diagram)
                            if (count > 0) {
                                commitDiagram(fixed)
                                currentHardware?.let { hw ->
                                    snapshot = CircuitSolver.solve(fixed, hw, componentInputs.toMap())
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE65100)
                    ) {
                        Text(
                            text = "Fix Auto",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 4-Channel Logic Analyzer, Protocol Decoder & Multimeter Panel
            if (showLabPanel) {
                LabAnalyzerPanel(
                    snapshot = snapshot,
                    waveformSamples = waveformSamples,
                    multiChannelSamples = multiChannelSamples,
                    autoTankPhysics = autoTankPhysics,
                    onToggleAutoTank = { autoTankPhysics = !autoTankPhysics },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val selId = selectedPartId
            if (selId != null && runState == SimRunState.STOPPED) {
                val selPart = diagram.parts.find { it.id == selId }
                if (selPart != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF212429))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selPart.type.displayName} (${selPart.id})",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f).padding(start = 6.dp)
                        )
                        IconButton(onClick = {
                            diagram = diagram.copy(
                                parts = diagram.parts.map {
                                    if (it.id == selId) it.copy(rotation = (it.rotation + 90) % 360) else it
                                }
                            )
                        }) {
                            AppIcon(AppIconType.ROTATE, tint = Color.White, size = 18.dp)
                        }
                        IconButton(onClick = {
                            val newId = "${selPart.type.name.lowercase()}_${diagram.parts.size + 1}"
                            val copyPart = selPart.copy(id = newId, x = selPart.x + 28f, y = selPart.y + 28f)
                            diagram = diagram.copy(parts = diagram.parts + copyPart)
                            selectedPartId = newId
                        }) {
                            AppIcon(AppIconType.COPY, tint = Color.White, size = 18.dp)
                        }
                        IconButton(onClick = {
                            diagram = diagram.copy(
                                parts = diagram.parts.filterNot { it.id == selId },
                                wires = diagram.wires.filterNot { it.fromPartId == selId || it.toPartId == selId }
                            )
                            selectedPartId = null
                        }) {
                            AppIcon(AppIconType.DELETE, tint = Color(0xFFEF5350), size = 18.dp)
                        }
                        IconButton(onClick = { infoPartId = selId }) {
                            AppIcon(AppIconType.HELP, tint = Color(0xFF90CAF9), size = 18.dp)
                        }
                        IconButton(onClick = { selectedPartId = null }) {
                            AppIcon(AppIconType.CLOSE, tint = Color.White, size = 18.dp)
                        }
                    }
                }
            }

            // Always-fresh state references for unified pointer gesture loop
            val latestDiagram by rememberUpdatedState(diagram)
            val latestRunState by rememberUpdatedState(runState)
            val latestWireMode by rememberUpdatedState(wireMode)
            val latestPendingPin by rememberUpdatedState(pendingPin)
            val latestWireColor by rememberUpdatedState(activeWireColor)

            // Main Interactive Circuit Canvas with smooth 1-finger pan/drag, 2-finger pinch-zoom, and tap-to-inspect
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (darkCanvas) CanvasBgDark else CanvasBgLight)
                    .onSizeChanged { newSize ->
                        val wasZero = canvasSize == IntSize.Zero
                        canvasSize = newSize
                        if (wasZero) fitToScreen(newSize, diagram)
                    }
                    .pointerInput(Unit) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val startPos = firstDown.position
                            var totalMove = 0f
                            var isMultiTouch = false

                            // Check if 1-finger started on a draggable component in STOPPED mode
                            val startWx = (startPos.x - canvasPan.x) / canvasZoom
                            val startWy = (startPos.y - canvasPan.y) / canvasZoom
                            val hitOnDown = if (latestRunState == SimRunState.STOPPED && !latestWireMode) {
                                latestDiagram.parts.lastOrNull { part ->
                                    startWx >= part.x && startWx <= part.x + part.type.defaultWidth &&
                                        startWy >= part.y && startWy <= part.y + part.type.defaultHeight
                                }?.id
                            } else null

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount == 0) break

                                if (pressedCount >= 2) {
                                    isMultiTouch = true
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val oldZoom = canvasZoom
                                    val newZoom = (oldZoom * zoomChange).coerceIn(0.35f, 5.0f)
                                    val worldBefore = (centroid - canvasPan) / oldZoom
                                    canvasZoom = newZoom
                                    canvasPan = centroid - worldBefore * newZoom + panChange
                                    totalMove += panChange.getDistance() + 10f
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (!isMultiTouch) {
                                    val change = event.changes.first()
                                    val delta = change.position - change.previousPosition
                                    totalMove += delta.getDistance()
                                    if (totalMove > touchSlop) {
                                        if (hitOnDown != null) {
                                            selectedPartId = hitOnDown
                                            val dx = delta.x / canvasZoom
                                            val dy = delta.y / canvasZoom
                                            diagram = diagram.copy(
                                                parts = diagram.parts.map {
                                                    if (it.id == hitOnDown) it.copy(x = it.x + dx, y = it.y + dy) else it
                                                }
                                            )
                                        } else {
                                            // 1-finger pan anywhere on canvas!
                                            canvasPan += delta
                                        }
                                        change.consume()
                                    }
                                }
                            }

                            // Tap handling if finger didn't drag
                            if (!isMultiTouch && totalMove <= touchSlop) {
                                val wx = (startPos.x - canvasPan.x) / canvasZoom
                                val wy = (startPos.y - canvasPan.y) / canvasZoom

                                if (latestWireMode && latestRunState == SimRunState.STOPPED) {
                                    var hitPin: Pair<String, String>? = null
                                    var bestDist = 20f
                                    for (part in latestDiagram.parts) {
                                        for (pin in part.getPins()) {
                                            val (px, py) = part.pinWorldPos(pin.id)
                                            val d = hypot(wx - px, wy - py)
                                            if (d < bestDist) {
                                                bestDist = d
                                                hitPin = part.id to pin.id
                                            }
                                        }
                                    }
                                    if (hitPin != null) {
                                        val first = latestPendingPin
                                        if (first == null) {
                                            pendingPin = hitPin
                                        } else if (first != hitPin) {
                                            val newWire = WireConnection(
                                                id = "w_${latestDiagram.wires.size + 1}_${System.currentTimeMillis() % 1000}",
                                                fromPartId = first.first,
                                                fromPin = first.second,
                                                toPartId = hitPin.first,
                                                toPin = hitPin.second,
                                                colorName = latestWireColor
                                            )
                                            diagram = latestDiagram.copy(wires = latestDiagram.wires + newWire)
                                            pendingPin = null
                                        }
                                    } else {
                                        pendingPin = null
                                    }
                                } else {
                                    val hit = latestDiagram.parts.lastOrNull { part ->
                                        wx >= part.x && wx <= part.x + part.type.defaultWidth &&
                                            wy >= part.y && wy <= part.y + part.type.defaultHeight
                                    }
                                    if (latestRunState == SimRunState.STOPPED) {
                                        if (hit != null && hit.id == selectedPartId && hit.type in displayAndCameraTypes) {
                                            inspectedDisplayId = hit.id
                                        } else if (hit != null) {
                                            selectedPartId = hit.id
                                            selectedWireId = null
                                        } else {
                                            selectedPartId = null
                                            // Check if user tapped near a wire
                                            val pMap = latestDiagram.parts.associateBy { it.id }
                                            selectedWireId = latestDiagram.wires.firstOrNull { w ->
                                                val p1 = pMap[w.fromPartId]?.pinWorldPos(w.fromPin) ?: return@firstOrNull false
                                                val p2 = pMap[w.toPartId]?.pinWorldPos(w.toPin) ?: return@firstOrNull false
                                                val midX = (p1.first + p2.first) / 2f
                                                val midY = (p1.second + p2.second) / 2f
                                                hypot(wx - p1.first, wy - p1.second) < 18f ||
                                                    hypot(wx - p2.first, wy - p2.second) < 18f ||
                                                    hypot(wx - midX, wy - midY) < 20f
                                            }?.id
                                        }
                                    } else if (hit != null) {
                                        val cur = componentInputs[hit.id] ?: ComponentInputState()
                                        when (hit.type) {
                                            ComponentType.PUSHBUTTON, ComponentType.TOUCH_TTP223,
                                            ComponentType.VIBRATION_SW420, ComponentType.IR_RECEIVER -> {
                                                componentInputs[hit.id] = cur.copy(pressed = !cur.pressed)
                                            }
                                            ComponentType.SLIDE_SWITCH, ComponentType.DIP_SWITCH_8,
                                            ComponentType.IR_OBSTACLE, ComponentType.HALL_MAGNETIC -> {
                                                componentInputs[hit.id] = cur.copy(switchOn = !cur.switchOn)
                                            }
                                            ComponentType.PIR_MOTION -> {
                                                componentInputs[hit.id] = cur.copy(motionDetected = !cur.motionDetected)
                                            }
                                            ComponentType.MFRC522_RFID -> {
                                                componentInputs[hit.id] = cur.copy(rfidTagActive = !cur.rfidTagActive)
                                            }
                                            in displayAndCameraTypes -> {
                                                inspectedDisplayId = hit.id
                                            }
                                            else -> {
                                                selectedPartId = hit.id
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = 24f * canvasZoom
                    if (gridStep >= 8f) {
                        val dotColor = if (darkCanvas) Color(0xFF2D333B) else Color(0xFFD0D7DE)
                        var gx = ((canvasPan.x % gridStep) + gridStep) % gridStep
                        while (gx < size.width) {
                            var gy = ((canvasPan.y % gridStep) + gridStep) % gridStep
                            while (gy < size.height) {
                                drawCircle(dotColor, 1.3f, Offset(gx, gy))
                                gy += gridStep
                            }
                            gx += gridStep
                        }
                    }

                    translate(canvasPan.x, canvasPan.y) {
                        scale(canvasZoom, canvasZoom, Offset.Zero) {
                            for (part in diagram.parts) {
                                val out = snapshot.outputs[part.id] ?: ComponentOutputState()
                                val inp = componentInputs[part.id] ?: ComponentInputState()
                                translate(part.x, part.y) {
                                    drawHardwareComponent(
                                        component = part,
                                        output = out,
                                        input = inp,
                                        builtinLed = if (runState != SimRunState.STOPPED) snapshot.boardBuiltinLed else false,
                                        isSelected = (part.id == selectedPartId && runState == SimRunState.STOPPED),
                                        showPins = true
                                    )
                                }
                            }

                            val partMap = diagram.parts.associateBy { it.id }
                            diagram.wires.forEachIndexed { idx, w ->
                                val p1 = partMap[w.fromPartId]?.pinWorldPos(w.fromPin) ?: return@forEachIndexed
                                val p2 = partMap[w.toPartId]?.pinWorldPos(w.toPin) ?: return@forEachIndexed
                                val path = buildOrthogonalWirePath(p1.first, p1.second, p2.first, p2.second, idx)
                                if (w.id == selectedWireId && runState == SimRunState.STOPPED) {
                                    drawPath(
                                        path,
                                        Color(0xFFFFD54F),
                                        style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(
                                    path,
                                    wireColorFromName(w.colorName),
                                    style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }

                            pendingPin?.let { (pid, pinId) ->
                                partMap[pid]?.pinWorldPos(pinId)?.let { (px, py) ->
                                    drawCircle(SimPurple, radius = 8f, center = Offset(px, py), style = Stroke(2.5f))
                                }
                            }
                        }
                    }
                }

                // Quick "Zoom Output" pill if circuit has any Display or Camera
                val firstDisplay = diagram.parts.firstOrNull { it.type in displayAndCameraTypes }
                if (firstDisplay != null) {
                    Surface(
                        onClick = { inspectedDisplayId = firstDisplay.id },
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF1E293B).copy(alpha = 0.88f),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIcon(AppIconType.SEARCH, tint = Color(0xFF80CBC4), size = 15.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Zoom Display / Output",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Floating Zoom Controls (+ / % / - / Fit) at top-right of canvas
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LabCardTop.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "−",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier
                                .clickable { zoomAroundCenter(0.75f) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "${(canvasZoom * 100).roundToInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArduinoTeal,
                            modifier = Modifier
                                .clickable { fitToScreen(canvasSize, diagram) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "+",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier
                                .clickable { zoomAroundCenter(1.35f) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .clickable { fitToScreen(canvasSize, diagram) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            AppIcon(AppIconType.FIT, tint = TextPrimary, size = 16.dp)
                        }
                    }
                }
            }

            // Live Interactive Controls Strip for ALL sensors & inputs
            val interactiveParts = diagram.parts.filter {
                it.type in setOf(
                    ComponentType.PUSHBUTTON, ComponentType.SLIDE_SWITCH, ComponentType.DIP_SWITCH_8,
                    ComponentType.POTENTIOMETER, ComponentType.ANALOG_JOYSTICK, ComponentType.ROTARY_ENCODER,
                    ComponentType.IR_RECEIVER, ComponentType.TOUCH_TTP223,
                    ComponentType.LDR_SENSOR, ComponentType.MQ2_GAS, ComponentType.NTC_TEMP,
                    ComponentType.DHT22, ComponentType.DS18B20_TEMP, ComponentType.ULTRASONIC_HCSR04,
                    ComponentType.PIR_MOTION, ComponentType.SOIL_MOISTURE, ComponentType.RAIN_SENSOR,
                    ComponentType.SOUND_SENSOR, ComponentType.FLAME_SENSOR, ComponentType.IR_OBSTACLE,
                    ComponentType.HALL_MAGNETIC, ComponentType.VIBRATION_SW420,
                    ComponentType.MPU6050_IMU, ComponentType.BMP180_PRESSURE, ComponentType.AIR_PRESSURE_MPS20N,
                    ComponentType.MFRC522_RFID, ComponentType.HX711_LOAD_CELL, ComponentType.COLOR_TCS3200,
                    ComponentType.KEYPAD_4X4, ComponentType.ESP32_CAM, ComponentType.CAMERA_OV7670
                )
            }
            if (interactiveParts.isNotEmpty() && runState != SimRunState.STOPPED) {
                LiveInputsStrip(
                    parts = interactiveParts,
                    inputs = componentInputs,
                    onUpdate = { id, state -> componentInputs[id] = state }
                )
            }

            SerialMonitorPanel(
                serialText = serialText,
                expanded = serialExpanded,
                autoScroll = serialAutoScroll,
                serialInput = serialInput,
                onSerialInputChange = { serialInput = it },
                onSendSerial = {
                    if (serialInput.isNotEmpty()) {
                        currentHardware?.enqueueSerialInput(serialInput + "\n")
                        serialText += "> $serialInput\n"
                        serialInput = ""
                    }
                },
                onToggleExpand = { serialExpanded = !serialExpanded },
                onToggleAutoScroll = { serialAutoScroll = !serialAutoScroll },
                onClear = { serialText = "" }
            )
        }
    }

    // Zoomed Display & Camera Inspector Modal!
    inspectedDisplayId?.let { dispId ->
        val part = diagram.parts.find { it.id == dispId }
        if (part != null) {
            val out = snapshot.outputs[part.id] ?: ComponentOutputState()
            val inp = componentInputs[part.id] ?: ComponentInputState()
            DisplayInspectorDialog(
                part = part,
                output = out,
                input = inp,
                builtinLed = snapshot.boardBuiltinLed,
                onUpdateInput = { componentInputs[part.id] = it },
                onDismiss = { inspectedDisplayId = null }
            )
        }
    }

    if (showIoTDialog) {
        VirtualIoTDashboardDialog(
            diagram = diagram,
            snapshot = snapshot,
            componentInputs = componentInputs,
            virtualSwitches = currentHardware?.virtualSwitches ?: emptyMap(),
            onToggleSwitch = { vPin, next ->
                currentHardware?.virtualSwitches?.put(vPin, next)
            },
            onDismiss = { showIoTDialog = false }
        )
    }

    if (showAddPicker) {
        ComponentPickerDialog(
            onDismiss = { showAddPicker = false },
            onSelectComponent = { type ->
                val id = "${type.name.lowercase().take(6)}_${diagram.parts.size + 1}"
                val centerX = (canvasSize.width / 2f - canvasPan.x) / canvasZoom - type.defaultWidth / 2f
                val centerY = (canvasSize.height / 2f - canvasPan.y) / canvasZoom - type.defaultHeight / 2f
                val newPart = CircuitComponent(
                    id = id,
                    type = type,
                    x = centerX.coerceIn(-400f, 900f),
                    y = centerY.coerceIn(-400f, 900f)
                )
                diagram = diagram.copy(parts = diagram.parts + newPart)
                selectedPartId = id
                showAddPicker = false
            }
        )
    }

    infoPartId?.let { pid ->
        val part = diagram.parts.find { it.id == pid }
        if (part != null) {
            AlertDialog(
                onDismissRequest = { infoPartId = null },
                title = { Text("${part.type.displayName} (${part.id})", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(part.type.description, fontSize = 13.sp, color = TextSecondary)
                        Text("Pins: ${part.getPins().joinToString(", ") { it.id }}", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        if (part.type == ComponentType.LED) {
                            Text("LED Color:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("red", "green", "yellow", "blue", "white").forEach { col ->
                                    Surface(
                                        onClick = {
                                            diagram = diagram.copy(
                                                parts = diagram.parts.map {
                                                    if (it.id == pid) it.copy(attrs = it.attrs + ("color" to col)) else it
                                                }
                                            )
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (part.attrs["color"] == col) ArduinoTeal else Color(0xFFF1F5F9)
                                    ) {
                                        Text(
                                            text = col,
                                            color = if (part.attrs["color"] == col) Color.White else TextPrimary,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { infoPartId = null }) { Text("Done", color = ArduinoTeal) }
                }
            )
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Leave simulation", fontWeight = FontWeight.Bold) },
            text = { Text("Leave the simulation and return to the previous screen?") },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveDialog = false
                    stopSimulation()
                    onBack()
                }) {
                    Text("YES, EXIT", fontWeight = FontWeight.Bold, color = Color(0xFF5D4037))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("NO", fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun DisplayInspectorDialog(
    part: CircuitComponent,
    output: ComponentOutputState,
    input: ComponentInputState,
    builtinLed: Boolean,
    onUpdateInput: (ComponentInputState) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF151922),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${part.type.displayName} (Zoomed Output)",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFF80CBC4))
                    }
                }

                if (part.type == ComponentType.ESP32_CAM || part.type == ComponentType.CAMERA_OV7670) {
                    // Simulated live camera viewfinder
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0E14))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val scene = input.cameraSceneIndex % 3
                            val bg = when (scene) {
                                0 -> Color(0xFF102A43)
                                1 -> Color(0xFF1B4332)
                                else -> Color(0xFF2D1E2F)
                            }
                            drawRect(bg)
                            // Simulated camera subject + HUD reticle
                            drawCircle(
                                color = if (output.cameraFlashOn) Color(0xFFFFF59D) else Color(0xFF4FC3F7),
                                radius = 42f,
                                center = Offset(size.width * 0.5f, size.height * 0.5f)
                            )
                            drawRect(
                                color = Color(0xFF69F0AE),
                                topLeft = Offset(size.width * 0.25f, size.height * 0.20f),
                                size = Size(size.width * 0.50f, size.height * 0.60f),
                                style = Stroke(2f)
                            )
                        }
                        Text(
                            text = if (output.cameraFlashOn) "CAM LIVE • FLASH ON • 640x480" else "CAM LIVE • 640x480 • VGA",
                            color = Color(0xFF69F0AE),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateInput(input.copy(cameraSceneIndex = input.cameraSceneIndex + 1)) },
                            colors = ButtonDefaults.buttonColors(containerColor = ArduinoTeal)
                        ) {
                            Text("Switch Camera Scene", fontSize = 12.sp)
                        }
                    }
                } else {
                    // Large zoomed vector render of the Display component!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0F141A))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val s = minOf(
                                size.width / part.type.defaultWidth,
                                size.height / part.type.defaultHeight
                            ) * 0.92f
                            val dx = (size.width - part.type.defaultWidth * s) / 2f
                            val dy = (size.height - part.type.defaultHeight * s) / 2f
                            translate(dx, dy) {
                                scale(s, s, Offset.Zero) {
                                    drawHardwareComponent(
                                        component = part.copy(rotation = 0),
                                        output = output,
                                        input = input,
                                        builtinLed = builtinLed,
                                        isSelected = false,
                                        showPins = false
                                    )
                                }
                            }
                        }
                    }
                    if (part.type == ComponentType.LCD_16X2) {
                        Text(
                            text = "Line 1: ${output.lcdState.line0.take(16)}\nLine 2: ${output.lcdState.line1.take(16)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color(0xFFB2FF59)
                        )
                    } else if (part.type == ComponentType.LCD_20X4) {
                        Text(
                            text = "L1: ${output.lcdState.line0.take(20)}\nL2: ${output.lcdState.line1.take(20)}\nL3: ${output.lcdState.line2.take(20)}\nL4: ${output.lcdState.line3.take(20)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFFB2FF59)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveInputsStrip(
    parts: List<CircuitComponent>,
    inputs: Map<String, ComponentInputState>,
    onUpdate: (String, ComponentInputState) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LabDockBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        parts.forEach { part ->
            val state = inputs[part.id] ?: ComponentInputState()
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LabCardTop,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (part.type) {
                        ComponentType.PUSHBUTTON, ComponentType.TOUCH_TTP223,
                        ComponentType.VIBRATION_SW420, ComponentType.IR_RECEIVER -> {
                            val label = when (part.type) {
                                ComponentType.TOUCH_TTP223 -> if (state.pressed) "Touch: ON" else "Touch Pad"
                                ComponentType.VIBRATION_SW420 -> if (state.pressed) "Shaking!" else "Shake Sensor"
                                ComponentType.IR_RECEIVER -> if (state.pressed) "IR Pulse!" else "Send IR Signal"
                                else -> if (state.pressed) "Button: PRESSED" else "Press Button"
                            }
                            Button(
                                onClick = { onUpdate(part.id, state.copy(pressed = !state.pressed)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.pressed) SimPlayGreen else SimAddBlue
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(label, fontSize = 12.sp)
                            }
                        }
                        ComponentType.SLIDE_SWITCH, ComponentType.DIP_SWITCH_8,
                        ComponentType.IR_OBSTACLE, ComponentType.HALL_MAGNETIC -> {
                            val label = when (part.type) {
                                ComponentType.IR_OBSTACLE -> "Obstacle"
                                ComponentType.HALL_MAGNETIC -> "Magnet"
                                ComponentType.DIP_SWITCH_8 -> "DIP Bank"
                                else -> "Switch"
                            }
                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = state.switchOn,
                                onCheckedChange = { onUpdate(part.id, state.copy(switchOn = it)) }
                            )
                        }
                        ComponentType.PIR_MOTION -> {
                            Button(
                                onClick = { onUpdate(part.id, state.copy(motionDetected = !state.motionDetected)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.motionDetected) Color(0xFFEF6C00) else Color(0xFF546E7A)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (state.motionDetected) "Motion: ACTIVE" else "Trigger PIR",
                                    fontSize = 12.sp
                                )
                            }
                        }
                        ComponentType.MFRC522_RFID -> {
                            Button(
                                onClick = { onUpdate(part.id, state.copy(rfidTagActive = !state.rfidTagActive)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.rfidTagActive) SimPlayGreen else SimAddBlue
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (state.rfidTagActive) "RFID: Tag Present" else "Tap RFID Card",
                                    fontSize = 12.sp
                                )
                            }
                        }
                        ComponentType.ESP32_CAM, ComponentType.CAMERA_OV7670 -> {
                            Button(
                                onClick = { onUpdate(part.id, state.copy(cameraSceneIndex = state.cameraSceneIndex + 1)) },
                                colors = ButtonDefaults.buttonColors(containerColor = ArduinoTeal),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Cam Scene #${(state.cameraSceneIndex % 3) + 1}", fontSize = 12.sp)
                            }
                        }
                        ComponentType.AIR_PRESSURE_MPS20N -> {
                            Column(modifier = Modifier.width(165.dp)) {
                                Text("Air: ${(state.analogLevel * 400).roundToInt()} kPa", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = state.analogLevel,
                                    onValueChange = { onUpdate(part.id, state.copy(analogLevel = it)) },
                                    modifier = Modifier.height(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { onUpdate(part.id, state.copy(airLeak = !state.airLeak)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.airLeak) Color(0xFF0288D1) else Color(0xFF546E7A)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (state.airLeak) "Air Hiss: ON" else "Test Air Leak", fontSize = 11.sp)
                            }
                        }
                        ComponentType.KEYPAD_4X4 -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("1", "2", "3", "A", "*", "#").forEach { key ->
                                    Surface(
                                        onClick = { onUpdate(part.id, state.copy(lastKeyPressed = key)) },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (state.lastKeyPressed == key) ArduinoTeal else Color(0xFF1565C0)
                                    ) {
                                        Text(
                                            text = key,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        ComponentType.POTENTIOMETER, ComponentType.LDR_SENSOR, ComponentType.MQ2_GAS,
                        ComponentType.SOIL_MOISTURE, ComponentType.RAIN_SENSOR, ComponentType.SOUND_SENSOR,
                        ComponentType.FLAME_SENSOR, ComponentType.MPU6050_IMU, ComponentType.BMP180_PRESSURE,
                        ComponentType.HX711_LOAD_CELL, ComponentType.COLOR_TCS3200,
                        ComponentType.ANALOG_JOYSTICK, ComponentType.ROTARY_ENCODER -> {
                            val label = when (part.type) {
                                ComponentType.LDR_SENSOR -> "Light ${(state.analogLevel * 1023).roundToInt()}"
                                ComponentType.MQ2_GAS -> "Gas ${(state.analogLevel * 1023).roundToInt()}"
                                ComponentType.SOIL_MOISTURE -> "Soil ${(state.analogLevel * 100).roundToInt()}%"
                                ComponentType.RAIN_SENSOR -> "Rain ${(state.analogLevel * 100).roundToInt()}%"
                                ComponentType.SOUND_SENSOR -> "Sound ${(state.analogLevel * 100).roundToInt()}dB"
                                ComponentType.FLAME_SENSOR -> "Flame ${(state.analogLevel * 100).roundToInt()}%"
                                ComponentType.HX711_LOAD_CELL -> "Weight ${(state.analogLevel * 5000).roundToInt()}g"
                                ComponentType.BMP180_PRESSURE -> "Pres ${(950 + state.analogLevel * 120).roundToInt()}hPa"
                                ComponentType.MPU6050_IMU -> "Tilt ${((state.analogLevel - 0.5f) * 180).roundToInt()}°"
                                ComponentType.ANALOG_JOYSTICK -> "Joy X ${(state.analogLevel * 1023).roundToInt()}"
                                ComponentType.ROTARY_ENCODER -> "Dial ${(state.analogLevel * 360).roundToInt()}°"
                                else -> "Analog ${(state.analogLevel * 1023).roundToInt()}"
                            }
                            Column(modifier = Modifier.width(155.dp)) {
                                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Slider(
                                    value = state.analogLevel,
                                    onValueChange = { onUpdate(part.id, state.copy(analogLevel = it)) },
                                    modifier = Modifier.height(26.dp)
                                )
                            }
                        }
                        ComponentType.NTC_TEMP, ComponentType.DS18B20_TEMP -> {
                            Column(modifier = Modifier.width(155.dp)) {
                                Text("Temp: ${state.tempC.roundToInt()}°C", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = state.tempC,
                                    onValueChange = { onUpdate(part.id, state.copy(tempC = it)) },
                                    valueRange = -10f..75f,
                                    modifier = Modifier.height(26.dp)
                                )
                            }
                        }
                        ComponentType.DHT22 -> {
                            Column(modifier = Modifier.width(155.dp)) {
                                Text("DHT: ${state.tempC.roundToInt()}°C / ${state.humidity.roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = state.tempC,
                                    onValueChange = { onUpdate(part.id, state.copy(tempC = it)) },
                                    valueRange = 0f..60f,
                                    modifier = Modifier.height(26.dp)
                                )
                            }
                        }
                        ComponentType.ULTRASONIC_HCSR04 -> {
                            Column(modifier = Modifier.width(165.dp)) {
                                Text("Distance: ${state.distanceCm.roundToInt()} cm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = state.distanceCm,
                                    onValueChange = { onUpdate(part.id, state.copy(distanceCm = it)) },
                                    valueRange = 4f..250f,
                                    modifier = Modifier.height(26.dp)
                                )
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
private fun LabAnalyzerPanel(
    snapshot: SimulationSnapshot,
    waveformSamples: List<Float>,
    multiChannelSamples: Map<String, List<Float>>,
    autoTankPhysics: Boolean,
    onToggleAutoTank: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channelColors = listOf(
        Color(0xFF34D399),
        Color(0xFF38BDF8),
        Color(0xFFFACC15),
        Color(0xFFF472B6)
    )
    val estHours9v = if (snapshot.totalCurrentMa > 1f) (500f / snapshot.totalCurrentMa) else 0f

    Column(
        modifier = modifier
            .background(Color(0xFF111827))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "4-Ch Logic Analyzer & Multimeter",
                color = Color(0xFF80CBC4),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${snapshot.totalCurrentMa.roundToInt()} mA (${"%.1f".format(estHours9v)}h/9V) • I2C:${if (snapshot.i2cActive) "ON" else "–"} SPI:${if (snapshot.spiActive) "ON" else "–"}",
                color = Color(0xFF9CA3AF),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF030712))
        ) {
            drawLine(Color(0xFF1F2937), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
            val entries = multiChannelSamples.entries.toList()
            if (entries.isNotEmpty()) {
                val bandH = size.height / entries.size.coerceAtLeast(1)
                entries.forEachIndexed { chIdx, (_, samples) ->
                    if (samples.size >= 2) {
                        val p = Path()
                        val col = channelColors[chIdx % channelColors.size]
                        val bandTop = chIdx * bandH
                        samples.forEachIndexed { idx, v ->
                            val x = idx * (size.width / (samples.size - 1).coerceAtLeast(1))
                            val y = bandTop + bandH - ((v / 5.2f).coerceIn(0f, 1f) * (bandH - 5f) + 2.5f)
                            if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(p, col, style = Stroke(width = 1.9f, cap = StrokeCap.Round))
                    }
                }
            } else if (waveformSamples.size >= 2) {
                val p = Path()
                waveformSamples.forEachIndexed { idx, v ->
                    val x = idx * (size.width / (waveformSamples.size - 1).coerceAtLeast(1))
                    val y = size.height - ((v / 5.2f).coerceIn(0f, 1f) * (size.height - 8f) + 4f)
                    if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, Color(0xFF34D399), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val activePins = snapshot.pinVoltages.entries.take(5).joinToString("  ") { (pin, v) ->
                val duty = snapshot.pinPwmDuty[pin]
                if (duty != null && duty in 1..99) "$pin:${"%.1f".format(v)}V(${duty}%)" else "$pin:${"%.1f".format(v)}V"
            }.ifEmpty { "Probe: Run simulation to inspect pins" }
            Text(
                text = activePins,
                color = Color(0xFFFDE68A),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = onToggleAutoTank,
                shape = RoundedCornerShape(8.dp),
                color = if (autoTankPhysics) Color(0xFF065F46) else Color(0xFF374151)
            ) {
                Text(
                    text = if (autoTankPhysics) "Tank:Auto" else "Tank:Man",
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        if (snapshot.protocolEvents.isNotEmpty()) {
            Text(
                text = "Bus: ${snapshot.protocolEvents.takeLast(3).joinToString("  |  ")}",
                color = Color(0xFF93C5FD),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VirtualIoTDashboardDialog(
    diagram: CircuitDiagram,
    snapshot: SimulationSnapshot,
    componentInputs: Map<String, ComponentInputState>,
    virtualSwitches: Map<Int, Boolean>,
    onToggleSwitch: (Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val airPart = diagram.parts.firstOrNull { it.type == ComponentType.AIR_PRESSURE_MPS20N }
    val airKpa = airPart?.let { ((componentInputs[it.id]?.analogLevel ?: 0.5f) * 400f).roundToInt() }
    val dhtPart = diagram.parts.firstOrNull { it.type == ComponentType.DHT22 || it.type == ComponentType.DS18B20_TEMP }
    val tempC = dhtPart?.let { componentInputs[it.id]?.tempC ?: 24.5f }
    val usPart = diagram.parts.firstOrNull { it.type == ComponentType.ULTRASONIC_HCSR04 }
    val distCm = usPart?.let { (componentInputs[it.id]?.distanceCm ?: 85f).roundToInt() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Virtual IoT Mobile Dashboard",
                        color = Color(0xFF64FFDA),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFF94A3B8))
                    }
                }
                Text(
                    text = "Power Draw: ${snapshot.totalCurrentMa.roundToInt()} mA • Virtual Time: ${snapshot.virtualMillis} ms",
                    color = Color(0xFFFDE68A),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (airKpa != null) {
                        Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("AIR PRESSURE", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                Text("$airKpa kPa", color = Color(0xFF38BDF8), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (tempC != null) {
                        Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("TEMP", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                Text("${"%.1f".format(tempC)} °C", color = Color(0xFF4ADE80), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (distCm != null) {
                        Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("DISTANCE", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                Text("$distCm cm", color = Color(0xFFFACC15), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (snapshot.iotTelemetry.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        snapshot.iotTelemetry.entries.forEach { (k, v) ->
                            Text("$k : $v", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
                Text("Virtual Cloud Switches (V0–V3)", color = Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0..3).forEach { vPin ->
                        val active = virtualSwitches[vPin] == true
                        Surface(
                            onClick = { onToggleSwitch(vPin, !active) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) ArduinoTeal else Color(0xFF334155),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text("V$vPin ${if (active) "ON" else "OFF"}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SerialMonitorPanel(
    serialText: String,
    expanded: Boolean,
    autoScroll: Boolean,
    serialInput: String,
    onSerialInputChange: (String) -> Unit,
    onSendSerial: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onClear: () -> Unit
) {
    val scroll = rememberScrollState()
    LaunchedEffect(serialText, autoScroll, expanded) {
        if (autoScroll && expanded) {
            scroll.animateScrollTo(scroll.maxValue)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SerialBg)
    ) {
        HorizontalDivider(color = CardBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LabDockBg)
                .clickable { onToggleExpand() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(AppIconType.TERMINAL, tint = NeonTeal, size = 16.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (serialText.isEmpty()) "Serial Monitor (Tap to expand)" else "Serial Monitor",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleAutoScroll, modifier = Modifier.size(30.dp)) {
                AppIcon(if (autoScroll) AppIconType.PAUSE else AppIconType.PLAY, tint = TextSecondary, size = 15.dp)
            }
            IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                AppIcon(AppIconType.TRASH, tint = TextSecondary, size = 15.dp)
            }
            IconButton(onClick = onToggleExpand, modifier = Modifier.size(30.dp)) {
                AppIcon(if (expanded) AppIconType.CHEVRON_DOWN else AppIconType.CHEVRON_UP, tint = TextSecondary, size = 15.dp)
            }
        }

        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(SerialBg)
                    .verticalScroll(scroll)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = serialText.ifEmpty { "Serial output will appear here when simulation runs..." },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = if (serialText.isEmpty()) TextSecondary else NeonTeal
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LabDockBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = serialInput,
                    onValueChange = onSerialInputChange,
                    placeholder = { Text("Send serial input...", fontSize = 12.sp, color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSendSerial) {
                    AppIcon(AppIconType.SEND, tint = NeonTeal, size = 20.dp)
                }
            }
        }
    }
}
