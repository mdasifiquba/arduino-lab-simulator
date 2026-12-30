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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.SimulationSnapshot
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.ui.theme.ActionBlue
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ArenaVehicleMode(val label: String) {
    CAR("RC Car / Rover"),
    DRONE("Quad Drone"),
    HELICOPTER("Helicopter"),
    ARM("Servo Arm"),
    AIR_TANK("Air Tank")
}

// Expanded proving ground world coordinates: X, Y in [-2.4 .. +2.4] meters (~480 cm x 480 cm)
private const val WORLD_HALF = 2.4f

private data class WorldObstacle(
    val x: Float,
    val y: Float,
    val hx: Float,
    val hy: Float,
    val height: Float,
    val topColor: Color,
    val sideColor: Color,
    val frontColor: Color,
    val label: String
)

private val worldObstacles = listOf(
    WorldObstacle(+0.95f, +0.35f, 0.24f, 0.34f, 0.34f, Color(0xFFF59E0B), Color(0xFF92400E), Color(0xFFB45309), "Crate A"),
    WorldObstacle(-0.85f, +0.85f, 0.30f, 0.22f, 0.55f, Color(0xFFFB7185), Color(0xFF9F1239), Color(0xFFE11D48), "Tower B"),
    WorldObstacle(+1.10f, -1.05f, 0.26f, 0.26f, 0.42f, Color(0xFF34D399), Color(0xFF065F46), Color(0xFF059669), "Block C"),
    WorldObstacle(-1.25f, -0.70f, 0.22f, 0.42f, 0.72f, Color(0xFFA78BFA), Color(0xFF5B21B6), Color(0xFF7C3AED), "Pillar D"),
    WorldObstacle(+0.05f, +1.55f, 0.48f, 0.18f, 0.28f, Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFF0284C7), "Barrier E")
)

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class ProjPt(val pt: Offset, val depth: Float)

private fun project3D(
    p: Vec3,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float = 2.75f
): ProjPt {
    val dx = p.x - camTarget.x
    val dy = p.y - camTarget.y
    val dz = p.z - camTarget.z

    val yr = yawDeg * (PI / 180.0)
    val pr = pitchDeg * (PI / 180.0)
    val cosY = cos(yr).toFloat()
    val sinY = sin(yr).toFloat()
    val cosP = cos(pr).toFloat()
    val sinP = sin(pr).toFloat()

    val x1 = dx * cosY - dy * sinY
    val y1 = dx * sinY + dy * cosY
    val z1 = dz

    val yCam = y1 * cosP - z1 * sinP + camDist
    val zCam = y1 * sinP + z1 * cosP

    val safeDepth = yCam.coerceAtLeast(0.42f)
    val fov = minOf(w, h) * 1.18f
    val sx = w * 0.50f + (x1 / safeDepth) * fov
    val sy = h * 0.58f - (zCam / safeDepth) * fov
    return ProjPt(Offset(sx, sy), safeDepth)
}

private fun DrawScope.drawPoly3D(pts: List<ProjPt>, fill: Color, stroke: Color? = null) {
    if (pts.size < 3) return
    val path = Path().apply {
        moveTo(pts[0].pt.x, pts[0].pt.y)
        for (i in 1 until pts.size) lineTo(pts[i].pt.x, pts[i].pt.y)
        close()
    }
    drawPath(path, fill)
    if (stroke != null) drawPath(path, stroke, style = Stroke(1.3f))
}

private data class Face3D(val pts: List<ProjPt>, val avgDepth: Float, val fill: Color, val stroke: Color?)

private fun DrawScope.drawBox3D(
    center: Vec3,
    halfSize: Vec3,
    rotZDeg: Float,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    topColor: Color,
    sideColor: Color,
    frontColor: Color,
    edgeColor: Color? = Color(0x55FFFFFF)
) {
    val rad = rotZDeg * (PI / 180.0)
    val ca = cos(rad).toFloat()
    val sa = sin(rad).toFloat()
    fun localToWorld(lx: Float, ly: Float, lz: Float) = Vec3(
        center.x + lx * ca - ly * sa,
        center.y + lx * sa + ly * ca,
        center.z + lz
    )

    val hx = halfSize.x; val hy = halfSize.y; val hz = halfSize.z
    val b0 = project3D(localToWorld(-hx, -hy, -hz), camTarget, w, h, yawDeg, pitchDeg)
    val b1 = project3D(localToWorld(+hx, -hy, -hz), camTarget, w, h, yawDeg, pitchDeg)
    val b2 = project3D(localToWorld(+hx, +hy, -hz), camTarget, w, h, yawDeg, pitchDeg)
    val b3 = project3D(localToWorld(-hx, +hy, -hz), camTarget, w, h, yawDeg, pitchDeg)

    val t0 = project3D(localToWorld(-hx, -hy, +hz), camTarget, w, h, yawDeg, pitchDeg)
    val t1 = project3D(localToWorld(+hx, -hy, +hz), camTarget, w, h, yawDeg, pitchDeg)
    val t2 = project3D(localToWorld(+hx, +hy, +hz), camTarget, w, h, yawDeg, pitchDeg)
    val t3 = project3D(localToWorld(-hx, +hy, +hz), camTarget, w, h, yawDeg, pitchDeg)

    fun face(list: List<ProjPt>, col: Color) =
        Face3D(list, list.map { it.depth }.average().toFloat(), col, edgeColor)

    val faces = listOf(
        face(listOf(b0, b1, t1, t0), sideColor),
        face(listOf(b1, b2, t2, t1), frontColor),
        face(listOf(b2, b3, t3, t2), sideColor),
        face(listOf(b3, b0, t0, t3), frontColor),
        face(listOf(t0, t1, t2, t3), topColor)
    ).sortedByDescending { it.avgDepth }

    for (f in faces) drawPoly3D(f.pts, f.fill, f.stroke)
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
    onProximityBeep: (Int) -> Unit = {},
    onStartSim: () -> Unit,
    onStopSim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultMode = remember(diagram.parts) {
        when {
            diagram.parts.any { it.type == ComponentType.AIR_PRESSURE_MPS20N } -> ArenaVehicleMode.AIR_TANK
            diagram.parts.any { it.type == ComponentType.QUAD_DRONE_FC } -> ArenaVehicleMode.DRONE
            diagram.parts.any { it.type == ComponentType.HELI_BLDC_ROTOR } -> ArenaVehicleMode.HELICOPTER
            diagram.parts.any {
                it.type == ComponentType.DC_MOTOR_L298N ||
                    it.type == ComponentType.DC_TT_MOTOR ||
                    it.type == ComponentType.CAR_CHASSIS_4WD
            } -> ArenaVehicleMode.CAR
            diagram.parts.any { it.type == ComponentType.STEPPER_28BYJ48 } -> ArenaVehicleMode.ARM
            diagram.parts.any { it.type == ComponentType.SERVO } -> ArenaVehicleMode.HELICOPTER
            else -> ArenaVehicleMode.CAR
        }
    }
    var mode by remember(defaultMode) { mutableStateOf(defaultMode) }
    var is3DView by remember { mutableStateOf(true) }
    var manualPlay by remember { mutableStateOf(false) }
    var camYawDeg by remember { mutableFloatStateOf(32f) }
    var camPitchDeg by remember { mutableFloatStateOf(26f) }

    // Manual Game Controls state
    var holdFwd by remember { mutableStateOf(false) }
    var holdBack by remember { mutableStateOf(false) }
    var holdLeft by remember { mutableStateOf(false) }
    var holdRight by remember { mutableStateOf(false) }
    var holdUp by remember { mutableStateOf(false) }
    var holdDown by remember { mutableStateOf(false) }

    // RC Car world coordinates (meters in [-WORLD_HALF .. +WORLD_HALF])
    var carX by remember { mutableFloatStateOf(-0.6f) }
    var carY by remember { mutableFloatStateOf(-0.5f) }
    var carHeadingDeg by remember { mutableFloatStateOf(20f) }
    var wheelSpinDeg by remember { mutableFloatStateOf(0f) }
    var carSpeedCmS by remember { mutableFloatStateOf(0f) }
    var sonarDistances by remember { mutableStateOf(listOf(250f, 250f, 250f, 250f)) } // FL, FR, RL, RR

    // Helicopter & Drone 3D world flight coordinates
    var airX by remember { mutableFloatStateOf(0f) }
    var airY by remember { mutableFloatStateOf(0f) }
    var airHeadingDeg by remember { mutableFloatStateOf(0f) }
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

    // Raycast in world meters -> centimeters (1 world unit = 100 cm, max 300 cm range!)
    fun rayDistanceCm(ox: Float, oy: Float, angleDeg: Float, altZ: Float = 0.08f): Float {
        val rad = angleDeg * (PI / 180.0)
        var step = 0.05f
        while (step <= 3.00f) {
            val rx = ox + cos(rad).toFloat() * step
            val ry = oy + sin(rad).toFloat() * step
            val outOfBounds = abs(rx) >= (WORLD_HALF - 0.08f) || abs(ry) >= (WORLD_HALF - 0.08f)
            val hitOb = worldObstacles.any { ob ->
                altZ <= (ob.height * 2f + 0.08f) &&
                    rx in (ob.x - ob.hx)..(ob.x + ob.hx) &&
                    ry in (ob.y - ob.hy)..(ob.y + ob.hy)
            }
            if (outOfBounds || hitOb) return (step * 100f).coerceIn(5f, 300f)
            step += 0.05f
        }
        return 300f
    }

    fun hitObstacleAt(px: Float, py: Float, radius: Float, altZ: Float): WorldObstacle? {
        if (abs(px) >= WORLD_HALF - radius || abs(py) >= WORLD_HALF - radius) {
            return WorldObstacle(0f, 0f, 0f, 0f, 2f, Color.Red, Color.Red, Color.Red, "Arena Wall")
        }
        return worldObstacles.firstOrNull { ob ->
            altZ <= (ob.height * 2f + 0.05f) &&
                px in (ob.x - ob.hx - radius)..(ob.x + ob.hx + radius) &&
                py in (ob.y - ob.hy - radius)..(ob.y + ob.hy + radius)
        }
    }

    // 30fps Physics + Realistic Proximity Buzzer Loop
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
                    val effSteer = if (manualPlay || hasManualInput) manualSteer * 70f else pinSteerDeg

                    val vWorld = effDrive * 0.85f // up to ~85 cm/s in large 4.8m arena
                    carSpeedCmS = effDrive * 145f
                    wheelSpinDeg = (wheelSpinDeg + effDrive * 24f) % 360f

                    if (abs(effDrive) > 0.03f || abs(effSteer) > 1f) {
                        val turnRate = if (effDrive < -0.05f && manualPlay) -effSteer else effSteer
                        carHeadingDeg = (carHeadingDeg + turnRate * dt * 2.1f) % 360f
                        val rad = carHeadingDeg * (PI / 180.0)
                        val nx = (carX + cos(rad).toFloat() * vWorld * dt).coerceIn(-WORLD_HALF + 0.14f, WORLD_HALF - 0.14f)
                        val ny = (carY + sin(rad).toFloat() * vWorld * dt).coerceIn(-WORLD_HALF + 0.14f, WORLD_HALF - 0.14f)
                        val hit = hitObstacleAt(nx, ny, radius = 0.14f, altZ = 0.10f)
                        if (hit == null) {
                            carX = nx
                            carY = ny
                        } else {
                            if (collisionTicks == 0) collisionCount++
                            collisionBanner = "HIT: ${hit.label}!"
                            collisionTicks = 24
                            if (!manualPlay) {
                                carHeadingDeg = (carHeadingDeg + 28f) % 360f
                            }
                        }
                    }

                    // 4-Directional Ultrasonic Sensors (Front-L, Front-R, Rear-L, Rear-R)
                    val rayOffsets = listOf(-20f, +20f, +160f, -160f)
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
                        minDist < 28f -> 1550
                        minDist < 55f -> if ((beepPhaseTick / 3) % 2 == 0) 1150 else 0
                        minDist < 95f -> if ((beepPhaseTick / 8) % 2 == 0) 780 else 0
                        else -> 0
                    }
                    onProximityBeep(proxHz)
                }

                ArenaVehicleMode.HELICOPTER, ArenaVehicleMode.DRONE -> {
                    val manualAltAccel = when {
                        holdUp -> +9.5f
                        holdDown -> -9.5f
                        manualPlay -> if (heliAltMeters > 0.1f) -0.4f else 0f // gentle hover/sink
                        else -> 0f
                    }
                    val activeFlight = isRunning || manualPlay || holdUp || holdDown || holdFwd || holdBack || holdLeft || holdRight
                    val effectiveThrottle = if (holdUp) 0.95f else if (manualPlay && heliAltMeters > 0.05f) 0.58f else heliThrottlePct
                    val targetRpm = effectiveThrottle * 3600f
                    rotorRpm += (targetRpm - rotorRpm) * 0.16f
                    rotorAngleDeg = (rotorAngleDeg + (rotorRpm / 3600f) * 52f + 2f) % 360f

                    if (activeFlight) {
                        val liftAccel = if (manualPlay || holdUp || holdDown) manualAltAccel else ((rotorRpm / 3600f) - 0.45f) * 12f
                        heliVelMs = (heliVelMs + liftAccel * dt).coerceIn(-6f, 6f)
                        if (manualPlay && !holdUp && !holdDown && heliAltMeters > 0.1f) heliVelMs *= 0.85f
                        heliAltMeters = (heliAltMeters + heliVelMs * dt).coerceIn(0f, 18f)
                        if (heliAltMeters <= 0f || heliAltMeters >= 18f) heliVelMs = 0f

                        // Horizontal flight controls (Forward/Back/Turn Left/Turn Right)
                        val yawTurn = ((if (holdLeft) 1f else 0f) - (if (holdRight) 1f else 0f)) * 95f
                        airHeadingDeg = (airHeadingDeg + yawTurn * dt) % 360f
                        val fwdInput = (if (holdFwd) 1f else 0f) - (if (holdBack) 1f else 0f)
                        val hSpeed = fwdInput * 1.15f
                        val rad = airHeadingDeg * (PI / 180.0)
                        val nx = (airX + cos(rad).toFloat() * hSpeed * dt).coerceIn(-WORLD_HALF + 0.18f, WORLD_HALF - 0.18f)
                        val ny = (airY + sin(rad).toFloat() * hSpeed * dt).coerceIn(-WORLD_HALF + 0.18f, WORLD_HALF - 0.18f)
                        val altWorldZ = (heliAltMeters / 18f) * 1.25f + 0.12f
                        val hit = hitObstacleAt(nx, ny, radius = 0.22f, altZ = altWorldZ)
                        if (hit == null) {
                            airX = nx
                            airY = ny
                        } else {
                            if (collisionTicks == 0) collisionCount++
                            collisionBanner = "HIT: ${hit.label}!"
                            collisionTicks = 24
                        }
                        heliPitchDeg = (heliVelMs * 1.6f + fwdInput * 8f).coerceIn(-16f, 16f)

                        val usParts = diagram.parts.filter { it.type == ComponentType.ULTRASONIC_HCSR04 }
                        if (isRunning && usParts.isNotEmpty()) {
                            onFeedbackUltrasonic(usParts.associate { it.id to (heliAltMeters * 100f).coerceIn(5f, 400f) })
                        }
                        val nearDist = rayDistanceCm(airX, airY, airHeadingDeg, altWorldZ)
                        val proxHz = when {
                            collisionTicks > 0 -> if ((beepPhaseTick / 2) % 2 == 0) 1850 else 1320
                            nearDist < 45f && heliAltMeters > 0.1f -> if ((beepPhaseTick / 3) % 2 == 0) 1150 else 0
                            else -> 0
                        }
                        onProximityBeep(proxHz)
                    } else {
                        heliVelMs = -3f
                        heliAltMeters = (heliAltMeters + heliVelMs * dt).coerceAtLeast(0f)
                        rotorRpm *= 0.92f
                        heliPitchDeg *= 0.85f
                        onProximityBeep(0)
                    }
                }

                ArenaVehicleMode.AIR_TANK -> {
                    if (isRunning && anyRelayOn) pumpPhase = (pumpPhase + 0.25f) % (2f * PI.toFloat())
                    onProximityBeep(0)
                }

                ArenaVehicleMode.ARM -> onProximityBeep(0)
            }
            delay(33L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B111E))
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
                Text(
                    text = if (is3DView) "3D Robotics Arena" else "2D Tactical Arena",
                    color = Color(0xFF64FFDA),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "4.8m Proving Ground • ${if (manualPlay) "Manual Pad" else "Arduino Auto"}",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (mode == ArenaVehicleMode.CAR || mode == ArenaVehicleMode.HELICOPTER || mode == ArenaVehicleMode.DRONE) {
                    Surface(
                        onClick = { manualPlay = !manualPlay },
                        shape = RoundedCornerShape(8.dp),
                        color = if (manualPlay) Color(0xFF10B981) else Color(0xFF1E293B),
                        border = BorderStroke(1.dp, if (manualPlay) Color(0xFF34D399) else Color(0xFF475569))
                    ) {
                        Text(
                            text = if (manualPlay) "Manual" else "Auto",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    onClick = { is3DView = !is3DView },
                    shape = RoundedCornerShape(8.dp),
                    color = if (is3DView) Color(0xFF7C3AED) else Color(0xFF334155)
                ) {
                    Text(
                        text = if (is3DView) "3D" else "2D",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        carX = -0.6f; carY = -0.5f; carHeadingDeg = 20f
                        airX = 0f; airY = 0f; airHeadingDeg = 0f
                        heliAltMeters = 0f; heliVelMs = 0f
                        collisionBanner = null; collisionCount = 0; collisionTicks = 0
                        camYawDeg = 32f; camPitchDeg = 26f
                    },
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Reset", color = Color.White, fontSize = 10.sp)
                }
                Button(
                    onClick = { if (isRunning) onStopSim() else onStartSim() },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) Color(0xFFE53935) else ActionBlue),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (isRunning) "Stop" else "Run", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Context-aware Vehicle Mode Switcher
        val matchedModes = remember(diagram.parts) {
            buildList {
                if (diagram.parts.any { it.type == ComponentType.QUAD_DRONE_FC }) add(ArenaVehicleMode.DRONE)
                if (diagram.parts.any { it.type == ComponentType.HELI_BLDC_ROTOR }) add(ArenaVehicleMode.HELICOPTER)
                if (diagram.parts.any {
                        it.type in setOf(ComponentType.DC_MOTOR_L298N, ComponentType.DC_TT_MOTOR, ComponentType.CAR_CHASSIS_4WD)
                    }
                ) add(ArenaVehicleMode.CAR)
                if (diagram.parts.any { it.type == ComponentType.AIR_PRESSURE_MPS20N }) add(ArenaVehicleMode.AIR_TANK)
                if (diagram.parts.any { it.type == ComponentType.STEPPER_28BYJ48 || it.type == ComponentType.SERVO }) {
                    add(ArenaVehicleMode.ARM)
                    if (diagram.parts.none {
                            it.type in setOf(
                                ComponentType.DC_MOTOR_L298N,
                                ComponentType.DC_TT_MOTOR,
                                ComponentType.CAR_CHASSIS_4WD,
                                ComponentType.AIR_PRESSURE_MPS20N,
                                ComponentType.QUAD_DRONE_FC,
                                ComponentType.HELI_BLDC_ROTOR
                            )
                        }
                    ) {
                        add(ArenaVehicleMode.HELICOPTER)
                    }
                }
            }.distinct().ifEmpty { ArenaVehicleMode.entries }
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
                        containerColor = Color(0xFF1E293B),
                        labelColor = Color(0xFFCBD5E1)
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

                val camTarget = when (mode) {
                    ArenaVehicleMode.CAR -> Vec3(carX * 0.72f, carY * 0.72f, 0.08f)
                    ArenaVehicleMode.HELICOPTER, ArenaVehicleMode.DRONE -> Vec3(
                        airX * 0.72f,
                        airY * 0.72f,
                        ((heliAltMeters / 18f) * 1.15f).coerceIn(0f, 1.15f) * 0.5f
                    )
                    else -> Vec3(0f, 0f, 0.1f)
                }

                if (is3DView) {
                    // Large 4.8m x 4.8m 3D Proving Ground Grid
                    val steps = 12
                    for (i in -steps..steps) {
                        val t = (i.toFloat() / steps) * WORLD_HALF
                        val isBorder = i == -steps || i == steps
                        val gridCol = when {
                            isBorder -> Color(0xFF38BDF8)
                            i % 3 == 0 -> Color(0xFF1E3A5F)
                            else -> Color(0xFF121D30)
                        }
                        val strokeW = if (isBorder) 2.5f else 1f
                        drawLine(
                            gridCol,
                            project3D(Vec3(t, -WORLD_HALF, 0f), camTarget, w, h, camYawDeg, camPitchDeg).pt,
                            project3D(Vec3(t, +WORLD_HALF, 0f), camTarget, w, h, camYawDeg, camPitchDeg).pt,
                            strokeW
                        )
                        drawLine(
                            gridCol,
                            project3D(Vec3(-WORLD_HALF, t, 0f), camTarget, w, h, camYawDeg, camPitchDeg).pt,
                            project3D(Vec3(+WORLD_HALF, t, 0f), camTarget, w, h, camYawDeg, camPitchDeg).pt,
                            strokeW
                        )
                    }

                    when (mode) {
                        ArenaVehicleMode.CAR, ArenaVehicleMode.DRONE, ArenaVehicleMode.HELICOPTER -> {
                            // Draw all 5 3D Obstacles sorted by distance to camera
                            val vx = if (mode == ArenaVehicleMode.CAR) carX else airX
                            val vy = if (mode == ArenaVehicleMode.CAR) carY else airY
                            val sortedObs = worldObstacles.sortedByDescending { ob ->
                                hypot(ob.x - camTarget.x, ob.y - camTarget.y)
                            }
                            for (ob in sortedObs) {
                                drawBox3D(
                                    center = Vec3(ob.x, ob.y, ob.height),
                                    halfSize = Vec3(ob.hx, ob.hy, ob.height),
                                    rotZDeg = 0f,
                                    camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = ob.topColor,
                                    sideColor = ob.sideColor,
                                    frontColor = ob.frontColor
                                )
                            }

                            if (mode == ArenaVehicleMode.CAR) {
                                // Realistic 4-beam sonar radar cones (FL, FR, RL, RR)
                                val rayMeta = listOf(
                                    -20f to Color(0xFF22D3EE),
                                    +20f to Color(0xFF38BDF8),
                                    +160f to Color(0xFFFB923C),
                                    -160f to Color(0xFFFBBF24)
                                )
                                rayMeta.forEachIndexed { idx, (off, col) ->
                                    val dCm = sonarDistances[idx]
                                    val dWorld = (dCm / 100f).coerceAtMost(2.5f)
                                    val rad = (carHeadingDeg + off) * (PI / 180.0)
                                    val p0 = project3D(Vec3(vx, vy, 0.09f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    val p1 = project3D(
                                        Vec3(vx + cos(rad).toFloat() * dWorld, vy + sin(rad).toFloat() * dWorld, 0.09f),
                                        camTarget, w, h, camYawDeg, camPitchDeg
                                    ).pt
                                    val beamCol = when {
                                        dCm < 30f -> Color(0xFFEF4444)
                                        dCm < 65f -> Color(0xFFF59E0B)
                                        else -> col.copy(alpha = 0.65f)
                                    }
                                    drawLine(beamCol, p0, p1, if (dCm < 50f) 5.5f else 3.8f, cap = StrokeCap.Round)
                                    if (dCm < 240f) drawCircle(beamCol, 5f, p1)
                                }

                                // Realistic 3D Car (Tires, Lower Chassis, Windshield Cabin, Headlights & Taillights)
                                val cr = carHeadingDeg * (PI / 180.0)
                                val fX = cos(cr).toFloat(); val fY = sin(cr).toFloat()
                                val rX = -fY; val rY = fX
                                // Ground shadow
                                drawBox3D(
                                    center = Vec3(vx, vy, 0.004f), halfSize = Vec3(0.16f, 0.11f, 0.003f),
                                    rotZDeg = carHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0x88000000), sideColor = Color(0x88000000), frontColor = Color(0x88000000), edgeColor = null
                                )
                                listOf(
                                    Pair(+0.095f, +0.095f), Pair(+0.095f, -0.095f),
                                    Pair(-0.095f, +0.095f), Pair(-0.095f, -0.095f)
                                ).forEach { (df, dr) ->
                                    drawBox3D(
                                        center = Vec3(vx + fX * df + rX * dr, vy + fY * df + rY * dr, 0.042f),
                                        halfSize = Vec3(0.044f, 0.022f, 0.042f),
                                        rotZDeg = carHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                        topColor = Color(0xFF334155), sideColor = Color(0xFF0F172A), frontColor = Color(0xFF1E293B)
                                    )
                                }
                                drawBox3D(
                                    center = Vec3(vx, vy, 0.085f), halfSize = Vec3(0.145f, 0.082f, 0.045f),
                                    rotZDeg = carHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF0EA5E9), sideColor = Color(0xFF0369A1), frontColor = Color(0xFF0284C7)
                                )
                                drawBox3D(
                                    center = Vec3(vx - fX * 0.015f, vy - fY * 0.015f, 0.148f),
                                    halfSize = Vec3(0.075f, 0.064f, 0.032f),
                                    rotZDeg = carHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFFBAE6FD), sideColor = Color(0xFF0284C7), frontColor = Color(0xFF7DD3FC)
                                )
                                // Headlight beams / Alarm beacons
                                val headCol = if (anyLedLit || collisionTicks > 0) Color(0xFFFDE047) else Color(0xFF94A3B8)
                                listOf(+0.052f, -0.052f).forEach { dr ->
                                    val hp = project3D(Vec3(vx + fX * 0.15f + rX * dr, vy + fY * 0.15f + rY * dr, 0.09f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    drawCircle(headCol, 5.5f, hp)
                                }
                            } else if (mode == ArenaVehicleMode.DRONE) {
                                // Helipad at origin + Flying Drone at (airX, airY, altZ)
                                drawBox3D(
                                    center = Vec3(0f, 0f, 0.015f), halfSize = Vec3(0.45f, 0.45f, 0.015f),
                                    rotZDeg = 0f, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF1E293B), sideColor = Color(0xFF0F172A), frontColor = Color(0xFF0F172A)
                                )
                                val altZ = (heliAltMeters / 18f).coerceIn(0f, 1f) * 1.25f
                                val sh = (0.20f * (1f - altZ * 0.38f)).coerceAtLeast(0.08f)
                                drawBox3D(
                                    center = Vec3(airX, airY, 0.02f), halfSize = Vec3(sh, sh, 0.002f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0x99000000), sideColor = Color(0x99000000), frontColor = Color(0x99000000), edgeColor = null
                                )
                                val radH = airHeadingDeg * (PI / 180.0)
                                val ca = cos(radH).toFloat(); val sa = sin(radH).toFloat()
                                fun dPt(lx: Float, ly: Float, lz: Float) = Vec3(airX + lx * ca - ly * sa, airY + lx * sa + ly * ca, altZ + lz)
                                val motorOffsets = listOf(
                                    Triple(+0.22f, +0.22f, Color(0xFF4ADE80) to +1f),
                                    Triple(+0.22f, -0.22f, Color(0xFF4ADE80) to -1f),
                                    Triple(-0.22f, +0.22f, Color(0xFFEF4444) to -1f),
                                    Triple(-0.22f, -0.22f, Color(0xFFEF4444) to +1f)
                                )
                                val fcPt = project3D(dPt(0f, 0f, 0.14f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                motorOffsets.forEach { (lx, ly, meta) ->
                                    val mp = dPt(lx, ly, 0.14f)
                                    val scr = project3D(mp, camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    drawLine(Color(0xFF64748B), fcPt, scr, 6f, cap = StrokeCap.Round)
                                    val bAng = (rotorAngleDeg * meta.second) * (PI / 180.0)
                                    val bx = cos(bAng).toFloat() * 0.15f
                                    val by = sin(bAng).toFloat() * 0.15f
                                    val bA = project3D(Vec3(mp.x - bx, mp.y - by, mp.z + 0.02f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    val bB = project3D(Vec3(mp.x + bx, mp.y + by, mp.z + 0.02f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    if (rotorRpm > 500f) drawCircle(Color(0x4438BDF8), 19f, scr)
                                    drawLine(Color(0xFFE2E8F0), bA, bB, 4f, cap = StrokeCap.Round)
                                    drawCircle(meta.first, 5f, scr)
                                }
                                drawBox3D(
                                    center = dPt(0f, 0f, 0.14f), halfSize = Vec3(0.085f, 0.085f, 0.042f),
                                    rotZDeg = airHeadingDeg + 45f, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF38BDF8), sideColor = Color(0xFF0369A1), frontColor = Color(0xFF0284C7)
                                )
                            } else {
                                // Helicopter at (airX, airY, altZ) with Helipad at origin
                                drawBox3D(
                                    center = Vec3(0f, 0f, 0.015f), halfSize = Vec3(0.45f, 0.45f, 0.015f),
                                    rotZDeg = 0f, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF334155), sideColor = Color(0xFF1E293B), frontColor = Color(0xFF1E293B)
                                )
                                val altZ = (heliAltMeters / 18f).coerceIn(0f, 1f) * 1.25f
                                val sh = (0.19f * (1f - altZ * 0.35f)).coerceAtLeast(0.07f)
                                drawBox3D(
                                    center = Vec3(airX, airY, 0.02f), halfSize = Vec3(sh, sh * 0.7f, 0.002f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0x99000000), sideColor = Color(0x99000000), frontColor = Color(0x99000000), edgeColor = null
                                )
                                val hr = airHeadingDeg * (PI / 180.0)
                                val ca = cos(hr).toFloat(); val sa = sin(hr).toFloat()
                                fun hPt(lx: Float, ly: Float, lz: Float) = Vec3(airX + lx * ca - ly * sa, airY + lx * sa + ly * ca, altZ + lz)
                                drawBox3D(
                                    center = hPt(0f, +0.075f, 0.05f), halfSize = Vec3(0.15f, 0.015f, 0.012f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF94A3B8), sideColor = Color(0xFF475569), frontColor = Color(0xFF64748B)
                                )
                                drawBox3D(
                                    center = hPt(0f, -0.075f, 0.05f), halfSize = Vec3(0.15f, 0.015f, 0.012f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF94A3B8), sideColor = Color(0xFF475569), frontColor = Color(0xFF64748B)
                                )
                                drawBox3D(
                                    center = hPt(-0.22f, 0f, 0.14f), halfSize = Vec3(0.16f, 0.022f, 0.022f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFFCBD5E1), sideColor = Color(0xFF64748B), frontColor = Color(0xFF94A3B8)
                                )
                                drawBox3D(
                                    center = hPt(0.02f, 0f, 0.14f), halfSize = Vec3(0.16f, 0.09f, 0.08f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFFEF4444), sideColor = Color(0xFF991B1B), frontColor = Color(0xFFDC2626)
                                )
                                drawBox3D(
                                    center = hPt(0.16f, 0f, 0.15f), halfSize = Vec3(0.055f, 0.065f, 0.052f),
                                    rotZDeg = airHeadingDeg, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                    topColor = Color(0xFF7DD3FC), sideColor = Color(0xFF0284C7), frontColor = Color(0xFF38BDF8)
                                )
                                val rMast = project3D(hPt(0.02f, 0f, 0.25f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                val bLen = 0.44f
                                listOf(rotorAngleDeg, rotorAngleDeg + 90f).forEach { deg ->
                                    val ang = (deg + airHeadingDeg) * (PI / 180.0)
                                    val dx = cos(ang).toFloat() * bLen
                                    val dy = sin(ang).toFloat() * bLen
                                    val a = project3D(Vec3(airX - dx, airY - dy, altZ + 0.25f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    val b = project3D(Vec3(airX + dx, airY + dy, altZ + 0.25f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                                    drawLine(Color(0xFFE2E8F0), a, b, 5.5f, cap = StrokeCap.Round)
                                }
                                drawCircle(if (anyLedLit || collisionTicks > 0) Color(0xFF4ADE80) else Color(0xFFEF4444), 6f, rMast)
                            }
                        }

                        ArenaVehicleMode.ARM -> {
                            drawBox3D(
                                center = Vec3(0f, 0f, 0.06f), halfSize = Vec3(0.18f, 0.18f, 0.06f),
                                rotZDeg = stepperAngle, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                topColor = Color(0xFF334155), sideColor = Color(0xFF1E293B), frontColor = Color(0xFF475569)
                            )
                            val a1 = ((servoAngle ?: 90f) - 90f) * 0.7f * (PI / 180.0)
                            val stR = stepperAngle * (PI / 180.0)
                            val pBase = project3D(Vec3(0f, 0f, 0.12f), camTarget, w, h, camYawDeg, camPitchDeg).pt
                            val jx = (sin(a1) * cos(stR)).toFloat() * 0.42f
                            val jy = (sin(a1) * sin(stR)).toFloat() * 0.42f
                            val jz = 0.12f + cos(a1).toFloat() * 0.42f
                            val pJ = project3D(Vec3(jx, jy, jz), camTarget, w, h, camYawDeg, camPitchDeg).pt
                            val ex = jx + cos(stR).toFloat() * 0.30f
                            val ey = jy + sin(stR).toFloat() * 0.30f
                            val ez = (jz - 0.12f).coerceAtLeast(0.05f)
                            val pE = project3D(Vec3(ex, ey, ez), camTarget, w, h, camYawDeg, camPitchDeg).pt
                            drawLine(Color(0xFF38BDF8), pBase, pJ, 11f, cap = StrokeCap.Round)
                            drawLine(Color(0xFFF59E0B), pJ, pE, 8f, cap = StrokeCap.Round)
                            drawCircle(if (anyRelayOn) Color(0xFF4ADE80) else Color(0xFFEF4444), 8f, pE)
                        }

                        ArenaVehicleMode.AIR_TANK -> {
                            val airInput = diagram.parts.firstOrNull { it.type == ComponentType.AIR_PRESSURE_MPS20N }?.let { componentInputs[it.id] }
                            val level = airInput?.analogLevel ?: 0.5f
                            val kpa = level * 400f
                            val valveOpen = (servoAngle ?: 0f) > 45f
                            drawBox3D(
                                center = Vec3(-0.48f, 0f, 0.15f), halfSize = Vec3(0.18f, 0.16f, 0.15f),
                                rotZDeg = 0f, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                topColor = if (anyRelayOn && isRunning) Color(0xFF22C55E) else Color(0xFF475569),
                                sideColor = Color(0xFF1E293B), frontColor = Color(0xFF334155)
                            )
                            val fillCol = when {
                                kpa > 240f -> Color(0xFFEF4444)
                                kpa < 90f -> Color(0xFFFACC15)
                                else -> Color(0xFF22C55E)
                            }
                            val fh = (0.36f * level).coerceIn(0.04f, 0.36f)
                            drawBox3D(
                                center = Vec3(0.10f, 0f, fh), halfSize = Vec3(0.24f, 0.24f, fh),
                                rotZDeg = 0f, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                topColor = fillCol, sideColor = fillCol.copy(alpha = 0.7f), frontColor = fillCol.copy(alpha = 0.85f)
                            )
                            drawBox3D(
                                center = Vec3(0.56f, 0f, 0.32f), halfSize = Vec3(0.06f, 0.06f, 0.12f),
                                rotZDeg = if (valveOpen) 45f else 0f, camTarget = camTarget, w = w, h = h, yawDeg = camYawDeg, pitchDeg = camPitchDeg,
                                topColor = if (valveOpen) Color(0xFFEF4444) else Color(0xFF38BDF8),
                                sideColor = Color(0xFF0369A1), frontColor = Color(0xFF0284C7)
                            )
                        }
                    }
                } else {
                    // ======== 2D TOP-DOWN WIDE ARENA ========
                    fun w2x(wx: Float) = ((wx + WORLD_HALF) / (2f * WORLD_HALF)) * w
                    fun w2y(wy: Float) = ((wy + WORLD_HALF) / (2f * WORLD_HALF)) * h
                    for (i in 1..9) {
                        val gx = w * i / 10f
                        val gy = h * i / 10f
                        drawLine(Color(0xFF111C2E), Offset(gx, 0f), Offset(gx, h), 1f)
                        drawLine(Color(0xFF111C2E), Offset(0f, gy), Offset(w, gy), 1f)
                    }
                    when (mode) {
                        ArenaVehicleMode.CAR, ArenaVehicleMode.DRONE, ArenaVehicleMode.HELICOPTER -> {
                            drawRect(Color(0xFF1E293B), Offset(w * 0.02f, h * 0.02f), Size(w * 0.96f, h * 0.96f), style = Stroke(3f))
                            for (ob in worldObstacles) {
                                val ox = w2x(ob.x - ob.hx)
                                val oy = w2y(ob.y - ob.hy)
                                val ow = (ob.hx * 2f / (2f * WORLD_HALF)) * w
                                val oh = (ob.hy * 2f / (2f * WORLD_HALF)) * h
                                drawRoundRect(ob.sideColor, Offset(ox, oy), Size(ow, oh), CornerRadius(6f))
                                drawRoundRect(ob.topColor, Offset(ox, oy), Size(ow, oh), CornerRadius(6f), style = Stroke(2f))
                            }
                            if (mode == ArenaVehicleMode.CAR) {
                                val cx = w2x(carX); val cy = w2y(carY)
                                val rayMeta = listOf(-20f to Color(0x8822D3EE), +20f to Color(0x8838BDF8), +160f to Color(0x88FB923C), -160f to Color(0x88FBBF24))
                                rayMeta.forEachIndexed { idx, (off, col) ->
                                    val rad = (carHeadingDeg + off) * (PI / 180.0)
                                    val beamLen = (sonarDistances[idx] / (2f * WORLD_HALF * 100f)) * minOf(w, h)
                                    val ex = cx + cos(rad).toFloat() * beamLen
                                    val ey = cy + sin(rad).toFloat() * beamLen
                                    drawLine(if (sonarDistances[idx] < 45f) Color(0xFFEF4444) else col, Offset(cx, cy), Offset(ex, ey), 4f, cap = StrokeCap.Round)
                                }
                                rotate(degrees = carHeadingDeg, pivot = Offset(cx, cy)) {
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx - 18f, cy - 16f), Size(12f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx + 6f, cy - 16f), Size(12f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx - 18f, cy + 11f), Size(12f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0F172A), Offset(cx + 6f, cy + 11f), Size(12f, 5f), CornerRadius(2f))
                                    drawRoundRect(Color(0xFF0284C7), Offset(cx - 21f, cy - 12f), Size(42f, 24f), CornerRadius(6f))
                                    drawRoundRect(Color(0xFF38BDF8), Offset(cx - 21f, cy - 12f), Size(42f, 24f), CornerRadius(6f), style = Stroke(2f))
                                    val hc = if (anyLedLit || collisionTicks > 0) Color(0xFFFDE047) else Color(0xFF94A3B8)
                                    drawCircle(hc, 3.5f, Offset(cx + 18f, cy - 7f))
                                    drawCircle(hc, 3.5f, Offset(cx + 18f, cy + 7f))
                                }
                            } else {
                                val cx = w2x(airX); val cy = w2y(airY)
                                val altScale = 1f + (heliAltMeters / 18f).coerceIn(0f, 0.5f)
                                rotate(degrees = airHeadingDeg, pivot = Offset(cx, cy)) {
                                    drawCircle(Color(0x3338BDF8), 28f * altScale, Offset(cx, cy))
                                    drawRoundRect(if (mode == ArenaVehicleMode.HELICOPTER) Color(0xFFDC2626) else Color(0xFF0284C7), Offset(cx - 18f, cy - 12f), Size(36f, 24f), CornerRadius(6f))
                                    rotate(degrees = rotorAngleDeg, pivot = Offset(cx, cy)) {
                                        drawLine(Color(0xFFE2E8F0), Offset(cx - 26f * altScale, cy), Offset(cx + 26f * altScale, cy), 3.5f, cap = StrokeCap.Round)
                                        drawLine(Color(0xFFE2E8F0), Offset(cx, cy - 26f * altScale), Offset(cx, cy + 26f * altScale), 3.5f, cap = StrokeCap.Round)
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
                            val airInput = diagram.parts.firstOrNull { it.type == ComponentType.AIR_PRESSURE_MPS20N }?.let { componentInputs[it.id] }
                            val level = airInput?.analogLevel ?: 0.5f
                            val kpa = level * 400f
                            val fillCol = when { kpa > 240f -> Color(0xFFEF4444); kpa < 90f -> Color(0xFFFACC15); else -> Color(0xFF22C55E) }
                            val tankLeft = w * 0.42f; val tankTop = h * 0.24f; val tankW = w * 0.32f; val tankH = h * 0.56f
                            val fillH = (tankH - 12f) * level.coerceIn(0.04f, 1f)
                            drawRoundRect(Color(0xFF1E293B), Offset(tankLeft, tankTop), Size(tankW, tankH), CornerRadius(24f))
                            drawRoundRect(fillCol.copy(alpha = 0.75f), Offset(tankLeft + 6f, tankTop + tankH - 6f - fillH), Size(tankW - 12f, fillH), CornerRadius(18f))
                            drawRoundRect(Color(0xFF94A3B8), Offset(tankLeft, tankTop), Size(tankW, tankH), CornerRadius(24f), style = Stroke(3f))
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
                    else -> {
                        val lvl = diagram.parts.firstOrNull { it.type == ComponentType.AIR_PRESSURE_MPS20N }?.let { componentInputs[it.id]?.analogLevel } ?: 0.5f
                        "Pressure: ${(lvl * 400f).roundToInt()} kPa • Pump: ${if (anyRelayOn) "ON" else "OFF"}"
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
