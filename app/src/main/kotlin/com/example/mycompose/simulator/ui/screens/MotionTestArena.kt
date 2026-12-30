package com.example.mycompose.simulator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.ComponentOutputState
import com.example.mycompose.simulator.engine.SimulationSnapshot
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.ui.components.drawHardwareComponent
import com.example.mycompose.simulator.ui.theme.ActionBlue
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.LocalLabPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ArenaVehicleMode(val label: String) {
    BENCH("3D Circuit Bench"),
    CAR("RC Car / Rover"),
    DRONE("Quad Drone"),
    HELICOPTER("Helicopter"),
    ARM("Servo Arm"),
    AIR_TANK("Air Pipeline")
}

// Wide 16.0m x 16.0m Open Proving Ground (X, Y in [-8.0 .. +8.0] meters = 1600 cm x 1600 cm)
private const val WORLD_HALF = 8.0f

private enum class ObstacleStyle {
    GLASS_TOWER,
    BRICK_BUILDING,
    HANGAR,
    WOOD_CRATE,
    HAZARD_BARRIER
}

private data class WorldObstacle(
    val x: Float,
    val y: Float,
    val hx: Float,
    val hy: Float,
    val halfHeight: Float,
    val style: ObstacleStyle,
    val topColor: Color,
    val sideColor: Color,
    val accentColor: Color,
    val label: String
)

// Spaced well clear of origin Helipad (0,0) and Car spawn (-1.6, -2.0) for long-distance driving & flight
private val worldObstacles = listOf(
    WorldObstacle(
        x = +3.9f, y = +3.8f, hx = 0.85f, hy = 0.75f, halfHeight = 1.25f,
        style = ObstacleStyle.GLASS_TOWER,
        topColor = Color(0xFF475569), sideColor = Color(0xFF1E3A5F), accentColor = Color(0xFF38BDF8),
        label = "Tech Tower"
    ),
    WorldObstacle(
        x = -4.1f, y = +3.6f, hx = 0.75f, hy = 0.90f, halfHeight = 1.05f,
        style = ObstacleStyle.BRICK_BUILDING,
        topColor = Color(0xFF64748B), sideColor = Color(0xFF7C2D12), accentColor = Color(0xFFFDE68A),
        label = "Control Bldg"
    ),
    WorldObstacle(
        x = +4.2f, y = -3.6f, hx = 1.05f, hy = 0.80f, halfHeight = 0.72f,
        style = ObstacleStyle.HANGAR,
        topColor = Color(0xFF64748B), sideColor = Color(0xFF334155), accentColor = Color(0xFF22D3EE),
        label = "Drone Hangar"
    ),
    WorldObstacle(
        x = -3.8f, y = -3.7f, hx = 0.55f, hy = 0.55f, halfHeight = 0.50f,
        style = ObstacleStyle.WOOD_CRATE,
        topColor = Color(0xFFD97706), sideColor = Color(0xFF92400E), accentColor = Color(0xFFFBBF24),
        label = "Cargo Crate"
    ),
    WorldObstacle(
        x = +0.2f, y = -5.4f, hx = 1.45f, hy = 0.24f, halfHeight = 0.30f,
        style = ObstacleStyle.HAZARD_BARRIER,
        topColor = Color(0xFFF59E0B), sideColor = Color(0xFF1E293B), accentColor = Color(0xFFFACC15),
        label = "South Barrier"
    ),
    WorldObstacle(
        x = -0.3f, y = +5.6f, hx = 0.70f, hy = 0.55f, halfHeight = 0.55f,
        style = ObstacleStyle.WOOD_CRATE,
        topColor = Color(0xFF059669), sideColor = Color(0xFF065F46), accentColor = Color(0xFF6EE7B7),
        label = "Supply Depot"
    )
)

private fun addObstacleWithDetails(
    out: MutableList<SceneQuad>,
    ob: WorldObstacle,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float
) {
    val c = Vec3(ob.x, ob.y, ob.halfHeight)
    val hs = Vec3(ob.hx, ob.hy, ob.halfHeight)
    addLitBox(
        out, c, hs, 0f,
        topColor = ob.topColor,
        sideColor = ob.sideColor,
        frontColor = ob.sideColor,
        camTarget = camTarget, w = w, h = h, yawDeg = yawDeg, pitchDeg = pitchDeg, camDist = camDist,
        edgeColor = Color(0x55E2E8F0)
    )

    val x0 = ob.x - ob.hx; val x1 = ob.x + ob.hx
    val y0 = ob.y - ob.hy; val y1 = ob.y + ob.hy
    val zTop = ob.halfHeight * 2f

    when (ob.style) {
        ObstacleStyle.GLASS_TOWER, ObstacleStyle.BRICK_BUILDING -> {
            // Rooftop parapet trim + AC/Solar box
            addLitBox(
                out, Vec3(ob.x, ob.y, zTop + 0.06f), Vec3(ob.hx * 0.42f, ob.hy * 0.42f, 0.06f), 0f,
                topColor = Color(0xFF94A3B8), sideColor = Color(0xFF475569), frontColor = Color(0xFF64748B),
                camTarget = camTarget, w = w, h = h, yawDeg = yawDeg, pitchDeg = pitchDeg, camDist = camDist,
                edgeColor = Color(0x66FFFFFF)
            )
            // Multi-story illuminated & glass window rows on all 4 walls
            val floors = if (ob.style == ObstacleStyle.GLASS_TOWER) 4 else 3
            val cols = 3
            val winGlow = if (ob.style == ObstacleStyle.GLASS_TOWER) Color(0xFF7DD3FC) else Color(0xFFFDE68A)
            val winDark = Color(0xFF0F172A)
            val eps = 0.012f

            for (fl in 0 until floors) {
                val zLo = 0.28f + fl * ((zTop - 0.38f) / floors)
                val zHi = zLo + ((zTop - 0.38f) / floors) * 0.56f
                for (col in 0 until cols) {
                    val lit = ((fl + col) % 3 != 1)
                    val colFill = if (lit) winGlow else winDark
                    val u0 = (col + 0.18f) / cols
                    val u1 = (col + 0.82f) / cols

                    val wx0 = x0 + (x1 - x0) * u0
                    val wx1 = x0 + (x1 - x0) * u1
                    addLitQuad(
                        out, Vec3(wx0, y0 - eps, zLo), Vec3(wx1, y0 - eps, zLo),
                        Vec3(wx1, y0 - eps, zHi), Vec3(wx0, y0 - eps, zHi),
                        colFill, camTarget, w, h, yawDeg, pitchDeg, camDist,
                        stroke = Color(0x550F172A), applyLighting = !lit, depthBias = -0.02f
                    )
                    addLitQuad(
                        out, Vec3(wx1, y1 + eps, zLo), Vec3(wx0, y1 + eps, zLo),
                        Vec3(wx0, y1 + eps, zHi), Vec3(wx1, y1 + eps, zHi),
                        colFill, camTarget, w, h, yawDeg, pitchDeg, camDist,
                        stroke = Color(0x550F172A), applyLighting = !lit, depthBias = -0.02f
                    )

                    val wy0 = y0 + (y1 - y0) * u0
                    val wy1 = y0 + (y1 - y0) * u1
                    addLitQuad(
                        out, Vec3(x1 + eps, wy0, zLo), Vec3(x1 + eps, wy1, zLo),
                        Vec3(x1 + eps, wy1, zHi), Vec3(x1 + eps, wy0, zHi),
                        colFill, camTarget, w, h, yawDeg, pitchDeg, camDist,
                        stroke = Color(0x550F172A), applyLighting = !lit, depthBias = -0.02f
                    )
                    addLitQuad(
                        out, Vec3(x0 - eps, wy1, zLo), Vec3(x0 - eps, wy0, zLo),
                        Vec3(x0 - eps, wy0, zHi), Vec3(x0 - eps, wy1, zHi),
                        colFill, camTarget, w, h, yawDeg, pitchDeg, camDist,
                        stroke = Color(0x550F172A), applyLighting = !lit, depthBias = -0.02f
                    )
                }
            }
        }

        ObstacleStyle.HANGAR -> {
            // Large dark cargo bay door + illuminated neon trim strip
            val eps = 0.012f
            addLitQuad(
                out, Vec3(ob.x - 0.52f, y0 - eps, 0.02f), Vec3(ob.x + 0.52f, y0 - eps, 0.02f),
                Vec3(ob.x + 0.52f, y0 - eps, zTop * 0.72f), Vec3(ob.x - 0.52f, y0 - eps, zTop * 0.72f),
                Color(0xFF0F172A), camTarget, w, h, yawDeg, pitchDeg, camDist,
                stroke = ob.accentColor, applyLighting = false, depthBias = -0.02f
            )
            addLitQuad(
                out, Vec3(x0 - eps, ob.y - 0.40f, zTop * 0.65f), Vec3(x0 - eps, ob.y + 0.40f, zTop * 0.65f),
                Vec3(x0 - eps, ob.y + 0.40f, zTop * 0.85f), Vec3(x0 - eps, ob.y - 0.40f, zTop * 0.85f),
                Color(0xFF38BDF8), camTarget, w, h, yawDeg, pitchDeg, camDist,
                stroke = null, applyLighting = false, depthBias = -0.02f
            )
        }

        ObstacleStyle.WOOD_CRATE -> {
            // Inset cargo crate panel & trim band on faces
            val eps = 0.012f
            val m = 0.14f
            addLitQuad(
                out, Vec3(x0 + m, y0 - eps, m), Vec3(x1 - m, y0 - eps, m),
                Vec3(x1 - m, y0 - eps, zTop - m), Vec3(x0 + m, y0 - eps, zTop - m),
                ob.accentColor.copy(alpha = 0.45f), camTarget, w, h, yawDeg, pitchDeg, camDist,
                stroke = ob.sideColor, depthBias = -0.02f
            )
            addLitQuad(
                out, Vec3(x1 + eps, y0 + m, m), Vec3(x1 + eps, y1 - m, m),
                Vec3(x1 + eps, y1 - m, zTop - m), Vec3(x1 + eps, y0 + m, zTop - m),
                ob.accentColor.copy(alpha = 0.45f), camTarget, w, h, yawDeg, pitchDeg, camDist,
                stroke = ob.sideColor, depthBias = -0.02f
            )
        }

        ObstacleStyle.HAZARD_BARRIER -> {
            // High-visibility amber/black chevron stripes along the front & back
            val stripes = 6
            val eps = 0.012f
            for (s in 0 until stripes) {
                val sx0 = x0 + (x1 - x0) * (s.toFloat() / stripes)
                val sx1 = x0 + (x1 - x0) * ((s + 1).toFloat() / stripes)
                val col = if (s % 2 == 0) Color(0xFFFACC15) else Color(0xFF0F172A)
                addLitQuad(
                    out, Vec3(sx0, y0 - eps, 0.08f), Vec3(sx1, y0 - eps, 0.08f),
                    Vec3(sx1, y0 - eps, zTop - 0.06f), Vec3(sx0, y0 - eps, zTop - 0.06f),
                    col, camTarget, w, h, yawDeg, pitchDeg, camDist,
                    applyLighting = s % 2 != 0, depthBias = -0.02f
                )
                addLitQuad(
                    out, Vec3(sx1, y1 + eps, 0.08f), Vec3(sx0, y1 + eps, 0.08f),
                    Vec3(sx0, y1 + eps, zTop - 0.06f), Vec3(sx1, y1 + eps, zTop - 0.06f),
                    col, camTarget, w, h, yawDeg, pitchDeg, camDist,
                    applyLighting = s % 2 != 0, depthBias = -0.02f
                )
            }
        }
    }
}

@Composable
private fun HoldControlPadButton(
    label: String,
    activeColor: Color = ArduinoTeal,
    onHoldChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = CircleShape,
        color = if (pressed) activeColor else Color(0xCC1E293B),
        border = BorderStroke(1.5.dp, if (pressed) Color.White else Color(0xFF475569)),
        modifier = Modifier
            .size(44.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onHoldChange(false)
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = Color.White,
                fontSize = if (label.length > 1) 11.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun MotionTestArena(
    diagram: CircuitDiagram,
    snapshot: SimulationSnapshot,
    isRunning: Boolean,
    componentInputs: Map<String, ComponentInputState>,
    onFeedbackUltrasonic: (Map<String, Float>) -> Unit,
    onUpdatePartInput: ((String, ComponentInputState) -> Unit)? = null,
    onProximityBeep: (Int) -> Unit = {},
    onStartSim: () -> Unit,
    onStopSim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPressureRig = remember(diagram.parts) {
        diagram.parts.any {
            it.type == ComponentType.AIR_PRESSURE_MPS20N ||
                it.type == ComponentType.BMP180_PRESSURE
        } || (
            diagram.parts.any { it.type == ComponentType.POTENTIOMETER } &&
                diagram.parts.any {
                    it.type == ComponentType.BUZZER ||
                        it.type == ComponentType.OLED_SSD1306 ||
                        it.type == ComponentType.TFT_ILI9341 ||
                        it.type == ComponentType.RELAY_MODULE
                }
            )
    }
    val pressurePart = remember(diagram.parts) {
        diagram.parts.firstOrNull { it.type == ComponentType.AIR_PRESSURE_MPS20N }
            ?: diagram.parts.firstOrNull { it.type == ComponentType.BMP180_PRESSURE }
            ?: diagram.parts.firstOrNull { it.type == ComponentType.POTENTIOMETER }
    }
    val defaultMode = remember(diagram.parts) {
        when {
            diagram.parts.any { it.type == ComponentType.AIR_PRESSURE_MPS20N || it.type == ComponentType.BMP180_PRESSURE } -> ArenaVehicleMode.AIR_TANK
            diagram.parts.any { it.type == ComponentType.QUAD_DRONE_FC } -> ArenaVehicleMode.DRONE
            diagram.parts.any { it.type == ComponentType.HELI_BLDC_ROTOR } -> ArenaVehicleMode.HELICOPTER
            diagram.parts.any {
                it.type == ComponentType.DC_MOTOR_L298N ||
                    it.type == ComponentType.DC_TT_MOTOR ||
                    it.type == ComponentType.CAR_CHASSIS_4WD
            } -> ArenaVehicleMode.CAR
            hasPressureRig -> ArenaVehicleMode.AIR_TANK
            diagram.parts.any { it.type == ComponentType.STEPPER_28BYJ48 } -> ArenaVehicleMode.ARM
            else -> ArenaVehicleMode.BENCH
        }
    }
    var mode by remember(defaultMode) { mutableStateOf(defaultMode) }
    var is3DView by remember { mutableStateOf(true) }
    var manualPlay by remember { mutableStateOf(false) }
    var camYawDeg by remember { mutableFloatStateOf(22f) }
    var camPitchDeg by remember { mutableFloatStateOf(20f) }
    var camZoom by remember { mutableFloatStateOf(1.0f) }

    // Manual Game Controls state
    var holdFwd by remember { mutableStateOf(false) }
    var holdBack by remember { mutableStateOf(false) }
    var holdLeft by remember { mutableStateOf(false) }
    var holdRight by remember { mutableStateOf(false) }
    var holdUp by remember { mutableStateOf(false) }
    var holdDown by remember { mutableStateOf(false) }

    // RC Car world coordinates in 16m x 16m arena
    var carX by remember { mutableFloatStateOf(-1.6f) }
    var carY by remember { mutableFloatStateOf(-1.8f) }
    var carHeadingDeg by remember { mutableFloatStateOf(35f) }
    var wheelSpinDeg by remember { mutableFloatStateOf(0f) }
    var wheelSteerDeg by remember { mutableFloatStateOf(0f) }
    var carSpeedCmS by remember { mutableFloatStateOf(0f) }
    var sonarDistances by remember { mutableStateOf(listOf(400f, 400f, 400f, 400f)) }

    // Helicopter & Drone 3D world flight coordinates
    var airX by remember { mutableFloatStateOf(0f) }
    var airY by remember { mutableFloatStateOf(0f) }
    var airHeadingDeg by remember { mutableFloatStateOf(25f) }
    var heliAltMeters by remember { mutableFloatStateOf(0f) }
    var heliVelMs by remember { mutableFloatStateOf(0f) }
    var rotorAngleDeg by remember { mutableFloatStateOf(0f) }
    var rotorRpm by remember { mutableFloatStateOf(0f) }
    var heliPitchDeg by remember { mutableFloatStateOf(0f) }

    // Collision & realistic parking-radar feedback
    var collisionBanner by remember { mutableStateOf<String?>(null) }
    var collisionTicks by remember { mutableIntStateOf(0) }
    var collisionCount by remember { mutableIntStateOf(0) }
    var beepPhaseTick by remember { mutableIntStateOf(0) }
    var pumpPhase by remember { mutableFloatStateOf(0f) }
    var flowPhase by remember { mutableFloatStateOf(0f) }
    var lowAlarmLatched by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onProximityBeep(0) }
    }

    // Derive live actuator drive from SimulationSnapshot
    val chassisOut = diagram.parts.firstOrNull { it.type == ComponentType.CAR_CHASSIS_4WD }
        ?.let { snapshot.outputs[it.id] }
    val ttMotors = diagram.parts.filter { it.type == ComponentType.DC_TT_MOTOR }
        .mapNotNull { snapshot.outputs[it.id]?.motorRpm }
    val l298Motors = diagram.parts.filter { it.type == ComponentType.DC_MOTOR_L298N }
        .mapNotNull { snapshot.outputs[it.id]?.motorRpm }
    val heliRotorRpm = diagram.parts.firstOrNull { it.type == ComponentType.HELI_BLDC_ROTOR }
        ?.let { snapshot.outputs[it.id]?.motorRpm }
    val droneOut = diagram.parts.firstOrNull { it.type == ComponentType.QUAD_DRONE_FC }
        ?.let { snapshot.outputs[it.id] }
    val servoAngle = diagram.parts.firstOrNull { it.type == ComponentType.SERVO }
        ?.let { snapshot.outputs[it.id]?.servoAngle }
    val stepperAngle = diagram.parts.firstOrNull { it.type == ComponentType.STEPPER_28BYJ48 }
        ?.let { snapshot.outputs[it.id]?.stepperAngle } ?: 0f
    val anyRelayOn = diagram.parts.filter { it.type == ComponentType.RELAY_MODULE }
        .any { snapshot.outputs[it.id]?.relayActive == true }
    val anyLedLit = diagram.parts.any {
        val out = snapshot.outputs[it.id]
        (out?.ledBrightness ?: 0f) > 0.3f || (out?.rgbRed ?: 0f) > 0.3f
    } || snapshot.boardBuiltinLed
    val anyBuzzerActive = isRunning && (
        snapshot.outputs.values.any { it.buzzerActive } ||
            (snapshot.pinVoltages["8"] ?: 0f) > 1.5f ||
            (snapshot.pinVoltages["9"] ?: 0f) > 1.5f
        )

    val motorRpm = when {
        chassisOut != null && abs(chassisOut.motorRpm) > 0.01f -> chassisOut.motorRpm
        ttMotors.isNotEmpty() -> ttMotors.average().toFloat()
        l298Motors.isNotEmpty() -> l298Motors.average().toFloat()
        else -> null
    }

    val pinDriveForward = if (!isRunning) 0f else when {
        motorRpm != null -> motorRpm
        anyRelayOn -> 0.85f
        (snapshot.pinVoltages["9"] ?: 0f) > 1.5f -> (snapshot.pinVoltages["9"]!! / 5f).coerceIn(0f, 1f)
        (snapshot.pinVoltages["5"] ?: 0f) > 1.5f -> (snapshot.pinVoltages["5"]!! / 5f).coerceIn(0f, 1f)
        (snapshot.pinVoltages["2"] ?: 0f) > 1.5f -> 0.8f
        else -> 0f
    }
    val pinSteerDeg = if (!isRunning) 0f else when {
        ttMotors.size >= 2 && abs(ttMotors[0] - ttMotors[1]) > 0.05f -> (ttMotors[0] - ttMotors[1]) * 55f
        chassisOut != null && abs(chassisOut.servoAngle - 90f) > 1f -> (chassisOut.servoAngle - 90f) * 0.9f
        servoAngle != null -> (servoAngle - 90f) * 0.9f
        else -> 0f
    }
    val heliThrottlePct = if (!isRunning) 0f else when {
        droneOut != null -> abs(droneOut.motorRpm).coerceIn(0f, 1f)
        heliRotorRpm != null -> abs(heliRotorRpm).coerceIn(0f, 1f)
        servoAngle != null && abs(servoAngle - 90f) > 1f -> (servoAngle / 180f).coerceIn(0f, 1f)
        motorRpm != null -> abs(motorRpm).coerceIn(0f, 1f)
        anyRelayOn -> 0.78f
        snapshot.pinPwmDuty.isNotEmpty() -> (snapshot.pinPwmDuty.values.maxOrNull() ?: 0) / 100f
        else -> 0f
    }

    // Raycast in meters -> centimeters (HC-SR04 up to 400 cm)
    fun rayDistanceCm(ox: Float, oy: Float, angleDeg: Float, altZ: Float = 0.12f): Float {
        val rad = angleDeg * (PI / 180.0)
        var step = 0.08f
        while (step <= 4.00f) {
            val rx = ox + cos(rad).toFloat() * step
            val ry = oy + sin(rad).toFloat() * step
            val outOfBounds = abs(rx) >= (WORLD_HALF - 0.12f) || abs(ry) >= (WORLD_HALF - 0.12f)
            val hitOb = worldObstacles.any { ob ->
                altZ <= (ob.halfHeight * 2f + 0.10f) &&
                    rx in (ob.x - ob.hx)..(ob.x + ob.hx) &&
                    ry in (ob.y - ob.hy)..(ob.y + ob.hy)
            }
            if (outOfBounds || hitOb) return (step * 100f).coerceIn(8f, 400f)
            step += 0.06f
        }
        return 400f
    }

    fun hitObstacleAt(px: Float, py: Float, radius: Float, altZ: Float): WorldObstacle? {
        if (abs(px) >= WORLD_HALF - radius || abs(py) >= WORLD_HALF - radius) {
            return WorldObstacle(0f, 0f, 0f, 0f, 2f, ObstacleStyle.HAZARD_BARRIER, Color.Red, Color.Red, Color.Red, "Perimeter Wall")
        }
        return worldObstacles.firstOrNull { ob ->
            altZ <= (ob.halfHeight * 2f + 0.06f) &&
                px in (ob.x - ob.hx - radius)..(ob.x + ob.hx + radius) &&
                py in (ob.y - ob.hy - radius)..(ob.y + ob.hy + radius)
        }
    }

    // 30fps Physics + Proactive Auto Obstacle Avoidance + Realistic Parking-Radar Buzzer Loop
    LaunchedEffect(mode, isRunning, manualPlay) {
        while (true) {
            val dt = 0.033f
            beepPhaseTick = (beepPhaseTick + 1) % 60
            if (collisionTicks > 0) {
                collisionTicks--
                if (collisionTicks == 0) collisionBanner = null
            }

            when (mode) {
                ArenaVehicleMode.CAR -> {
                    val manualDrive = (if (holdFwd) 1f else 0f) - (if (holdBack) 1f else 0f)
                    val manualSteer = (if (holdRight) -1f else 0f) + (if (holdLeft) 1f else 0f)
                    val hasManualInput = abs(manualDrive) > 0.01f || abs(manualSteer) > 0.01f
                    val effDrive = if (manualPlay || hasManualInput) manualDrive else pinDriveForward

                    // Proactive autonomous steering when approaching buildings/walls
                    val frontMin = minOf(sonarDistances[0], sonarDistances[1])
                    val autoAvoidSteer = if (!manualPlay && !hasManualInput && abs(pinDriveForward) > 0.05f && frontMin < 95f) {
                        if (sonarDistances[0] >= sonarDistances[1]) +68f else -68f
                    } else 0f
                    val effSteer = if (manualPlay || hasManualInput) {
                        manualSteer * 72f
                    } else {
                        if (abs(pinSteerDeg) > 2f) pinSteerDeg else autoAvoidSteer
                    }
                    wheelSteerDeg = (effSteer * 0.42f).coerceIn(-30f, 30f)

                    val vWorld = effDrive * 1.45f // fast, smooth driving in 16m open proving ground
                    carSpeedCmS = effDrive * 185f
                    wheelSpinDeg = (wheelSpinDeg + effDrive * 28f) % 360f

                    if (abs(effDrive) > 0.03f || abs(effSteer) > 1f) {
                        val turnRate = if (effDrive < -0.05f && manualPlay) -effSteer else effSteer
                        carHeadingDeg = (carHeadingDeg + turnRate * dt * 1.95f) % 360f
                        val rad = carHeadingDeg * (PI / 180.0)
                        val nx = (carX + cos(rad).toFloat() * vWorld * dt).coerceIn(-WORLD_HALF + 0.28f, WORLD_HALF - 0.28f)
                        val ny = (carY + sin(rad).toFloat() * vWorld * dt).coerceIn(-WORLD_HALF + 0.28f, WORLD_HALF - 0.28f)
                        val hit = hitObstacleAt(nx, ny, radius = 0.28f, altZ = 0.14f)
                        if (hit == null) {
                            carX = nx
                            carY = ny
                        } else {
                            if (collisionTicks == 0) collisionCount++
                            collisionBanner = "HIT: ${hit.label}!"
                            collisionTicks = 24
                            if (!manualPlay) {
                                carHeadingDeg = (carHeadingDeg + 42f) % 360f
                            }
                        }
                    }

                    // 4-Directional Ultrasonic Sensors (Front-L, Front-R, Rear-L, Rear-R)
                    val rayOffsets = listOf(-22f, +22f, +158f, -158f)
                    val dists = rayOffsets.map { offset -> rayDistanceCm(carX, carY, carHeadingDeg + offset) }
                    sonarDistances = dists
                    val usParts = diagram.parts.filter { it.type == ComponentType.ULTRASONIC_HCSR04 }
                    if (isRunning && usParts.isNotEmpty()) {
                        val fb = mutableMapOf<String, Float>()
                        usParts.forEachIndexed { idx, us ->
                            fb[us.id] = if (usParts.size == 1) minOf(dists[0], dists[1]) else dists[idx % dists.size]
                        }
                        onFeedbackUltrasonic(fb)
                    }

                    val minDist = minOf(dists[0], dists[1], dists[2], dists[3])
                    val movingOrManual = isRunning || manualPlay || hasManualInput
                    val proxHz = when {
                        !movingOrManual -> 0
                        collisionTicks > 0 -> if ((beepPhaseTick / 2) % 2 == 0) 1850 else 1320
                        minDist < 38f -> 1550
                        minDist < 75f -> if ((beepPhaseTick / 3) % 2 == 0) 1150 else 0
                        minDist < 130f -> if ((beepPhaseTick / 8) % 2 == 0) 780 else 0
                        else -> 0
                    }
                    onProximityBeep(proxHz)
                }

                ArenaVehicleMode.HELICOPTER, ArenaVehicleMode.DRONE -> {
                    val manualAltAccel = when {
                        holdUp -> +11.5f
                        holdDown -> -11.5f
                        manualPlay -> if (heliAltMeters > 0.1f) -0.35f else 0f
                        else -> 0f
                    }
                    val activeFlight = isRunning || manualPlay || holdUp || holdDown || holdFwd || holdBack || holdLeft || holdRight
                    val effectiveThrottle = if (holdUp) 0.96f else if (manualPlay && heliAltMeters > 0.05f) 0.58f else heliThrottlePct
                    val targetRpm = effectiveThrottle * 3800f
                    rotorRpm += (targetRpm - rotorRpm) * 0.16f
                    rotorAngleDeg = (rotorAngleDeg + (rotorRpm / 3800f) * 58f + 3f) % 360f

                    if (activeFlight) {
                        val liftAccel = if (manualPlay || holdUp || holdDown) manualAltAccel else ((rotorRpm / 3800f) - 0.45f) * 14f
                        heliVelMs = (heliVelMs + liftAccel * dt).coerceIn(-8f, 8f)
                        if (manualPlay && !holdUp && !holdDown && heliAltMeters > 0.1f) heliVelMs *= 0.85f
                        heliAltMeters = (heliAltMeters + heliVelMs * dt).coerceIn(0f, 24f)
                        if (heliAltMeters <= 0f || heliAltMeters >= 24f) heliVelMs = 0f

                        val yawTurn = ((if (holdLeft) 1f else 0f) - (if (holdRight) 1f else 0f)) * 95f
                        airHeadingDeg = (airHeadingDeg + yawTurn * dt) % 360f
                        val fwdInput = (if (holdFwd) 1f else 0f) - (if (holdBack) 1f else 0f)
                        val hSpeed = fwdInput * 2.15f // spacious cruising speed across 16m arena
                        val rad = airHeadingDeg * (PI / 180.0)
                        val nx = (airX + cos(rad).toFloat() * hSpeed * dt).coerceIn(-WORLD_HALF + 0.35f, WORLD_HALF - 0.35f)
                        val ny = (airY + sin(rad).toFloat() * hSpeed * dt).coerceIn(-WORLD_HALF + 0.35f, WORLD_HALF - 0.35f)
                        val altWorldZ = (heliAltMeters / 24f) * 2.6f + 0.15f
                        val hit = hitObstacleAt(nx, ny, radius = 0.36f, altZ = altWorldZ)
                        if (hit == null) {
                            airX = nx
                            airY = ny
                        } else {
                            if (collisionTicks == 0) collisionCount++
                            collisionBanner = "HIT: ${hit.label}!"
                            collisionTicks = 24
                        }
                        heliPitchDeg = (heliVelMs * 1.4f + fwdInput * 10f).coerceIn(-16f, 16f)

                        val usParts = diagram.parts.filter { it.type == ComponentType.ULTRASONIC_HCSR04 }
                        if (isRunning && usParts.isNotEmpty()) {
                            onFeedbackUltrasonic(usParts.associate { it.id to (heliAltMeters * 100f).coerceIn(5f, 400f) })
                        }
                        val nearDist = rayDistanceCm(airX, airY, airHeadingDeg, altWorldZ)
                        val proxHz = when {
                            collisionTicks > 0 -> if ((beepPhaseTick / 2) % 2 == 0) 1850 else 1320
                            nearDist < 65f && heliAltMeters > 0.1f -> if ((beepPhaseTick / 3) % 2 == 0) 1150 else 0
                            else -> 0
                        }
                        onProximityBeep(proxHz)
                    } else {
                        heliVelMs = -3.5f
                        heliAltMeters = (heliAltMeters + heliVelMs * dt).coerceAtLeast(0f)
                        rotorRpm *= 0.92f
                        heliPitchDeg *= 0.85f
                        onProximityBeep(0)
                    }
                }

                ArenaVehicleMode.AIR_TANK -> {
                    val curInp = pressurePart?.let { componentInputs[it.id] }
                    val lvl = curInp?.analogLevel ?: 0.5f
                    val maxK = if (pressurePart?.type == ComponentType.POTENTIOMETER) 450f else 400f
                    val kpa = lvl * maxK
                    val leak = curInp?.airLeak == true
                    if (kpa < 180f || leak) {
                        lowAlarmLatched = true
                    } else if (kpa > 190f && !leak) {
                        lowAlarmLatched = false
                    }
                    val activeSpeed = if (isRunning) (0.014f + lvl * 0.068f) else 0.004f
                    flowPhase = (flowPhase + activeSpeed) % 1f
                    pumpPhase = (pumpPhase + if (isRunning) (0.18f + lvl * 0.25f) else 0.05f) % (2f * PI.toFloat())
                    val ringBuzzer = isRunning && (anyBuzzerActive || lowAlarmLatched)
                    onProximityBeep(if (ringBuzzer && (beepPhaseTick / 4) % 2 == 0) 1180 else 0)
                }

                ArenaVehicleMode.ARM, ArenaVehicleMode.BENCH -> {
                    if (isRunning) pumpPhase = (pumpPhase + 0.16f) % (2f * PI.toFloat())
                    onProximityBeep(0)
                }
            }
            delay(33L)
        }
    }

    val p = LocalLabPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgTop)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header + Auto/Manual + 2D/3D + Reset + Run
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val arenaTitle = when {
                    !is3DView -> "2D Tactical Map"
                    mode == ArenaVehicleMode.BENCH -> "3D Hardware Workbench"
                    mode == ArenaVehicleMode.AIR_TANK -> "3D Air Pipeline Studio"
                    mode == ArenaVehicleMode.ARM -> "3D Robotic Arm"
                    else -> "3D Proving Ground"
                }
                val arenaSub = when (mode) {
                    ArenaVehicleMode.BENCH -> "${diagram.parts.size} Parts • ${diagram.wires.size} 3D Wires"
                    ArenaVehicleMode.AIR_TANK -> "See-Through Pipe • Live Display • Buzzer"
                    ArenaVehicleMode.ARM -> "Servo & Stepper Kinematics"
                    else -> "16m × 16m Arena • ${if (manualPlay) "Manual Pad" else "Arduino Auto"}"
                }
                Text(
                    text = arenaTitle,
                    color = p.accentTeal,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = arenaSub,
                    color = p.textSecondary,
                    fontSize = 10.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (mode == ArenaVehicleMode.CAR || mode == ArenaVehicleMode.HELICOPTER || mode == ArenaVehicleMode.DRONE) {
                    Surface(
                        onClick = { manualPlay = !manualPlay },
                        shape = RoundedCornerShape(8.dp),
                        color = if (manualPlay) Color(0xFF10B981) else p.cardTop,
                        border = BorderStroke(1.dp, if (manualPlay) Color(0xFF34D399) else p.border)
                    ) {
                        Text(
                            text = if (manualPlay) "Manual" else "Auto",
                            color = if (manualPlay) Color.White else p.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    onClick = { is3DView = !is3DView },
                    shape = RoundedCornerShape(8.dp),
                    color = if (is3DView) Color(0xFF7C3AED) else p.cardTop,
                    border = BorderStroke(1.dp, if (is3DView) Color(0xFF8B5CF6) else p.border)
                ) {
                    Text(
                        text = if (is3DView) "3D" else "2D",
                        color = if (is3DView) Color.White else p.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        carX = -1.6f; carY = -1.8f; carHeadingDeg = 35f
                        airX = 0f; airY = 0f; airHeadingDeg = 25f
                        heliAltMeters = 0f; heliVelMs = 0f
                        collisionBanner = null; collisionCount = 0; collisionTicks = 0
                        camYawDeg = 32f; camPitchDeg = 24f; camZoom = 1.0f
                    },
                    border = BorderStroke(1.dp, p.border),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Reset", color = p.textPrimary, fontSize = 10.sp)
                }
                Button(
                    onClick = { if (isRunning) onStopSim() else onStartSim() },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) Color(0xFFE53935) else ActionBlue),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (isRunning) "Stop" else "Run", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Context-aware Mode Switcher (3D Circuit Bench is ALWAYS available alongside dynamic modes!)
        val matchedModes = remember(diagram.parts) {
            buildList {
                if (diagram.parts.any { it.type == ComponentType.QUAD_DRONE_FC }) add(ArenaVehicleMode.DRONE)
                if (diagram.parts.any { it.type == ComponentType.HELI_BLDC_ROTOR }) add(ArenaVehicleMode.HELICOPTER)
                if (diagram.parts.any {
                        it.type in setOf(ComponentType.DC_MOTOR_L298N, ComponentType.DC_TT_MOTOR, ComponentType.CAR_CHASSIS_4WD)
                    }
                ) add(ArenaVehicleMode.CAR)
                if (hasPressureRig || diagram.parts.any { it.type == ComponentType.BUZZER }) add(ArenaVehicleMode.AIR_TANK)
                if (diagram.parts.any { it.type == ComponentType.STEPPER_28BYJ48 || it.type == ComponentType.SERVO }) {
                    add(ArenaVehicleMode.ARM)
                }
                add(ArenaVehicleMode.BENCH)
            }.distinct()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            matchedModes.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { mode = m },
                    label = { Text(m.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArduinoTeal,
                        selectedLabelColor = Color.White,
                        containerColor = p.cardTop,
                        labelColor = p.textSecondary
                    )
                )
            }
        }

        // Interactive 2D / 3D Canvas + Game Arcade Controls Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (collisionTicks > 0 && collisionTicks % 4 < 2) Color(0xFF280B12) else Color(0xFF060A13))
                .pointerInput(is3DView) {
                    if (is3DView) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            camYawDeg = (camYawDeg + dragAmount.x * 0.35f) % 360f
                            camPitchDeg = (camPitchDeg + dragAmount.y * 0.25f).coerceIn(10f, 68f)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val baseDist = when (mode) {
                    ArenaVehicleMode.CAR -> 3.85f
                    ArenaVehicleMode.HELICOPTER, ArenaVehicleMode.DRONE -> 4.10f
                    ArenaVehicleMode.AIR_TANK -> 2.45f
                    ArenaVehicleMode.BENCH -> 2.55f
                    else -> 2.85f
                }
                val camDist = (baseDist / camZoom).coerceIn(1.4f, 9.5f)
                val camTarget = when (mode) {
                    ArenaVehicleMode.CAR -> Vec3(carX * 0.85f, carY * 0.85f, 0.14f)
                    ArenaVehicleMode.HELICOPTER, ArenaVehicleMode.DRONE -> Vec3(
                        airX * 0.85f,
                        airY * 0.85f,
                        ((heliAltMeters / 24f) * 2.5f).coerceIn(0f, 2.5f) * 0.55f + 0.15f
                    )
                    ArenaVehicleMode.AIR_TANK -> Vec3(0f, 0f, 0.34f)
                    ArenaVehicleMode.BENCH -> Vec3(0f, 0f, 0.06f)
                    else -> Vec3(0f, 0f, 0.12f)
                }

                if (is3DView) {
                    // 1. Sky-to-Horizon / Studio Backdrop
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = if (mode == ArenaVehicleMode.BENCH) {
                                listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569))
                            } else {
                                listOf(Color(0xFF081426), Color(0xFF173052), Color(0xFF0B1324))
                            }
                        )
                    )

                    // 2. Context-specific Ground / Workbench Surface
                    if (mode == ArenaVehicleMode.CAR || mode == ArenaVehicleMode.DRONE || mode == ArenaVehicleMode.HELICOPTER) {
                        val groundQuads = mutableListOf<SceneQuad>()
                        val stepG = WORLD_HALF / 2f
                        for (gx in -2 until 2) {
                            for (gy in -2 until 2) {
                                val xA = gx * stepG; val xB = (gx + 1) * stepG
                                val yA = gy * stepG; val yB = (gy + 1) * stepG
                                val tone = if ((gx + gy) % 2 == 0) Color(0xFF111A2B) else Color(0xFF142034)
                                addLitQuad(
                                    groundQuads,
                                    Vec3(xA, yA, 0f), Vec3(xB, yA, 0f), Vec3(xB, yB, 0f), Vec3(xA, yB, 0f),
                                    tone, camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                                    stroke = Color(0x2838BDF8), applyLighting = false, depthBias = 8f
                                )
                            }
                        }

                        // Main N-S and E-W Asphalt Avenues intersecting near center
                        addLitQuad(
                            groundQuads,
                            Vec3(-WORLD_HALF, -0.95f, 0.004f), Vec3(+WORLD_HALF, -0.95f, 0.004f),
                            Vec3(+WORLD_HALF, +0.95f, 0.004f), Vec3(-WORLD_HALF, +0.95f, 0.004f),
                            Color(0xFF1E293B), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            applyLighting = false, depthBias = 7.5f
                        )
                        addLitQuad(
                            groundQuads,
                            Vec3(-0.95f, -WORLD_HALF, 0.005f), Vec3(+0.95f, -WORLD_HALF, 0.005f),
                            Vec3(+0.95f, +WORLD_HALF, 0.005f), Vec3(-0.95f, +WORLD_HALF, 0.005f),
                            Color(0xFF1E293B), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            applyLighting = false, depthBias = 7.4f
                        )

                        // Concrete Helipad at (0, 0) with 'H'
                        addLitQuad(
                            groundQuads,
                            Vec3(-0.90f, -0.90f, 0.009f), Vec3(+0.90f, -0.90f, 0.009f),
                            Vec3(+0.90f, +0.90f, 0.009f), Vec3(-0.90f, +0.90f, 0.009f),
                            Color(0xFF283548), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            stroke = Color(0xFFFACC15), applyLighting = false, depthBias = 7.0f
                        )
                        addLitQuad(
                            groundQuads,
                            Vec3(-0.32f, -0.40f, 0.013f), Vec3(-0.18f, -0.40f, 0.013f),
                            Vec3(-0.18f, +0.40f, 0.013f), Vec3(-0.32f, +0.40f, 0.013f),
                            Color(0xFFFACC15), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            applyLighting = false, depthBias = 6.9f
                        )
                        addLitQuad(
                            groundQuads,
                            Vec3(+0.18f, -0.40f, 0.013f), Vec3(+0.32f, -0.40f, 0.013f),
                            Vec3(+0.32f, +0.40f, 0.013f), Vec3(+0.18f, +0.40f, 0.013f),
                            Color(0xFFFACC15), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            applyLighting = false, depthBias = 6.9f
                        )
                        addLitQuad(
                            groundQuads,
                            Vec3(-0.18f, -0.07f, 0.013f), Vec3(+0.18f, -0.07f, 0.013f),
                            Vec3(+0.18f, +0.07f, 0.013f), Vec3(-0.18f, +0.07f, 0.013f),
                            Color(0xFFFACC15), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            applyLighting = false, depthBias = 6.9f
                        )

                        groundQuads.sortedByDescending { it.avgDepth }.forEach { drawSceneQuad(it) }

                        val gridSteps = 16
                        for (i in -gridSteps..gridSteps) {
                            val t = (i.toFloat() / gridSteps) * WORLD_HALF
                            val isBorder = abs(i) == gridSteps
                            val col = if (isBorder) Color(0xFF38BDF8) else Color(0x2294A3B8)
                            drawLine3D(Vec3(t, -WORLD_HALF, 0.002f), Vec3(t, +WORLD_HALF, 0.002f), col, if (isBorder) 2.5f else 0.9f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            drawLine3D(Vec3(-WORLD_HALF, t, 0.002f), Vec3(+WORLD_HALF, t, 0.002f), col, if (isBorder) 2.5f else 0.9f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                        }
                        for (d in -7..7) {
                            if (abs(d) > 1) {
                                val a = d.toFloat()
                                drawLine3D(Vec3(a - 0.25f, 0f, 0.01f), Vec3(a + 0.25f, 0f, 0.01f), Color(0xFFF8FAFC), 2f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                drawLine3D(Vec3(0f, a - 0.25f, 0.01f), Vec3(0f, a + 0.25f, 0.01f), Color(0xFFF8FAFC), 2f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            }
                        }
                    } else if (mode != ArenaVehicleMode.BENCH) {
                        // Clean Pneumatic / Robotics Lab Workbench Floor
                        val benchQuads = mutableListOf<SceneQuad>()
                        addLitQuad(
                            benchQuads,
                            Vec3(-1.75f, -0.82f, 0f), Vec3(+1.75f, -0.82f, 0f),
                            Vec3(+1.75f, +0.82f, 0f), Vec3(-1.75f, +0.82f, 0f),
                            Color(0xFF101B2E), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                            stroke = Color(0x5538BDF8), applyLighting = false, depthBias = 6f
                        )
                        benchQuads.forEach { drawSceneQuad(it) }
                        for (i in -6..6) {
                            val gx = i * 0.28f
                            drawLine3D(Vec3(gx, -0.82f, 0.003f), Vec3(gx, +0.82f, 0.003f), Color(0x2238BDF8), 1f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                        }
                        for (j in -3..3) {
                            val gy = j * 0.26f
                            drawLine3D(Vec3(-1.75f, gy, 0.003f), Vec3(+1.75f, gy, 0.003f), Color(0x2238BDF8), 1f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                        }
                    }

                    // 3. Unified Depth-Sorted 3D Scene (Obstacles + Vehicles)
                    val sceneQuads = mutableListOf<SceneQuad>()

                    when (mode) {
                        ArenaVehicleMode.CAR, ArenaVehicleMode.DRONE, ArenaVehicleMode.HELICOPTER -> {
                            // Low Perimeter Jersey Safety Barriers on 4 arena edges
                            val wallH = 0.22f
                            addLitBox(sceneQuads, Vec3(0f, +WORLD_HALF, wallH), Vec3(WORLD_HALF, 0.14f, wallH), 0f, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF475569), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x4438BDF8))
                            addLitBox(sceneQuads, Vec3(0f, -WORLD_HALF, wallH), Vec3(WORLD_HALF, 0.14f, wallH), 0f, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF475569), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x4438BDF8))
                            addLitBox(sceneQuads, Vec3(+WORLD_HALF, 0f, wallH), Vec3(0.14f, WORLD_HALF, wallH), 0f, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF475569), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x4438BDF8))
                            addLitBox(sceneQuads, Vec3(-WORLD_HALF, 0f, wallH), Vec3(0.14f, WORLD_HALF, wallH), 0f, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF475569), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x4438BDF8))

                            // All 6 Textured Buildings, Hangar, Crates & Hazard Barrier
                            for (ob in worldObstacles) {
                                addObstacleWithDetails(sceneQuads, ob, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            }

                            if (mode == ArenaVehicleMode.CAR) {
                                val cr = carHeadingDeg * (PI / 180.0)
                                val fX = cos(cr).toFloat(); val fY = sin(cr).toFloat()
                                val rX = -fY; val rY = fX
                                fun cPt(lx: Float, ly: Float, lz: Float) = Vec3(
                                    carX + fX * lx + rX * ly,
                                    carY + fY * lx + rY * ly,
                                    lz
                                )

                                // Car Drop Shadow
                                addLitBox(
                                    sceneQuads, cPt(0f, 0f, 0.008f), Vec3(0.32f, 0.19f, 0.005f), carHeadingDeg,
                                    Color(0x88000000), Color(0x88000000), Color(0x88000000),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, edgeColor = null, applyLighting = false, depthBias = 0.2f
                                )

                                // 4 Tires (Front wheels pivot with wheelSteerDeg!) + Alloy Rims
                                listOf(
                                    Triple(+0.18f, +0.165f, true),
                                    Triple(+0.18f, -0.165f, true),
                                    Triple(-0.18f, +0.165f, false),
                                    Triple(-0.18f, -0.165f, false)
                                ).forEach { (lx, ly, isFront) ->
                                    val wDeg = carHeadingDeg + if (isFront) wheelSteerDeg else 0f
                                    // Rubber tire
                                    addLitBox(
                                        sceneQuads, cPt(lx, ly, 0.075f), Vec3(0.085f, 0.036f, 0.075f), wDeg,
                                        Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF0F172A),
                                        camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x44475569)
                                    )
                                    // Silver Alloy Rim Hub
                                    addLitBox(
                                        sceneQuads, cPt(lx, ly + if (ly > 0) 0.01f else -0.01f, 0.075f), Vec3(0.044f, 0.038f, 0.044f), wDeg,
                                        Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFCBD5E1),
                                        camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x66FFFFFF)
                                    )
                                }

                                // Lower Chassis Body + Front Bumper + Chrome Grille
                                addLitBox(
                                    sceneQuads, cPt(0f, 0f, 0.135f), Vec3(0.285f, 0.145f, 0.060f), carHeadingDeg,
                                    Color(0xFF0EA5E9), Color(0xFF0369A1), Color(0xFF0284C7),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x66BAE6FD)
                                )
                                addLitBox(
                                    sceneQuads, cPt(+0.285f, 0f, 0.115f), Vec3(0.022f, 0.135f, 0.034f), carHeadingDeg,
                                    Color(0xFF64748B), Color(0xFF1E293B), Color(0xFF94A3B8),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x88FFFFFF)
                                )
                                // Rear Spoiler Wing
                                addLitBox(
                                    sceneQuads, cPt(-0.255f, 0f, 0.22f), Vec3(0.042f, 0.145f, 0.014f), carHeadingDeg,
                                    Color(0xFF0F172A), Color(0xFF020617), Color(0xFF334155),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x5538BDF8)
                                )
                                // Glass Cabin + Roofline
                                addLitBox(
                                    sceneQuads, cPt(-0.025f, 0f, 0.235f), Vec3(0.145f, 0.115f, 0.052f), carHeadingDeg,
                                    Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFFBAE6FD),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x99E0F2FE)
                                )
                                // Rooftop HC-SR04 Ultrasonic Sensor Turret
                                addLitBox(
                                    sceneQuads, cPt(+0.05f, 0f, 0.31f), Vec3(0.032f, 0.068f, 0.026f), carHeadingDeg,
                                    Color(0xFF10B981), Color(0xFF065F46), Color(0xFFE2E8F0),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x886EE7B7)
                                )

                                // Headlight Ground Beam Cones when active
                                if (anyLedLit || isRunning || manualPlay) {
                                    val coneCol = if (collisionTicks > 0) Color(0x44EF4444) else Color(0x33FEF08A)
                                    addLitQuad(
                                        sceneQuads,
                                        cPt(+0.29f, -0.09f, 0.02f), cPt(+0.95f, -0.26f, 0.02f),
                                        cPt(+0.95f, +0.26f, 0.02f), cPt(+0.29f, +0.09f, 0.02f),
                                        coneCol, camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                                        applyLighting = false, depthBias = 0.05f
                                    )
                                }

                                // Translucent 3D Ultrasonic Radar Fan Sweeps (FL, FR, RL, RR)
                                val raySpecs = listOf(
                                    Triple(-22f, Color(0xFF22D3EE), 8f),
                                    Triple(+22f, Color(0xFF38BDF8), 8f),
                                    Triple(+158f, Color(0xFFFB923C), 8f),
                                    Triple(-158f, Color(0xFFFBBF24), 8f)
                                )
                                raySpecs.forEachIndexed { idx, (off, col, halfFan) ->
                                    val dM = (sonarDistances[idx] / 100f).coerceAtMost(3.4f)
                                    val a1 = (carHeadingDeg + off - halfFan) * (PI / 180.0)
                                    val a2 = (carHeadingDeg + off + halfFan) * (PI / 180.0)
                                    val origin = Vec3(carX, carY, 0.18f)
                                    val e1 = Vec3(carX + cos(a1).toFloat() * dM, carY + sin(a1).toFloat() * dM, 0.12f)
                                    val e2 = Vec3(carX + cos(a2).toFloat() * dM, carY + sin(a2).toFloat() * dM, 0.12f)
                                    val sweepCol = when {
                                        sonarDistances[idx] < 40f -> Color(0x55EF4444)
                                        sonarDistances[idx] < 95f -> Color(0x44F59E0B)
                                        else -> col.copy(alpha = 0.24f)
                                    }
                                    addLitQuad(
                                        sceneQuads, origin, e1, e2, origin,
                                        sweepCol, camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                                        stroke = sweepCol.copy(alpha = 0.65f), applyLighting = false, depthBias = 0.1f
                                    )
                                }
                            } else if (mode == ArenaVehicleMode.DRONE) {
                                val altZ = (heliAltMeters / 24f).coerceIn(0f, 1f) * 2.5f
                                val sh = (0.34f * (1f - (altZ / 3.2f) * 0.42f)).coerceAtLeast(0.14f)
                                addLitBox(
                                    sceneQuads, Vec3(airX, airY, 0.018f), Vec3(sh, sh, 0.004f), airHeadingDeg,
                                    Color(0x88000000), Color(0x88000000), Color(0x88000000),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, edgeColor = null, applyLighting = false
                                )
                                val hr = airHeadingDeg * (PI / 180.0)
                                val ca = cos(hr).toFloat(); val sa = sin(hr).toFloat()
                                fun dPt(lx: Float, ly: Float, lz: Float) = Vec3(airX + lx * ca - ly * sa, airY + lx * sa + ly * ca, altZ + lz)

                                // Landing Skids + Camera Gimbal Dome
                                addLitBox(sceneQuads, dPt(0f, +0.11f, 0.045f), Vec3(0.16f, 0.016f, 0.016f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF64748B), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, dPt(0f, -0.11f, 0.045f), Vec3(0.16f, 0.016f, 0.016f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF64748B), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, dPt(+0.08f, 0f, 0.095f), Vec3(0.055f, 0.055f, 0.045f), airHeadingDeg, Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF38BDF8), camTarget, w, h, camYawDeg, camPitchDeg, camDist)

                                // Central Flight Controller Canopy
                                addLitBox(sceneQuads, dPt(0f, 0f, 0.165f), Vec3(0.145f, 0.115f, 0.052f), airHeadingDeg, Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFF0284C7), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x88BAE6FD))
                                // 4 Angled X-Arms + Motor Bells
                                listOf(Pair(+0.26f, +0.26f), Pair(+0.26f, -0.26f), Pair(-0.26f, +0.26f), Pair(-0.26f, -0.26f)).forEach { (mx, my) ->
                                    val armAngle = airHeadingDeg + if (mx * my > 0) 45f else -45f
                                    addLitBox(sceneQuads, dPt(mx * 0.52f, my * 0.52f, 0.165f), Vec3(0.18f, 0.020f, 0.016f), armAngle, Color(0xFF64748B), Color(0xFF1E293B), Color(0xFF334155), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                    addLitBox(sceneQuads, dPt(mx, my, 0.185f), Vec3(0.036f, 0.036f, 0.032f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF475569), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                }
                            } else {
                                // HELICOPTER Detailed 3D Model
                                val altZ = (heliAltMeters / 24f).coerceIn(0f, 1f) * 2.5f
                                val sh = (0.34f * (1f - (altZ / 3.2f) * 0.42f)).coerceAtLeast(0.14f)
                                addLitBox(
                                    sceneQuads, Vec3(airX, airY, 0.018f), Vec3(sh * 1.15f, sh * 0.65f, 0.004f), airHeadingDeg,
                                    Color(0x88000000), Color(0x88000000), Color(0x88000000),
                                    camTarget, w, h, camYawDeg, camPitchDeg, camDist, edgeColor = null, applyLighting = false
                                )

                                val hr = airHeadingDeg * (PI / 180.0)
                                val ca = cos(hr).toFloat(); val sa = sin(hr).toFloat()
                                fun hPt(lx: Float, ly: Float, lz: Float) = Vec3(airX + lx * ca - ly * sa, airY + lx * sa + ly * ca, altZ + lz)

                                // Landing Skids + Cross Struts
                                addLitBox(sceneQuads, hPt(0f, +0.135f, 0.045f), Vec3(0.28f, 0.016f, 0.015f), airHeadingDeg, Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFF94A3B8), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(0f, -0.135f, 0.045f), Vec3(0.28f, 0.016f, 0.015f), airHeadingDeg, Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFF94A3B8), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(+0.11f, +0.09f, 0.085f), Vec3(0.016f, 0.035f, 0.038f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFF64748B), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(+0.11f, -0.09f, 0.085f), Vec3(0.016f, 0.035f, 0.038f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFF64748B), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(-0.11f, +0.09f, 0.085f), Vec3(0.016f, 0.035f, 0.038f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFF64748B), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(-0.11f, -0.09f, 0.085f), Vec3(0.016f, 0.035f, 0.038f), airHeadingDeg, Color(0xFF94A3B8), Color(0xFF475569), Color(0xFF64748B), camTarget, w, h, camYawDeg, camPitchDeg, camDist)

                                // Tapered Tail Boom + Horizontal Stabilizer + Vertical Tail Fin
                                addLitBox(sceneQuads, hPt(-0.36f, 0f, 0.21f), Vec3(0.28f, 0.028f, 0.028f), airHeadingDeg, Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFFCBD5E1), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x66FFFFFF))
                                addLitBox(sceneQuads, hPt(-0.46f, 0f, 0.21f), Vec3(0.045f, 0.145f, 0.012f), airHeadingDeg, Color(0xFFEF4444), Color(0xFF991B1B), Color(0xFFDC2626), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(-0.62f, 0f, 0.27f), Vec3(0.048f, 0.016f, 0.105f), airHeadingDeg, Color(0xFFEF4444), Color(0xFF991B1B), Color(0xFFDC2626), camTarget, w, h, camYawDeg, camPitchDeg, camDist)

                                // Rescue Red Main Fuselage + Upper Turbine Cowling + Nose Glass Bubble Canopy
                                addLitBox(sceneQuads, hPt(-0.02f, 0f, 0.20f), Vec3(0.22f, 0.135f, 0.105f), airHeadingDeg, Color(0xFFEF4444), Color(0xFF991B1B), Color(0xFFDC2626), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x66FECACA))
                                addLitBox(sceneQuads, hPt(-0.04f, 0f, 0.32f), Vec3(0.14f, 0.075f, 0.042f), airHeadingDeg, Color(0xFFF1F5F9), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                addLitBox(sceneQuads, hPt(+0.22f, 0f, 0.19f), Vec3(0.095f, 0.112f, 0.085f), airHeadingDeg, Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFFBAE6FD), camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0xAAE0F2FE))
                            }

                            // Render all depth-sorted solid 3D faces back-to-front
                            sceneQuads.sortedByDescending { it.avgDepth }.forEach { drawSceneQuad(it) }

                            // Rotors, Wash Discs & Navigation Beacons drawn after solid bodies for clean air layering
                            if (mode == ArenaVehicleMode.CAR) {
                                val cr = carHeadingDeg * (PI / 180.0)
                                val fX = cos(cr).toFloat(); val fY = sin(cr).toFloat()
                                val rX = -fY; val rY = fX
                                val headCol = if (anyLedLit || collisionTicks > 0) Color(0xFFFDE047) else Color(0xFFCBD5E1)
                                listOf(+0.095f, -0.095f).forEach { dr ->
                                    val hp = project3D(Vec3(carX + fX * 0.295f + rX * dr, carY + fY * 0.295f + rY * dr, 0.135f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                    if (hp.valid) drawCircle(headCol, 5.5f, hp.pt)
                                    val tp = project3D(Vec3(carX - fX * 0.29f + rX * dr, carY - fY * 0.29f + rY * dr, 0.145f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                    if (tp.valid) drawCircle(if (holdBack || collisionTicks > 0) Color(0xFFEF4444) else Color(0xFF991B1B), 4.5f, tp.pt)
                                }
                            } else if (mode == ArenaVehicleMode.DRONE) {
                                val altZ = (heliAltMeters / 24f).coerceIn(0f, 1f) * 2.5f
                                val hr = airHeadingDeg * (PI / 180.0)
                                val ca = cos(hr).toFloat(); val sa = sin(hr).toFloat()
                                fun dPt(lx: Float, ly: Float, lz: Float) = Vec3(airX + lx * ca - ly * sa, airY + lx * sa + ly * ca, altZ + lz)
                                val motorList = listOf(
                                    Triple(+0.26f, +0.26f, Color(0xFF4ADE80) to +1f),
                                    Triple(+0.26f, -0.26f, Color(0xFF4ADE80) to -1f),
                                    Triple(-0.26f, +0.26f, Color(0xFFEF4444) to -1f),
                                    Triple(-0.26f, -0.26f, Color(0xFFEF4444) to +1f)
                                )
                                motorList.forEach { (lx, ly, meta) ->
                                    val mp = dPt(lx, ly, 0.225f)
                                    val scr = project3D(mp, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                    val bAng = (rotorAngleDeg * meta.second) * (PI / 180.0)
                                    val bx = cos(bAng).toFloat() * 0.20f
                                    val by = sin(bAng).toFloat() * 0.20f
                                    if (scr.valid) {
                                        if (rotorRpm > 400f) drawCircle(Color(0x3338BDF8), 22f, scr.pt)
                                        drawLine3D(Vec3(mp.x - bx, mp.y - by, mp.z), Vec3(mp.x + bx, mp.y + by, mp.z), Color(0xFFE2E8F0), 4.5f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round)
                                        drawCircle(meta.first, 5f, scr.pt)
                                    }
                                }
                            } else {
                                val altZ = (heliAltMeters / 24f).coerceIn(0f, 1f) * 2.5f
                                val hr = airHeadingDeg * (PI / 180.0)
                                val ca = cos(hr).toFloat(); val sa = sin(hr).toFloat()
                                fun hPt(lx: Float, ly: Float, lz: Float) = Vec3(airX + lx * ca - ly * sa, airY + lx * sa + ly * ca, altZ + lz)
                                val rMast = project3D(hPt(-0.02f, 0f, 0.39f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                if (rMast.valid && rotorRpm > 400f) {
                                    drawCircle(Color(0x28CBD5E1), 54f * camZoom.coerceIn(0.6f, 1.5f), rMast.pt)
                                }
                                val bLen = 0.72f
                                listOf(rotorAngleDeg, rotorAngleDeg + 90f).forEach { deg ->
                                    val ang = (deg + airHeadingDeg) * (PI / 180.0)
                                    val dx = cos(ang).toFloat() * bLen
                                    val dy = sin(ang).toFloat() * bLen
                                    drawLine3D(Vec3(airX - dx, airY - dy, altZ + 0.39f), Vec3(airX + dx, airY + dy, altZ + 0.39f), Color(0xFFE2E8F0), 5.5f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round)
                                }
                                // Spinning Tail Rotor
                                val tHub = hPt(-0.62f, 0.032f, 0.28f)
                                val tAng = (rotorAngleDeg * 2.4f) * (PI / 180.0)
                                val tx = cos(tAng).toFloat() * 0.14f
                                val tz = sin(tAng).toFloat() * 0.14f
                                drawLine3D(
                                    Vec3(tHub.x - ca * tx, tHub.y - sa * tx, tHub.z - tz),
                                    Vec3(tHub.x + ca * tx, tHub.y + sa * tx, tHub.z + tz),
                                    Color(0xFFFDE047), 3.5f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round
                                )
                                if (rMast.valid) {
                                    drawCircle(if (anyLedLit || collisionTicks > 0) Color(0xFF4ADE80) else Color(0xFFEF4444), 6f, rMast.pt)
                                }
                            }
                        }

                        ArenaVehicleMode.ARM -> {
                            addLitBox(sceneQuads, Vec3(0f, 0f, 0.08f), Vec3(0.24f, 0.24f, 0.08f), stepperAngle, Color(0xFF475569), Color(0xFF1E293B), Color(0xFF334155), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            sceneQuads.sortedByDescending { it.avgDepth }.forEach { drawSceneQuad(it) }
                            val a1 = ((servoAngle ?: 90f) - 90f) * 0.7f * (PI / 180.0)
                            val stR = stepperAngle * (PI / 180.0)
                            val pBase = Vec3(0f, 0f, 0.16f)
                            val jx = (sin(a1) * cos(stR)).toFloat() * 0.62f
                            val jy = (sin(a1) * sin(stR)).toFloat() * 0.62f
                            val jz = 0.16f + cos(a1).toFloat() * 0.62f
                            val ex = jx + cos(stR).toFloat() * 0.42f
                            val ey = jy + sin(stR).toFloat() * 0.42f
                            val ez = (jz - 0.15f).coerceAtLeast(0.06f)
                            drawLine3D(pBase, Vec3(jx, jy, jz), Color(0xFF38BDF8), 12f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round)
                            drawLine3D(Vec3(jx, jy, jz), Vec3(ex, ey, ez), Color(0xFFF59E0B), 9f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round)
                            val pe = project3D(Vec3(ex, ey, ez), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            if (pe.valid) drawCircle(if (anyRelayOn) Color(0xFF4ADE80) else Color(0xFFEF4444), 9f, pe.pt)
                        }

                        ArenaVehicleMode.AIR_TANK -> {
                            val airInput = pressurePart?.let { componentInputs[it.id] }
                            val level = airInput?.analogLevel ?: 0.5f
                            val maxKpa = if (pressurePart?.type == ComponentType.POTENTIOMETER) 450f else 400f
                            val kpa = level * maxKpa
                            val leak = airInput?.airLeak == true
                            val isAlarm = isRunning && (anyBuzzerActive || lowAlarmLatched || kpa < 180f || leak)
                            val statusColor = when {
                                isAlarm || kpa < 180f || leak -> Color(0xFFEF4444)
                                kpa > 240f -> Color(0xFFF59E0B)
                                else -> Color(0xFF10B981)
                            }
                            val flowColor = if (kpa < 180f || leak) Color(0xFFF59E0B) else Color(0xFF38BDF8)

                            val pipeZ = 0.42f
                            val pipeR = 0.145f

                            // 1. Left Air Blower / Compressor Pump Intake + Pipe Support Stands
                            addLitBox(
                                sceneQuads, Vec3(-1.38f, 0f, 0.26f), Vec3(0.20f, 0.20f, 0.26f), 0f,
                                Color(0xFF334155), Color(0xFF1E293B), Color(0xFF475569),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x5538BDF8)
                            )
                            addLitBox(
                                sceneQuads, Vec3(-0.78f, 0f, 0.15f), Vec3(0.05f, 0.14f, 0.15f), 0f,
                                Color(0xFF475569), Color(0xFF1E293B), Color(0xFF334155),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist
                            )
                            addLitBox(
                                sceneQuads, Vec3(+0.78f, 0f, 0.15f), Vec3(0.05f, 0.14f, 0.15f), 0f,
                                Color(0xFF475569), Color(0xFF1E293B), Color(0xFF334155),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist
                            )

                            // Right Flared Exhaust Outlet Collar
                            addLitBox(
                                sceneQuads, Vec3(+1.28f, 0f, pipeZ), Vec3(0.07f, 0.19f, 0.19f), 0f,
                                Color(0xFF64748B), Color(0xFF334155), Color(0xFF475569),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x6694A3B8)
                            )
                            addLitBox(
                                sceneQuads, Vec3(-1.20f, 0f, pipeZ), Vec3(0.06f, 0.19f, 0.19f), 0f,
                                Color(0xFF64748B), Color(0xFF334155), Color(0xFF475569),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x6694A3B8)
                            )

                            // 2. Center Inline Sensor Collar & Digital Display Box mounted around the pipe
                            addLitBox(
                                sceneQuads, Vec3(0f, 0f, pipeZ), Vec3(0.28f, 0.23f, 0.24f), 0f,
                                Color(0xFF0F766E), Color(0xFF115E59), Color(0xFF0D9488),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist, Color(0x885EEAD4)
                            )
                            // Front Angled Digital Display Bezel attached to center device
                            addLitBox(
                                sceneQuads, Vec3(0f, -0.24f, 0.50f), Vec3(0.32f, 0.04f, 0.22f), 0f,
                                Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF020617),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist, statusColor
                            )
                            // Top Analog Gauge Dome above center device
                            addLitBox(
                                sceneQuads, Vec3(0f, 0f, 0.72f), Vec3(0.11f, 0.05f, 0.11f), 0f,
                                Color(0xFFE2E8F0), Color(0xFF334155), Color(0xFF94A3B8),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist, statusColor
                            )

                            // 3. Piezo Buzzer Module & Red Warning LED wired beside sensor
                            addLitBox(
                                sceneQuads, Vec3(+0.56f, -0.26f, 0.11f), Vec3(0.12f, 0.12f, 0.11f), 0f,
                                if (isAlarm) Color(0xFFEF4444) else Color(0xFF334155),
                                Color(0xFF1E293B),
                                if (isAlarm) Color(0xFFB91C1C) else Color(0xFF475569),
                                camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                                if (isAlarm) Color(0xFFFCA5A5) else Color(0x5594A3B8)
                            )

                            // Back half of 3D Transparent Acrylic Glass Pipe (-1.18 .. +1.22)
                            val pipeSegs = 8
                            for (seg in 0 until pipeSegs) {
                                val a0 = seg * (2f * PI.toFloat() / pipeSegs)
                                val a1 = (seg + 1) * (2f * PI.toFloat() / pipeSegs)
                                val y0 = cos(a0) * pipeR; val z0 = pipeZ + sin(a0) * pipeR
                                val y1 = cos(a1) * pipeR; val z1 = pipeZ + sin(a1) * pipeR
                                val isBack = (y0 + y1) >= 0f
                                if (isBack) {
                                    addLitQuad(
                                        sceneQuads,
                                        Vec3(-1.18f, y0, z0), Vec3(+1.24f, y0, z0),
                                        Vec3(+1.24f, y1, z1), Vec3(-1.18f, y1, z1),
                                        Color(0x2838BDF8), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                                        stroke = Color(0x447DD3FC), applyLighting = false, depthBias = 0.25f
                                    )
                                }
                            }

                            sceneQuads.sortedByDescending { it.avgDepth }.forEach { drawSceneQuad(it) }

                            // 4. Live Air Flow Particles & Wind Streaks INSIDE the Transparent Pipe (Left -> Right!)
                            val particleCount = if (kpa < 150f) 7 else 16
                            for (idx in 0 until particleCount) {
                                val t = ((idx.toFloat() / particleCount) + flowPhase) % 1f
                                val px = -1.14f + t * 2.34f
                                val py = sin(idx * 2.1f + pumpPhase) * 0.055f
                                val pz = pipeZ + cos(idx * 1.7f) * 0.055f
                                val pScr = project3D(Vec3(px, py, pz), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                val tailScr = project3D(Vec3((px - 0.16f).coerceAtLeast(-1.15f), py, pz), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                                if (pScr.valid && tailScr.valid) {
                                    val streakAlpha = if (isRunning) (0.35f + level * 0.6f).coerceIn(0.25f, 0.95f) else 0.22f
                                    drawLine(flowColor.copy(alpha = streakAlpha), tailScr.pt, pScr.pt, if (kpa > 180f) 4.2f else 2.6f, cap = StrokeCap.Round)
                                    drawCircle(Color.White.copy(alpha = streakAlpha), if (kpa > 180f) 3.8f else 2.6f, pScr.pt)
                                }
                            }

                            // 5. Front Translucent Acrylic Glass Walls + Specular Glass Glint (Over air particles -> true R-Par glass!)
                            val frontGlass = mutableListOf<SceneQuad>()
                            for (seg in 0 until pipeSegs) {
                                val a0 = seg * (2f * PI.toFloat() / pipeSegs)
                                val a1 = (seg + 1) * (2f * PI.toFloat() / pipeSegs)
                                val y0 = cos(a0) * pipeR; val z0 = pipeZ + sin(a0) * pipeR
                                val y1 = cos(a1) * pipeR; val z1 = pipeZ + sin(a1) * pipeR
                                val isFront = (y0 + y1) < 0f
                                if (isFront) {
                                    addLitQuad(
                                        frontGlass,
                                        Vec3(-1.18f, y0, z0), Vec3(+1.24f, y0, z0),
                                        Vec3(+1.24f, y1, z1), Vec3(-1.18f, y1, z1),
                                        Color(0x22BAE6FD), camTarget, w, h, camYawDeg, camPitchDeg, camDist,
                                        stroke = Color(0x66E0F2FE), applyLighting = false
                                    )
                                }
                            }
                            frontGlass.forEach { drawSceneQuad(it) }
                            // Specular glass highlight lines along top & bottom of pipe
                            drawLine3D(Vec3(-1.18f, -0.04f, pipeZ + pipeR), Vec3(+1.24f, -0.04f, pipeZ + pipeR), Color(0xCCFFFFFF), 2.2f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            drawLine3D(Vec3(-1.18f, -pipeR, pipeZ), Vec3(+1.24f, -pipeR, pipeZ), Color(0x8838BDF8), 1.8f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)

                            // Exhaust air jet exiting right nozzle (+1.32f -> +1.72f)
                            if (isRunning && level > 0.08f) {
                                for (j in -1..1) {
                                    val jetProgress = (flowPhase * 2f + (j + 1) * 0.3f) % 1f
                                    val jx0 = 1.32f + jetProgress * 0.28f
                                    val jx1 = jx0 + 0.16f
                                    drawLine3D(
                                        Vec3(jx0, j * 0.04f, pipeZ + j * 0.03f),
                                        Vec3(jx1, j * 0.08f, pipeZ + j * 0.05f),
                                        flowColor.copy(alpha = 0.75f * (1f - jetProgress)),
                                        3.5f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round
                                    )
                                }
                            }
                            // Upward Air Leak Puff if Leak is active
                            if (leak) {
                                val lp = (pumpPhase / (2f * PI.toFloat()))
                                val lx0 = Vec3(0.75f, -0.06f, pipeZ + pipeR)
                                val lx1 = Vec3(0.78f, -0.08f, pipeZ + pipeR + 0.28f + lp * 0.20f)
                                drawLine3D(lx0, lx1, Color(0xCCEF4444), 4.5f, camTarget, w, h, camYawDeg, camPitchDeg, camDist, StrokeCap.Round)
                            }

                            // Wire connections from center device -> buzzer module
                            drawLine3D(Vec3(0.26f, -0.18f, 0.28f), Vec3(0.48f, -0.26f, 0.18f), Color(0xFF22C55E), 2.8f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            drawLine3D(Vec3(0.26f, -0.12f, 0.24f), Vec3(0.56f, -0.18f, 0.18f), Color(0xFF1E293B), 2.8f, camTarget, w, h, camYawDeg, camPitchDeg, camDist)

                            // 6. Live Digital OLED Display Overlay on Center Inline Device
                            val scrTL = project3D(Vec3(-0.28f, -0.285f, 0.69f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            val scrBR = project3D(Vec3(+0.28f, -0.285f, 0.31f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            val scrTR = project3D(Vec3(+0.28f, -0.285f, 0.69f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            val scrBL = project3D(Vec3(-0.28f, -0.285f, 0.31f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            if (scrTL.valid && scrBR.valid && scrTR.valid && scrBL.valid) {
                                val oledPath = Path().apply {
                                    moveTo(scrTL.pt.x, scrTL.pt.y)
                                    lineTo(scrTR.pt.x, scrTR.pt.y)
                                    lineTo(scrBR.pt.x, scrBR.pt.y)
                                    lineTo(scrBL.pt.x, scrBL.pt.y)
                                    close()
                                }
                                drawPath(oledPath, Color(0xFF030712))
                                drawPath(oledPath, statusColor, style = Stroke(2.4f))

                                val cx = (scrTL.pt.x + scrBR.pt.x) * 0.5f
                                val cy = (scrTL.pt.y + scrBR.pt.y) * 0.5f
                                val boxW = abs(scrTR.pt.x - scrTL.pt.x).coerceAtLeast(60f)
                                val boxH = abs(scrBL.pt.y - scrTL.pt.y).coerceAtLeast(44f)

                                val paintBig = android.graphics.Paint().apply {
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                                    color = android.graphics.Color.WHITE
                                    textSize = (boxH * 0.34f).coerceIn(14f, 34f)
                                }
                                val paintSub = android.graphics.Paint().apply {
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.MONOSPACE
                                    color = if (isAlarm || kpa < 180f) android.graphics.Color.rgb(248, 113, 113) else android.graphics.Color.rgb(52, 211, 153)
                                    textSize = (boxH * 0.21f).coerceIn(10f, 20f)
                                }
                                drawContext.canvas.nativeCanvas.drawText("${kpa.roundToInt()} kPa", cx, cy - boxH * 0.06f, paintBig)
                                val statusStr = when {
                                    leak -> "AIR LEAK!"
                                    isAlarm || kpa < 180f -> "LOW! BEEP"
                                    else -> "FLOW OK"
                                }
                                drawContext.canvas.nativeCanvas.drawText(statusStr, cx, cy + boxH * 0.24f, paintSub)

                                // Live Bar Graph inside Display
                                val barW = boxW * 0.78f
                                val barH = (boxH * 0.12f).coerceIn(4f, 9f)
                                drawRect(Color(0xFF1E293B), Offset(cx - barW * 0.5f, cy + boxH * 0.31f), Size(barW, barH))
                                drawRect(statusColor, Offset(cx - barW * 0.5f, cy + boxH * 0.31f), Size(barW * level.coerceIn(0.03f, 1f), barH))
                            }

                            // 7. Analog Gauge Needle + Buzzer Acoustic Waves
                            val gCenter = project3D(Vec3(0f, -0.06f, 0.72f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            if (gCenter.valid) {
                                val dialAng = (-135f + level * 270f) * (PI / 180.0)
                                drawCircle(Color(0xFF0F172A), 13f, gCenter.pt)
                                drawCircle(statusColor, 13f, gCenter.pt, style = Stroke(2f))
                                drawLine(
                                    Color(0xFFEF4444),
                                    gCenter.pt,
                                    Offset(gCenter.pt.x + sin(dialAng).toFloat() * 10f, gCenter.pt.y - cos(dialAng).toFloat() * 10f),
                                    2.2f,
                                    cap = StrokeCap.Round
                                )
                            }
                            val buzzerPt = project3D(Vec3(+0.56f, -0.26f, 0.24f), camTarget, w, h, camYawDeg, camPitchDeg, camDist)
                            if (buzzerPt.valid) {
                                drawCircle(if (isAlarm) Color(0xFFEF4444) else Color(0xFF64748B), 8f, buzzerPt.pt)
                                if (isAlarm) {
                                    val pulseR = 14f + abs(sin(pumpPhase * 2f)) * 20f
                                    drawCircle(Color(0xCCEF4444), pulseR, buzzerPt.pt, style = Stroke(2.8f))
                                    drawCircle(Color(0x88FDE047), pulseR + 10f, buzzerPt.pt, style = Stroke(2.0f))
                                }
                            }
                        }

                        ArenaVehicleMode.BENCH -> {
                            renderCircuit3DWorkbench(
                                diagram = diagram,
                                snapshot = snapshot,
                                componentInputs = componentInputs,
                                isRunning = isRunning,
                                animPhase = pumpPhase,
                                camTarget = camTarget,
                                w = w,
                                h = h,
                                yawDeg = camYawDeg,
                                pitchDeg = camPitchDeg,
                                camDist = camDist
                            )
                        }
                    }
                } else {
                    // ======== 2D TOP-DOWN 16m x 16m PROVING GROUND ========
                    fun w2x(wx: Float) = ((wx + WORLD_HALF) / (2f * WORLD_HALF)) * w
                    fun w2y(wy: Float) = ((wy + WORLD_HALF) / (2f * WORLD_HALF)) * h

                    // Roads + Helipad
                    val roadPxW = (1.9f / (2f * WORLD_HALF)) * w
                    val roadPxH = (1.9f / (2f * WORLD_HALF)) * h
                    drawRect(Color(0xFF141F33), Offset(0f, h * 0.5f - roadPxH * 0.5f), Size(w, roadPxH))
                    drawRect(Color(0xFF141F33), Offset(w * 0.5f - roadPxW * 0.5f, 0f), Size(roadPxW, h))
                    drawCircle(Color(0xFF283548), minOf(w, h) * 0.06f, Offset(w * 0.5f, h * 0.5f))
                    drawCircle(Color(0xFFFACC15), minOf(w, h) * 0.055f, Offset(w * 0.5f, h * 0.5f), style = Stroke(2.5f))

                    for (i in 1..15) {
                        val gx = w * i / 16f
                        val gy = h * i / 16f
                        drawLine(Color(0x2238BDF8), Offset(gx, 0f), Offset(gx, h), 1f)
                        drawLine(Color(0x2238BDF8), Offset(0f, gy), Offset(w, gy), 1f)
                    }

                    when (mode) {
                        ArenaVehicleMode.CAR, ArenaVehicleMode.DRONE, ArenaVehicleMode.HELICOPTER -> {
                            drawRect(Color(0xFF38BDF8), Offset(w * 0.015f, h * 0.015f), Size(w * 0.97f, h * 0.97f), style = Stroke(2.5f))
                            for (ob in worldObstacles) {
                                val ox = w2x(ob.x - ob.hx)
                                val oy = w2y(ob.y - ob.hy)
                                val ow = (ob.hx * 2f / (2f * WORLD_HALF)) * w
                                val oh = (ob.hy * 2f / (2f * WORLD_HALF)) * h
                                drawRoundRect(ob.sideColor, Offset(ox, oy), Size(ow, oh), CornerRadius(6f))
                                drawRoundRect(ob.accentColor, Offset(ox, oy), Size(ow, oh), CornerRadius(6f), style = Stroke(2f))
                            }
                            if (mode == ArenaVehicleMode.CAR) {
                                val cx = w2x(carX); val cy = w2y(carY)
                                val rayMeta = listOf(-22f to Color(0x8822D3EE), +22f to Color(0x8838BDF8), +158f to Color(0x88FB923C), -158f to Color(0x88FBBF24))
                                rayMeta.forEachIndexed { idx, (off, col) ->
                                    val rad = (carHeadingDeg + off) * (PI / 180.0)
                                    val beamLen = (sonarDistances[idx] / (2f * WORLD_HALF * 100f)) * minOf(w, h)
                                    val ex = cx + cos(rad).toFloat() * beamLen
                                    val ey = cy + sin(rad).toFloat() * beamLen
                                    drawLine(if (sonarDistances[idx] < 45f) Color(0xFFEF4444) else col, Offset(cx, cy), Offset(ex, ey), 4f, cap = StrokeCap.Round)
                                }
                                rotate(degrees = carHeadingDeg, pivot = Offset(cx, cy)) {
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx - 16f, cy - 14f), Size(10f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx + 6f, cy - 14f), Size(10f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx - 16f, cy + 9f), Size(10f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx + 6f, cy + 9f), Size(10f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0284C7), Offset(cx - 18f, cy - 10f), Size(36f, 20f), CornerRadius(5f))
                                    drawRoundRect(Color(0xFF38BDF8), Offset(cx - 18f, cy - 10f), Size(36f, 20f), CornerRadius(5f), style = Stroke(2f))
                                    val hc = if (anyLedLit || collisionTicks > 0) Color(0xFFFDE047) else Color(0xFFCBD5E1)
                                    drawCircle(hc, 3f, Offset(cx + 16f, cy - 6f))
                                    drawCircle(hc, 3f, Offset(cx + 16f, cy + 6f))
                                }
                            } else {
                                val cx = w2x(airX); val cy = w2y(airY)
                                val altScale = 1f + (heliAltMeters / 24f).coerceIn(0f, 0.5f)
                                rotate(degrees = airHeadingDeg, pivot = Offset(cx, cy)) {
                                    drawCircle(Color(0x3338BDF8), 26f * altScale, Offset(cx, cy))
                                    drawRoundRect(if (mode == ArenaVehicleMode.HELICOPTER) Color(0xFFDC2626) else Color(0xFF0284C7), Offset(cx - 16f, cy - 10f), Size(32f, 20f), CornerRadius(6f))
                                    rotate(degrees = rotorAngleDeg, pivot = Offset(cx, cy)) {
                                        drawLine(Color(0xFFE2E8F0), Offset(cx - 24f * altScale, cy), Offset(cx + 24f * altScale, cy), 3.5f, cap = StrokeCap.Round)
                                        drawLine(Color(0xFFE2E8F0), Offset(cx, cy - 24f * altScale), Offset(cx, cy + 24f * altScale), 3.5f, cap = StrokeCap.Round)
                                    }
                                }
                            }
                        }

                        ArenaVehicleMode.ARM -> {
                            val baseX = w * 0.50f; val baseY = h * 0.80f
                            val ang1 = ((servoAngle ?: 90f) - 90f) * 0.7f
                            val r1 = (ang1 - 90f) * (PI / 180.0)
                            val jx = baseX + cos(r1).toFloat() * (h * 0.30f)
                            val jy = baseY + sin(r1).toFloat() * (h * 0.30f)
                            drawLine(Color(0xFF38BDF8), Offset(baseX, baseY), Offset(jx, jy), 12f, cap = StrokeCap.Round)
                            drawCircle(if (anyRelayOn) Color(0xFF4ADE80) else Color(0xFFEF4444), 8f, Offset(jx, jy))
                        }

                        ArenaVehicleMode.AIR_TANK -> {
                            val airInput = pressurePart?.let { componentInputs[it.id] }
                            val level = airInput?.analogLevel ?: 0.5f
                            val maxKpa = if (pressurePart?.type == ComponentType.POTENTIOMETER) 450f else 400f
                            val kpa = level * maxKpa
                            val leak = airInput?.airLeak == true
                            val isAlarm = isRunning && (anyBuzzerActive || lowAlarmLatched || kpa < 180f || leak)
                            val fillCol = when {
                                isAlarm || kpa < 180f || leak -> Color(0xFFEF4444)
                                kpa > 240f -> Color(0xFFF59E0B)
                                else -> Color(0xFF10B981)
                            }
                            val pipeY = h * 0.48f
                            val pipeH = 56f
                            // Transparent 2D Pipe body
                            drawRoundRect(Color(0x2238BDF8), Offset(w * 0.10f, pipeY - pipeH * 0.5f), Size(w * 0.80f, pipeH), CornerRadius(14f))
                            drawRoundRect(Color(0xAA7DD3FC), Offset(w * 0.10f, pipeY - pipeH * 0.5f), Size(w * 0.80f, pipeH), CornerRadius(14f), style = Stroke(2.5f))
                            // Flowing air dots Left -> Right inside 2D pipe
                            val flowCol = if (kpa < 180f || leak) Color(0xFFF59E0B) else Color(0xFF38BDF8)
                            val cnt = if (kpa < 150f) 6 else 14
                            for (i in 0 until cnt) {
                                val t = ((i.toFloat() / cnt) + flowPhase) % 1f
                                val px = w * (0.13f + t * 0.74f)
                                drawLine(flowCol, Offset(px - 18f, pipeY), Offset(px, pipeY), 4f, cap = StrokeCap.Round)
                                drawCircle(Color.White, 4f, Offset(px, pipeY))
                            }
                            // Inline Sensor Device + Display readout
                            drawRoundRect(Color(0xFF0F766E), Offset(w * 0.41f, pipeY - 58f), Size(w * 0.18f, 116f), CornerRadius(12f))
                            drawRoundRect(Color(0xFF030712), Offset(w * 0.43f, pipeY - 40f), Size(w * 0.14f, 80f), CornerRadius(8f))
                            drawRoundRect(fillCol, Offset(w * 0.43f, pipeY - 40f), Size(w * 0.14f, 80f), CornerRadius(8f), style = Stroke(2f))
                            val paint2D = android.graphics.Paint().apply {
                                isAntiAlias = true
                                textAlign = android.graphics.Paint.Align.CENTER
                                typeface = android.graphics.Typeface.DEFAULT_BOLD
                                color = android.graphics.Color.WHITE
                                textSize = 22f
                            }
                            drawContext.canvas.nativeCanvas.drawText("${kpa.roundToInt()} kPa", w * 0.50f, pipeY + 4f, paint2D)
                            if (isAlarm) {
                                drawCircle(Color(0xCCEF4444), 24f + abs(sin(pumpPhase * 2f)) * 12f, Offset(w * 0.70f, pipeY + 72f), style = Stroke(3.5f))
                                drawCircle(Color(0xFFEF4444), 10f, Offset(w * 0.70f, pipeY + 72f))
                            }
                        }
                        ArenaVehicleMode.BENCH -> {
                            if (diagram.parts.isNotEmpty()) {
                                val minX = diagram.parts.minOf { it.x } - 20f
                                val minY = diagram.parts.minOf { it.y } - 20f
                                val maxX = diagram.parts.maxOf { it.x + it.type.defaultWidth } + 20f
                                val maxY = diagram.parts.maxOf { it.y + it.type.defaultHeight } + 20f
                                val cw = (maxX - minX).coerceAtLeast(100f)
                                val ch = (maxY - minY).coerceAtLeast(100f)
                                val s = minOf(w / cw, h / ch) * 0.88f
                                val dx = (w - cw * s) * 0.5f - minX * s
                                val dy = (h - ch * s) * 0.5f - minY * s
                                translate(dx, dy) {
                                    scale(s, s, Offset.Zero) {
                                        for (part in diagram.parts) {
                                            translate(part.x, part.y) {
                                                drawHardwareComponent(
                                                    component = part,
                                                    output = snapshot.outputs[part.id] ?: ComponentOutputState(),
                                                    input = componentInputs[part.id] ?: ComponentInputState(),
                                                    builtinLed = snapshot.boardBuiltinLed,
                                                    isSelected = false,
                                                    showPins = true
                                                )
                                            }
                                        }
                                        val pm = diagram.parts.associateBy { it.id }
                                        diagram.wires.forEachIndexed { idx, wConn ->
                                            val p1 = pm[wConn.fromPartId]?.pinWorldPos(wConn.fromPin) ?: return@forEachIndexed
                                            val p2 = pm[wConn.toPartId]?.pinWorldPos(wConn.toPin) ?: return@forEachIndexed
                                            val path = buildOrthogonalWirePath(p1.first, p1.second, p2.first, p2.second, idx)
                                            drawPath(path, wireColorFromName(wConn.colorName), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Telemetry HUD Overlay (Top Left)
            Surface(
                color = if (collisionTicks > 0) Color(0xDD991B1B) else Color(0xCC0F172A),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                val hudText = when {
                    collisionBanner != null -> "⚠️ $collisionBanner • Hits:$collisionCount"
                    mode == ArenaVehicleMode.CAR -> "Speed: ${carSpeedCmS.roundToInt()} cm/s • FL:${sonarDistances[0].roundToInt()} FR:${sonarDistances[1].roundToInt()} cm • Hits:$collisionCount"
                    mode == ArenaVehicleMode.DRONE -> "Quad: ${(heliThrottlePct * 100).roundToInt()}% • ${rotorRpm.roundToInt()} RPM • Alt:${"%.1f".format(heliAltMeters)}m"
                    mode == ArenaVehicleMode.HELICOPTER -> "Heli: ${(heliThrottlePct * 100).roundToInt()}% • ${rotorRpm.roundToInt()} RPM • Alt:${"%.1f".format(heliAltMeters)}m"
                    mode == ArenaVehicleMode.ARM -> "Servo: ${(servoAngle ?: 90f).roundToInt()}° • Stepper: ${stepperAngle.roundToInt()}°"
                    mode == ArenaVehicleMode.BENCH -> "3D Bench • ${diagram.parts.size} Parts • ${diagram.wires.size} Wires • ${if (isRunning) "LIVE" else "Stopped"}"
                    else -> {
                        val lvl = pressurePart?.let { componentInputs[it.id]?.analogLevel } ?: 0.5f
                        val maxKpa = if (pressurePart?.type == ComponentType.POTENTIOMETER) 450f else 400f
                        val kpa = lvl * maxKpa
                        val ring = isRunning && (anyBuzzerActive || lowAlarmLatched || kpa < 180f)
                        val alarmTag = if (ring) "BUZZER ON!" else if (isRunning) "FLOW OK" else "Press Run"
                        "Pipe: ${kpa.roundToInt()} kPa • $alarmTag"
                    }
                }
                Text(
                    text = hudText,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = if (collisionBanner != null) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }

            // Compact Camera Zoom Out / In controls (Top Right in 3D View)
            if (is3DView) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = { camZoom = (camZoom - 0.18f).coerceIn(0.45f, 1.9f) },
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC0F172A),
                        border = BorderStroke(1.dp, Color(0xFF475569))
                    ) {
                        Text("−", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                    Surface(
                        onClick = { camZoom = (camZoom + 0.18f).coerceIn(0.45f, 1.9f) },
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC0F172A),
                        border = BorderStroke(1.dp, Color(0xFF475569))
                    ) {
                        Text("+", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }

            // On-Screen Game Arcade Controls Overlay (Bottom-Left Drive/Steer, Bottom-Right Up/Down Altitude)
            if (mode == ArenaVehicleMode.CAR || mode == ArenaVehicleMode.HELICOPTER || mode == ArenaVehicleMode.DRONE) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoldControlPadButton("◀") { holdLeft = it }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HoldControlPadButton("▲") { holdFwd = it }
                        HoldControlPadButton("▼") { holdBack = it }
                    }
                    HoldControlPadButton("▶") { holdRight = it }
                }
            }

            // Compact Interactive Controls inside 3D Circuit Bench (Buttons, Switches, Water Tank, Soil Pot, Light, Motion, Ultrasonic, etc.)
            if (mode == ArenaVehicleMode.BENCH && onUpdatePartInput != null) {
                val benchControls = diagram.parts.filter {
                    it.type in setOf(
                        ComponentType.PUSHBUTTON,
                        ComponentType.TOUCH_TTP223,
                        ComponentType.SLIDE_SWITCH,
                        ComponentType.POTENTIOMETER,
                        ComponentType.ROTARY_ENCODER,
                        ComponentType.ULTRASONIC_HCSR04,
                        ComponentType.LDR_SENSOR,
                        ComponentType.RAIN_SENSOR,
                        ComponentType.SOIL_MOISTURE,
                        ComponentType.PIR_MOTION,
                        ComponentType.FLAME_SENSOR,
                        ComponentType.MQ2_GAS,
                        ComponentType.HALL_MAGNETIC,
                        ComponentType.IR_OBSTACLE,
                        ComponentType.SOUND_SENSOR,
                        ComponentType.DHT22,
                        ComponentType.NTC_TEMP,
                        ComponentType.DS18B20_TEMP,
                        ComponentType.AIR_PRESSURE_MPS20N
                    )
                }.take(5)
                if (benchControls.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        benchControls.forEach { part ->
                            val st = componentInputs[part.id] ?: ComponentInputState()
                            when (part.type) {
                                ComponentType.PUSHBUTTON, ComponentType.TOUCH_TTP223, ComponentType.SLIDE_SWITCH,
                                ComponentType.PIR_MOTION, ComponentType.HALL_MAGNETIC, ComponentType.IR_OBSTACLE -> {
                                    val active = when (part.type) {
                                        ComponentType.SLIDE_SWITCH, ComponentType.HALL_MAGNETIC, ComponentType.IR_OBSTACLE -> st.switchOn
                                        ComponentType.PIR_MOTION -> st.motionDetected
                                        else -> st.pressed
                                    }
                                    val chipLabel = when (part.type) {
                                        ComponentType.PIR_MOTION -> if (active) "Motion: ACTIVE" else "Motion: IDLE"
                                        ComponentType.HALL_MAGNETIC -> if (active) "Magnet: NEAR" else "Magnet: FAR"
                                        ComponentType.IR_OBSTACLE -> if (active) "Obstacle: YES" else "Obstacle: NO"
                                        else -> "${part.type.displayName.take(8)}: ${if (active) "ON" else "OFF"}"
                                    }
                                    Surface(
                                        onClick = {
                                            val updated = when (part.type) {
                                                ComponentType.SLIDE_SWITCH, ComponentType.HALL_MAGNETIC, ComponentType.IR_OBSTACLE ->
                                                    st.copy(switchOn = !st.switchOn)
                                                ComponentType.PIR_MOTION ->
                                                    st.copy(motionDetected = !st.motionDetected)
                                                else ->
                                                    st.copy(pressed = !st.pressed)
                                            }
                                            onUpdatePartInput(part.id, updated)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) Color(0xFF10B981) else Color(0xDD0F172A),
                                        border = BorderStroke(1.dp, if (active) Color(0xFF34D399) else Color(0xFF475569))
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                ComponentType.ULTRASONIC_HCSR04 -> {
                                    Surface(
                                        color = Color(0xDD0F172A),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF334155))
                                    ) {
                                        Column(modifier = Modifier.width(124.dp).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                            Text("Obj Dist: ${st.distanceCm.roundToInt()}cm", color = Color(0xFF38BDF8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Slider(
                                                value = st.distanceCm,
                                                onValueChange = { onUpdatePartInput(part.id, st.copy(distanceCm = it)) },
                                                valueRange = 5f..250f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color(0xFF38BDF8),
                                                    activeTrackColor = Color(0xFF14B8A6),
                                                    inactiveTrackColor = Color(0xFF1E293B)
                                                ),
                                                modifier = Modifier.height(20.dp)
                                            )
                                        }
                                    }
                                }
                                ComponentType.DHT22, ComponentType.NTC_TEMP, ComponentType.DS18B20_TEMP -> {
                                    Surface(
                                        color = Color(0xDD0F172A),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF334155))
                                    ) {
                                        Column(modifier = Modifier.width(115.dp).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                            Text("Temp: ${st.tempC.roundToInt()}°C", color = Color(0xFFFBBF24), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Slider(
                                                value = st.tempC,
                                                onValueChange = { onUpdatePartInput(part.id, st.copy(tempC = it)) },
                                                valueRange = 0f..60f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color(0xFFF59E0B),
                                                    activeTrackColor = Color(0xFFEF4444),
                                                    inactiveTrackColor = Color(0xFF1E293B)
                                                ),
                                                modifier = Modifier.height(20.dp)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    val sliderLabel = when (part.type) {
                                        ComponentType.RAIN_SENSOR -> "Water: ${(st.analogLevel * 100).roundToInt()}%"
                                        ComponentType.SOIL_MOISTURE -> "Soil: ${(st.analogLevel * 100).roundToInt()}%"
                                        ComponentType.LDR_SENSOR -> "Light: ${(st.analogLevel * 100).roundToInt()}%"
                                        ComponentType.FLAME_SENSOR -> "Flame: ${(st.analogLevel * 100).roundToInt()}%"
                                        ComponentType.MQ2_GAS -> "Gas: ${(st.analogLevel * 100).roundToInt()}%"
                                        ComponentType.SOUND_SENSOR -> "Sound: ${(st.analogLevel * 100).roundToInt()}%"
                                        ComponentType.AIR_PRESSURE_MPS20N -> "Air: ${(st.analogLevel * 400).roundToInt()}kPa"
                                        else -> "Val: ${(st.analogLevel * 100).roundToInt()}%"
                                    }
                                    Surface(
                                        color = Color(0xDD0F172A),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF334155))
                                    ) {
                                        Column(modifier = Modifier.width(120.dp).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                            Text(sliderLabel, color = Color(0xFF2DD4BF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Slider(
                                                value = st.analogLevel,
                                                onValueChange = { onUpdatePartInput(part.id, st.copy(analogLevel = it)) },
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color(0xFF2DD4BF),
                                                    activeTrackColor = Color(0xFF14B8A6),
                                                    inactiveTrackColor = Color(0xFF1E293B)
                                                ),
                                                modifier = Modifier.height(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (mode == ArenaVehicleMode.AIR_TANK && pressurePart != null && onUpdatePartInput != null) {
                val curInput = componentInputs[pressurePart.id] ?: ComponentInputState()
                val maxKpa = if (pressurePart.type == ComponentType.POTENTIOMETER) 450f else 400f
                Surface(
                    color = Color(0xDD0F172A),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.width(150.dp)) {
                            Text(
                                text = "Air: ${(curInput.analogLevel * maxKpa).roundToInt()} kPa",
                                color = Color(0xFF38BDF8),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = curInput.analogLevel,
                                onValueChange = { onUpdatePartInput(pressurePart.id, curInput.copy(analogLevel = it)) },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF38BDF8),
                                    activeTrackColor = Color(0xFF14B8A6),
                                    inactiveTrackColor = Color(0xFF1E293B)
                                ),
                                modifier = Modifier.height(22.dp)
                            )
                        }
                        Surface(
                            onClick = { onUpdatePartInput(pressurePart.id, curInput.copy(airLeak = !curInput.airLeak)) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (curInput.airLeak) Color(0xFFEF4444) else Color(0xFF1E293B),
                            border = BorderStroke(1.dp, if (curInput.airLeak) Color(0xFFFCA5A5) else Color(0xFF475569))
                        ) {
                            Text(
                                text = if (curInput.airLeak) "Leak:ON" else "Air Leak",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (mode == ArenaVehicleMode.HELICOPTER || mode == ArenaVehicleMode.DRONE) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HoldControlPadButton("UP", Color(0xFF0284C7)) { holdUp = it }
                        HoldControlPadButton("DN", Color(0xFFEA580C)) { holdDown = it }
                    }
                    Surface(color = Color(0xCC0F172A), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "Alt: ${"%.1f".format(heliAltMeters)}m • ${snapshot.totalCurrentMa.roundToInt()} mA",
                            color = Color(0xFFFDE68A),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            } else {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                ) {
                    Text(
                        text = "Load: ${snapshot.totalCurrentMa.roundToInt()} mA",
                        color = Color(0xFFFDE68A),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
