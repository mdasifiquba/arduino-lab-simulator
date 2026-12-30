package com.example.mycompose.simulator.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.ComponentOutputState
import com.example.mycompose.simulator.engine.OledDrawCmd
import com.example.mycompose.simulator.engine.SimulationSnapshot
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentCategory
import com.example.mycompose.simulator.model.ComponentType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders ANY Arduino / ESP32 / Breadboard / Sensor / Basic circuit on a realistic 3D Electronics Lab Workbench
 * with extruded 3D hardware modules, glowing LEDs, live displays, rotating actuators, and 3D arched jumper wires.
 */
internal fun DrawScope.renderCircuit3DWorkbench(
    diagram: CircuitDiagram,
    snapshot: SimulationSnapshot,
    componentInputs: Map<String, ComponentInputState>,
    isRunning: Boolean,
    animPhase: Float,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float
) {
    if (diagram.parts.isEmpty()) return

    // Compute world mapping so any circuit fits centered onto a realistic 2.4m x 1.8m ESD workbench mat
    val minX = diagram.parts.minOf { it.x }
    val minY = diagram.parts.minOf { it.y }
    val maxX = diagram.parts.maxOf { it.x + it.type.defaultWidth }
    val maxY = diagram.parts.maxOf { it.y + it.type.defaultHeight }
    val midX = (minX + maxX) * 0.5f
    val midY = (minY + maxY) * 0.5f
    val span = maxOf(maxX - minX, maxY - minY, 260f)
    val worldScale = 2.05f / span

    fun c2w(px: Float, py: Float): Pair<Float, Float> {
        val wx = (px - midX) * worldScale
        // Flip Y so top-of-diagram sits toward back (+Y) and bottom sits toward camera (-Y)
        val wy = -(py - midY) * worldScale
        return wx to wy
    }

    fun addLitCylinder(
        out: MutableList<SceneQuad>,
        center: Vec3,
        radius: Float,
        halfHeight: Float,
        topColor: Color,
        sideColor: Color,
        camTarget2: Vec3,
        segs: Int = 8,
        edgeColor: Color? = Color(0x44FFFFFF),
        applyLighting: Boolean = true
    ) {
        val topPts = mutableListOf<ProjPt>()
        val step = (2.0 * PI) / segs
        for (i in 0 until segs) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = center.x + cos(a0).toFloat() * radius
            val y0 = center.y + sin(a0).toFloat() * radius
            val x1 = center.x + cos(a1).toFloat() * radius
            val y1 = center.y + sin(a1).toFloat() * radius
            val zb = center.z - halfHeight
            val zt = center.z + halfHeight
            addLitQuad(
                out,
                Vec3(x0, y0, zb), Vec3(x1, y1, zb), Vec3(x1, y1, zt), Vec3(x0, y0, zt),
                sideColor, camTarget2, w, h, yawDeg, pitchDeg, camDist,
                stroke = edgeColor, applyLighting = applyLighting
            )
            val ptTop = project3D(Vec3(x0, y0, zt), camTarget2, w, h, yawDeg, pitchDeg, camDist)
            topPts += ptTop
        }
        if (topPts.size >= 3 && topPts.all { it.valid }) {
            val avgD = topPts.map { it.depth }.average().toFloat() - 0.002f
            val col = if (applyLighting) shadeColor(topColor, Vec3(0f, 0f, 1f)) else topColor
            out += SceneQuad(topPts, avgD, col, edgeColor)
        }
    }

    // 1. ESD Anti-Static Electronics Lab Mat + Grid
    val matHalfW = ((maxX - minX) * worldScale * 0.5f + 0.34f).coerceAtLeast(1.15f)
    val matHalfH = ((maxY - minY) * worldScale * 0.5f + 0.28f).coerceAtLeast(0.88f)
    val matQuads = mutableListOf<SceneQuad>()
    addLitBox(
        matQuads, Vec3(0f, 0f, -0.015f), Vec3(matHalfW, matHalfH, 0.015f), 0f,
        Color(0xFF0F2438), Color(0xFF091422), Color(0xFF132C44),
        camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x7738BDF8), applyLighting = false, depthBias = 6f
    )
    matQuads.forEach { drawSceneQuad(it) }

    val gridX = 8
    for (i in -gridX..gridX) {
        val gx = (i.toFloat() / gridX) * matHalfW
        drawLine3D(Vec3(gx, -matHalfH, 0.002f), Vec3(gx, +matHalfH, 0.002f), Color(0x2438BDF8), 1f, camTarget, w, h, yawDeg, pitchDeg, camDist)
    }
    val gridY = 6
    for (j in -gridY..gridY) {
        val gy = (j.toFloat() / gridY) * matHalfH
        drawLine3D(Vec3(-matHalfW, gy, 0.002f), Vec3(+matHalfW, gy, 0.002f), Color(0x2438BDF8), 1f, camTarget, w, h, yawDeg, pitchDeg, camDist)
    }

    // 2. Collect all 3D Component Solids + Remember Live Glow/Overlay Anchors
    val sceneQuads = mutableListOf<SceneQuad>()
    val postEffects = mutableListOf<() -> Unit>()

    for (part in diagram.parts) {
        val out = snapshot.outputs[part.id] ?: ComponentOutputState()
        val inp = componentInputs[part.id] ?: ComponentInputState()
        val cx2d = part.x + part.type.defaultWidth * 0.5f
        val cy2d = part.y + part.type.defaultHeight * 0.5f
        val (wx, wy) = c2w(cx2d, cy2d)
        val hx = (part.type.defaultWidth * worldScale * 0.48f).coerceAtLeast(0.055f)
        val hy = (part.type.defaultHeight * worldScale * 0.48f).coerceAtLeast(0.055f)
        val rot = -part.rotation.toFloat()

        val rad = rot * (PI / 180.0)
        val ca = cos(rad).toFloat()
        val sa = sin(rad).toFloat()
        fun pLocal(lx: Float, ly: Float, lz: Float) = Vec3(
            wx + lx * ca - ly * sa,
            wy + lx * sa + ly * ca,
            lz
        )

        // Subtle component drop shadow
        addLitBox(
            sceneQuads, Vec3(wx, wy, 0.003f), Vec3(hx * 1.04f, hy * 1.04f, 0.002f), rot,
            Color(0x66000000), Color(0x66000000), Color(0x66000000),
            camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null, applyLighting = false, depthBias = 0.25f
        )

        when (part.type) {
            ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_MEGA, ComponentType.ARDUINO_NANO -> {
                val pcbCol = if (part.type == ComponentType.ARDUINO_MEGA) Color(0xFF006D77) else Color(0xFF00818A)
                addLitBox(
                    sceneQuads, Vec3(wx, wy, 0.022f), Vec3(hx, hy, 0.018f), rot,
                    pcbCol, Color(0xFF004F54), Color(0xFF006269),
                    camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x665EEAD4)
                )
                // Metallic USB Port (Left side) + Barrel DC Jack
                addLitBox(
                    sceneQuads, pLocal(-hx * 0.85f, +hy * 0.35f, 0.062f), Vec3(hx * 0.22f, hy * 0.22f, 0.028f), rot,
                    Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFF94A3B8),
                    camTarget, w, h, yawDeg, pitchDeg, camDist
                )
                if (part.type != ComponentType.ARDUINO_NANO) {
                    addLitBox(
                        sceneQuads, pLocal(-hx * 0.82f, -hy * 0.48f, 0.060f), Vec3(hx * 0.20f, hy * 0.18f, 0.026f), rot,
                        Color(0xFF1E293B), Color(0xFF020617), Color(0xFF0F172A),
                        camTarget, w, h, yawDeg, pitchDeg, camDist
                    )
                }
                // Main Black Microcontroller IC Chip
                addLitBox(
                    sceneQuads, pLocal(hx * 0.08f, -hy * 0.10f, 0.048f), Vec3(hx * 0.38f, hy * 0.18f, 0.012f), rot,
                    Color(0xFF1E293B), Color(0xFF020617), Color(0xFF0F172A),
                    camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x4494A3B8)
                )
                // Dual Female Pin Header Rails + Gold Pin Sockets
                addLitBox(sceneQuads, pLocal(+hx * 0.06f, +hy * 0.84f, 0.048f), Vec3(hx * 0.72f, 0.024f, 0.015f), rot, Color(0xFF1E293B), Color(0xFF020617), Color(0xFF0F172A), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(+hx * 0.06f, -hy * 0.84f, 0.048f), Vec3(hx * 0.68f, 0.024f, 0.015f), rot, Color(0xFF1E293B), Color(0xFF020617), Color(0xFF0F172A), camTarget, w, h, yawDeg, pitchDeg, camDist)
                // Red RESET Tactile Button + Silver 16MHz Crystal + Voltage Regulator
                addLitCylinder(sceneQuads, pLocal(-hx * 0.74f, +hy * 0.76f, 0.056f), 0.022f, 0.014f, Color(0xFFEF4444), Color(0xFF991B1B), camTarget)
                addLitBox(sceneQuads, pLocal(-hx * 0.35f, +hy * 0.16f, 0.048f), Vec3(0.036f, 0.016f, 0.010f), rot, Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(-hx * 0.56f, -hy * 0.25f, 0.048f), Vec3(0.026f, 0.026f, 0.012f), rot, Color(0xFF334155), Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist)

                // Live Power & Built-in LEDs + Gold Pin Headers + PCB Label
                postEffects += {
                    for (pIdx in -5..5) {
                        val pxOff = pIdx * (hx * 0.11f) + hx * 0.06f
                        val topPin = project3D(pLocal(pxOff, +hy * 0.84f, 0.065f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (topPin.valid) drawCircle(Color(0xFFFACC15), 2.1f, topPin.pt)
                        val botPin = project3D(pLocal(pxOff, -hy * 0.84f, 0.065f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (botPin.valid) drawCircle(Color(0xFFFACC15), 2.1f, botPin.pt)
                    }
                    val pOn = project3D(pLocal(+hx * 0.55f, +hy * 0.45f, 0.048f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    if (pOn.valid) drawCircle(if (isRunning) Color(0xFF22C55E) else Color(0xFF065F46), 4.5f, pOn.pt)
                    val pL = project3D(pLocal(-hx * 0.18f, +hy * 0.55f, 0.048f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    if (pL.valid && snapshot.boardBuiltinLed && isRunning) {
                        drawCircle(Color(0x66FACC15), 11f, pL.pt)
                        drawCircle(Color(0xFFFDE047), 4.8f, pL.pt)
                    }
                    val lblPt = project3D(pLocal(+hx * 0.12f, +hy * 0.34f, 0.044f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    if (lblPt.valid) {
                        val bPaint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            textAlign = android.graphics.Paint.Align.CENTER
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            color = android.graphics.Color.argb(215, 224, 242, 254)
                            textSize = 18f
                        }
                        val bTitle = when (part.type) {
                            ComponentType.ARDUINO_MEGA -> "MEGA 2560"
                            ComponentType.ARDUINO_NANO -> "NANO"
                            else -> "ARDUINO UNO"
                        }
                        drawContext.canvas.nativeCanvas.drawText(bTitle, lblPt.pt.x, lblPt.pt.y, bPaint)
                    }
                }
            }

            ComponentType.ESP32_DEVKIT, ComponentType.ESP32_CAM -> {
                // Dark charcoal ESP32 PCB + Silver RF Shield Can (or Camera Lens)
                addLitBox(
                    sceneQuads, Vec3(wx, wy, 0.022f), Vec3(hx, hy, 0.018f), rot,
                    Color(0xFF1E293B), Color(0xFF090F1B), Color(0xFF0F172A),
                    camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x6638BDF8)
                )
                // Side Gold Header Pins
                addLitBox(sceneQuads, pLocal(-hx * 0.85f, 0f, 0.046f), Vec3(0.020f, hy * 0.84f, 0.014f), rot, Color(0xFFEAB308), Color(0xFF854D0E), Color(0xFFCA8A04), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(+hx * 0.85f, 0f, 0.046f), Vec3(0.020f, hy * 0.84f, 0.014f), rot, Color(0xFFEAB308), Color(0xFF854D0E), Color(0xFFCA8A04), camTarget, w, h, yawDeg, pitchDeg, camDist)
                if (part.type == ComponentType.ESP32_CAM) {
                    // OV2640 Camera Lens Block + Flash LED
                    addLitBox(sceneQuads, pLocal(0f, +hy * 0.12f, 0.068f), Vec3(hx * 0.42f, hx * 0.42f, 0.036f), rot, Color(0xFF0F172A), Color(0xFF020617), Color(0xFF334155), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0xFF38BDF8))
                    postEffects += {
                        val lens = project3D(pLocal(0f, +hy * 0.12f, 0.11f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (lens.valid) {
                            drawCircle(Color(0xFF1E3A5F), 11f, lens.pt)
                            drawCircle(Color(0xFF38BDF8), 5f, lens.pt)
                        }
                        val flash = project3D(pLocal(+hx * 0.48f, -hy * 0.45f, 0.05f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (flash.valid && out.cameraFlashOn) {
                            drawCircle(Color(0x88FEF08A), 18f, flash.pt)
                            drawCircle(Color.White, 6f, flash.pt)
                        }
                    }
                } else {
                    // Silver WROOM RF Shield Can + Micro-USB
                    addLitBox(sceneQuads, pLocal(0f, +hy * 0.36f, 0.056f), Vec3(hx * 0.56f, hy * 0.32f, 0.020f), rot, Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    addLitBox(sceneQuads, pLocal(0f, -hy * 0.85f, 0.048f), Vec3(hx * 0.24f, hy * 0.14f, 0.016f), rot, Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    postEffects += {
                        val bLed = project3D(pLocal(-hx * 0.38f, -hy * 0.48f, 0.048f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (bLed.valid && snapshot.boardBuiltinLed && isRunning) {
                            drawCircle(Color(0x6638BDF8), 11f, bLed.pt)
                            drawCircle(Color(0xFF38BDF8), 4.8f, bLed.pt)
                        }
                    }
                }
            }

            ComponentType.RASPBERRY_PI_PICO, ComponentType.RASPBERRY_PI_4 -> {
                addLitBox(
                    sceneQuads, Vec3(wx, wy, 0.022f), Vec3(hx, hy, 0.018f), rot,
                    Color(0xFF16A34A), Color(0xFF14532D), Color(0xFF15803D),
                    camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x6686EFAC)
                )
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.048f), Vec3(hx * 0.26f, hy * 0.26f, 0.012f), rot, Color(0xFF334155), Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(+hx * 0.72f, 0f, 0.064f), Vec3(hx * 0.22f, hy * 0.42f, 0.032f), rot, Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
            }

            ComponentType.BREADBOARD -> {
                addLitBox(
                    sceneQuads, Vec3(wx, wy, 0.028f), Vec3(hx, hy, 0.026f), rot,
                    Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFFCBD5E1),
                    camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x6664748B)
                )
                // Red & Blue Power Rail Stripes + Center DIP Trench
                addLitBox(sceneQuads, pLocal(0f, +hy * 0.85f, 0.056f), Vec3(hx * 0.94f, 0.012f, 0.002f), rot, Color(0xFFEF4444), Color(0xFFEF4444), Color(0xFFEF4444), camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null)
                addLitBox(sceneQuads, pLocal(0f, -hy * 0.85f, 0.056f), Vec3(hx * 0.94f, 0.012f, 0.002f), rot, Color(0xFF2563EB), Color(0xFF2563EB), Color(0xFF2563EB), camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null)
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.055f), Vec3(hx * 0.95f, hy * 0.08f, 0.003f), rot, Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null)
            }

            ComponentType.LED, ComponentType.RGB_LED -> {
                val baseLedCol = if (part.type == ComponentType.RGB_LED) {
                    Color(
                        red = out.rgbRed.coerceIn(0.25f, 1f),
                        green = out.rgbGreen.coerceIn(0.25f, 1f),
                        blue = out.rgbBlue.coerceIn(0.25f, 1f)
                    )
                } else {
                    when ((part.attrs["color"] ?: "red").lowercase()) {
                        "green" -> Color(0xFF22C55E)
                        "blue" -> Color(0xFF38BDF8)
                        "yellow" -> Color(0xFFFACC15)
                        "white" -> Color(0xFFF8FAFC)
                        else -> Color(0xFFEF4444)
                    }
                }
                val lit = if (part.type == ComponentType.RGB_LED) maxOf(out.rgbRed, out.rgbGreen, out.rgbBlue) else out.ledBrightness
                val isOn = isRunning && lit > 0.12f
                // Twin metal legs rising from bench + cylindrical collar + 3D Domed LED Capsule
                addLitBox(sceneQuads, pLocal(-0.018f, 0f, 0.036f), Vec3(0.005f, 0.005f, 0.036f), rot, Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(+0.018f, 0f, 0.036f), Vec3(0.005f, 0.005f, 0.036f), rot, Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                val domeCol = if (isOn) baseLedCol else baseLedCol.copy(alpha = 0.45f)
                addLitCylinder(sceneQuads, pLocal(0f, 0f, 0.074f), 0.046f, 0.010f, domeCol, domeCol, camTarget, segs = 10, edgeColor = Color(0x99FFFFFF), applyLighting = !isOn)
                addLitCylinder(sceneQuads, pLocal(0f, 0f, 0.118f), 0.038f, 0.038f, domeCol, domeCol, camTarget, segs = 10, edgeColor = Color(0xAAFFFFFF), applyLighting = !isOn)
                addLitCylinder(sceneQuads, pLocal(0f, 0f, 0.162f), 0.024f, 0.010f, Color.White.copy(alpha = if (isOn) 0.9f else 0.25f), domeCol, camTarget, segs = 8, applyLighting = false)
                postEffects += {
                    if (isOn) {
                        val glowPt = project3D(pLocal(0f, 0f, 0.15f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (glowPt.valid) {
                            drawCircle(baseLedCol.copy(alpha = (0.35f * lit).coerceIn(0.18f, 0.55f)), 26f, glowPt.pt)
                            drawCircle(Color.White.copy(alpha = 0.85f), 7f, glowPt.pt)
                        }
                    }
                }
            }

            ComponentType.RESISTOR -> {
                // Steel leads + beige ceramic body + orange/red/brown color bands
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.022f), Vec3(hx * 0.92f, 0.006f, 0.006f), rot, Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.032f), Vec3(hx * 0.48f, 0.024f, 0.022f), rot, Color(0xFFE6C994), Color(0xFFA68652), Color(0xFFC4A269), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(-hx * 0.20f, 0f, 0.034f), Vec3(0.010f, 0.026f, 0.024f), rot, Color(0xFFDC2626), Color(0xFF991B1B), Color(0xFFB91C1C), camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null)
                addLitBox(sceneQuads, pLocal(+hx * 0.05f, 0f, 0.034f), Vec3(0.010f, 0.026f, 0.024f), rot, Color(0xFF7C2D12), Color(0xFF451A03), Color(0xFF7C2D12), camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null)
            }

            ComponentType.PUSHBUTTON, ComponentType.TOUCH_TTP223, ComponentType.SLIDE_SWITCH, ComponentType.DIP_SWITCH_8 -> {
                val baseC = if (part.type == ComponentType.TOUCH_TTP223) Color(0xFF0284C7) else Color(0xFF334155)
                addLitBox(sceneQuads, Vec3(wx, wy, 0.025f), Vec3(hx, hy, 0.022f), rot, baseC, Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist)
                val pressedZ = if (inp.pressed || inp.switchOn) 0.044f else 0.068f
                val capCol = if (inp.pressed || inp.switchOn) Color(0xFF10B981) else Color(0xFFEF4444)
                addLitBox(sceneQuads, pLocal(0f, 0f, pressedZ), Vec3(hx * 0.52f, hy * 0.52f, 0.022f), rot, capCol, Color(0xFF1E293B), capCol, camTarget, w, h, yawDeg, pitchDeg, camDist)
            }

            ComponentType.POTENTIOMETER, ComponentType.ROTARY_ENCODER -> {
                addLitBox(sceneQuads, Vec3(wx, wy, 0.028f), Vec3(hx * 0.85f, hy * 0.85f, 0.025f), rot, Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFF0369A1), camTarget, w, h, yawDeg, pitchDeg, camDist)
                val knobRot = rot + (inp.analogLevel * 270f - 135f)
                addLitCylinder(sceneQuads, pLocal(0f, 0f, 0.088f), hx * 0.46f, 0.042f, Color(0xFF1E293B), Color(0xFF0F172A), camTarget, segs = 10, edgeColor = Color(0x8838BDF8))
                // White pointer rib on top of knob
                addLitBox(sceneQuads, pLocal(+hx * 0.18f, 0f, 0.132f), Vec3(hx * 0.22f, 0.010f, 0.005f), knobRot, Color.White, Color.White, Color.White, camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor = null)
            }

            ComponentType.BUZZER -> {
                val buzHot = isRunning && out.buzzerActive
                addLitCylinder(
                    sceneQuads, Vec3(wx, wy, 0.050f), hx * 0.82f, 0.046f,
                    if (buzHot) Color(0xFFEF4444) else Color(0xFF1E293B),
                    Color(0xFF0F172A), camTarget, segs = 12, edgeColor = Color(0x8894A3B8)
                )
                addLitCylinder(
                    sceneQuads, pLocal(0f, 0f, 0.098f), hx * 0.28f, 0.005f,
                    Color(0xFFFACC15), Color(0xFFA16207), camTarget, segs = 8
                )
                postEffects += {
                    if (buzHot) {
                        val bPt = project3D(pLocal(0f, 0f, 0.12f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (bPt.valid) {
                            val r = 18f + abs(sin(animPhase * 2.5f)) * 20f
                            drawCircle(Color(0xCCEF4444), r, bPt.pt, style = Stroke(3.0f))
                            drawCircle(Color(0x99FDE047), r + 10f, bPt.pt, style = Stroke(2.2f))
                        }
                    }
                }
            }

            ComponentType.ULTRASONIC_HCSR04 -> {
                addLitBox(sceneQuads, Vec3(wx, wy, 0.025f), Vec3(hx, hy, 0.020f), rot, Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFF0369A1), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x887DD3FC))
                // Silver Quartz Crystal Oscillator at top center
                addLitBox(sceneQuads, pLocal(0f, +hy * 0.65f, 0.056f), Vec3(hx * 0.18f, hy * 0.16f, 0.014f), rot, Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFF94A3B8), camTarget, w, h, yawDeg, pitchDeg, camDist)
                // Twin Extruded Silver Cylindrical Sonar Transducer Barrels (T & R) + Dark Mesh Core
                val barrelR = (hy * 0.56f).coerceAtLeast(0.055f)
                addLitCylinder(sceneQuads, pLocal(-hx * 0.48f, 0f, 0.095f), barrelR, 0.052f, Color(0xFFE2E8F0), Color(0xFF94A3B8), camTarget, segs = 10)
                addLitCylinder(sceneQuads, pLocal(-hx * 0.48f, 0f, 0.148f), barrelR * 0.62f, 0.004f, Color(0xFF1E293B), Color(0xFF0F172A), camTarget, segs = 10, edgeColor = Color(0x8894A3B8))
                addLitCylinder(sceneQuads, pLocal(+hx * 0.48f, 0f, 0.095f), barrelR, 0.052f, Color(0xFFE2E8F0), Color(0xFF94A3B8), camTarget, segs = 10)
                addLitCylinder(sceneQuads, pLocal(+hx * 0.48f, 0f, 0.148f), barrelR * 0.62f, 0.004f, Color(0xFF1E293B), Color(0xFF0F172A), camTarget, segs = 10, edgeColor = Color(0x8894A3B8))
                postEffects += {
                    if (isRunning) {
                        val rayLen = ((inp.distanceCm / 250f).coerceIn(0.15f, 1f)) * 0.55f
                        val orig = project3D(pLocal(0f, -hy * 0.3f, 0.11f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        val eL = project3D(pLocal(-rayLen * 0.32f, -hy * 0.3f - rayLen, 0.11f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        val eR = project3D(pLocal(+rayLen * 0.32f, -hy * 0.3f - rayLen, 0.11f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                        if (orig.valid && eL.valid && eR.valid) {
                            val coneCol = if (inp.distanceCm < 50f) Color(0x44EF4444) else Color(0x3322D3EE)
                            val strokeCol = if (inp.distanceCm < 50f) Color(0xFFEF4444) else Color(0xFF22D3EE)
                            val path = Path().apply {
                                moveTo(orig.pt.x, orig.pt.y)
                                lineTo(eL.pt.x, eL.pt.y)
                                lineTo(eR.pt.x, eR.pt.y)
                                close()
                            }
                            drawPath(path, coneCol)
                            drawPath(path, strokeCol, style = Stroke(2f))
                        }
                    }
                }
            }

            ComponentType.LCD_16X2, ComponentType.LCD_20X4, ComponentType.OLED_SSD1306,
            ComponentType.TFT_ILI9341, ComponentType.NOKIA_5110, ComponentType.SEVEN_SEGMENT,
            ComponentType.FOUR_DIGIT_7SEG, ComponentType.LED_DOT_MATRIX, ComponentType.LED_BAR_GRAPH -> {
                val bezelCol = when (part.type) {
                    ComponentType.LCD_16X2, ComponentType.LCD_20X4 -> Color(0xFF15803D)
                    ComponentType.TFT_ILI9341 -> Color(0xFFB91C1C)
                    else -> Color(0xFF1E293B)
                }
                addLitBox(sceneQuads, Vec3(wx, wy, 0.032f), Vec3(hx, hy, 0.028f), rot, bezelCol, Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x6694A3B8))
                val screenBg = when {
                    !isRunning -> Color(0xFF090D16)
                    part.type == ComponentType.LCD_16X2 || part.type == ComponentType.LCD_20X4 ->
                        if (out.lcdState.backlight) Color(0xFF0EA5E9) else Color(0xFF0F2942)
                    part.type == ComponentType.NOKIA_5110 -> Color(0xFF38BDF8)
                    else -> Color(0xFF030712)
                }
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.064f), Vec3(hx * 0.84f, hy * 0.72f, 0.004f), rot, screenBg, Color(0xFF020617), Color(0xFF020617), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x8838BDF8), applyLighting = false)

                postEffects += {
                    val centerPt = project3D(pLocal(0f, 0f, 0.072f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    if (centerPt.valid && isRunning) {
                        val labelText = when {
                            part.type == ComponentType.LCD_16X2 || part.type == ComponentType.LCD_20X4 ->
                                out.lcdState.line0.trim().ifEmpty { "LCD Ready" }
                            part.type == ComponentType.OLED_SSD1306 || part.type == ComponentType.TFT_ILI9341 || part.type == ComponentType.NOKIA_5110 ->
                                out.oledState.commands.filterIsInstance<OledDrawCmd.Text>().take(2).joinToString(" ") { it.text }.ifEmpty { "OLED ON" }
                            part.type == ComponentType.FOUR_DIGIT_7SEG -> out.tm1637Text
                            part.type == ComponentType.SEVEN_SEGMENT -> "0x${out.sevenSegMask.toString(16).uppercase()}"
                            part.type == ComponentType.LED_BAR_GRAPH -> "${out.barGraphLevels.count { it }}/10 LEDs"
                            else -> "MATRIX ON"
                        }
                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            textAlign = android.graphics.Paint.Align.CENTER
                            typeface = android.graphics.Typeface.MONOSPACE
                            color = if (part.type == ComponentType.LCD_16X2 || part.type == ComponentType.LCD_20X4) {
                                android.graphics.Color.WHITE
                            } else {
                                android.graphics.Color.rgb(56, 189, 248)
                            }
                            textSize = 20f
                        }
                        drawContext.canvas.nativeCanvas.drawText(labelText.take(16), centerPt.pt.x, centerPt.pt.y + 6f, paint)
                    }
                }
            }

            ComponentType.SERVO, ComponentType.STEPPER_28BYJ48, ComponentType.DC_TT_MOTOR,
            ComponentType.DC_MOTOR_L298N, ComponentType.CAR_CHASSIS_4WD, ComponentType.HELI_BLDC_ROTOR, ComponentType.QUAD_DRONE_FC -> {
                val bodyCol = when (part.type) {
                    ComponentType.SERVO -> Color(0xFF0284C7)
                    ComponentType.DC_TT_MOTOR -> Color(0xFFF59E0B)
                    ComponentType.DC_MOTOR_L298N -> Color(0xFFDC2626)
                    else -> Color(0xFF334155)
                }
                addLitBox(sceneQuads, Vec3(wx, wy, 0.036f), Vec3(hx * 0.88f, hy * 0.88f, 0.034f), rot, bodyCol, Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x66FFFFFF))
                val hornAngle = when (part.type) {
                    ComponentType.SERVO -> rot + out.servoAngle - 90f
                    ComponentType.STEPPER_28BYJ48 -> rot + out.stepperAngle
                    else -> rot + animPhase * (if (abs(out.motorRpm) > 0.05f && isRunning) 120f * out.motorRpm else 0f)
                }
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.088f), Vec3(hx * 0.68f, 0.022f, 0.012f), hornAngle, Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFFCBD5E1), camTarget, w, h, yawDeg, pitchDeg, camDist)
            }

            ComponentType.RELAY_MODULE -> {
                addLitBox(sceneQuads, Vec3(wx, wy, 0.020f), Vec3(hx, hy, 0.016f), rot, Color(0xFF15803D), Color(0xFF064E3B), Color(0xFF166534), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(-hx * 0.12f, 0f, 0.068f), Vec3(hx * 0.45f, hy * 0.56f, 0.034f), rot, Color(0xFF0284C7), Color(0xFF0369A1), Color(0xFF0C4A6E), camTarget, w, h, yawDeg, pitchDeg, camDist)
                postEffects += {
                    val rPt = project3D(pLocal(+hx * 0.55f, +hy * 0.35f, 0.044f), camTarget, w, h, yawDeg, pitchDeg, camDist)
                    if (rPt.valid && isRunning && out.relayActive) {
                        drawCircle(Color(0x66EF4444), 12f, rPt.pt)
                        drawCircle(Color(0xFFEF4444), 5f, rPt.pt)
                    }
                }
            }

            ComponentType.BATTERY_3V, ComponentType.BATTERY_5V, ComponentType.BATTERY_9V, ComponentType.BATTERY_12V -> {
                val batCol = when (part.type) {
                    ComponentType.BATTERY_3V -> Color(0xFF94A3B8)
                    ComponentType.BATTERY_9V -> Color(0xFFD97706)
                    ComponentType.BATTERY_12V -> Color(0xFFDC2626)
                    else -> Color(0xFF0284C7)
                }
                addLitBox(sceneQuads, Vec3(wx, wy, 0.048f), Vec3(hx * 0.88f, hy * 0.88f, 0.044f), rot, batCol, Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x66FDE047))
                addLitBox(sceneQuads, pLocal(+hx * 0.42f, +hy * 0.25f, 0.102f), Vec3(0.022f, 0.022f, 0.012f), rot, Color(0xFFEF4444), Color(0xFF991B1B), Color(0xFFDC2626), camTarget, w, h, yawDeg, pitchDeg, camDist)
                addLitBox(sceneQuads, pLocal(+hx * 0.42f, -hy * 0.25f, 0.102f), Vec3(0.022f, 0.022f, 0.012f), rot, Color(0xFF1E293B), Color(0xFF020617), Color(0xFF0F172A), camTarget, w, h, yawDeg, pitchDeg, camDist)
            }

            else -> {
                // Remaining Sensors, Logic Gates, Keypad, NeoPixel Ring, Camera OV7670, etc.
                val modCol = when (part.type.category) {
                    ComponentCategory.SENSOR -> Color(0xFF0369A1)
                    ComponentCategory.LOGIC -> Color(0xFF334155)
                    ComponentCategory.DISPLAY -> Color(0xFF7C3AED)
                    ComponentCategory.INPUT -> Color(0xFF0F766E)
                    else -> Color(0xFF475569)
                }
                addLitBox(sceneQuads, Vec3(wx, wy, 0.024f), Vec3(hx, hy, 0.020f), rot, modCol, Color(0xFF0F172A), Color(0xFF1E293B), camTarget, w, h, yawDeg, pitchDeg, camDist, Color(0x5538BDF8))
                // Top sensor element / dome / IC chip
                val topElCol = when (part.type) {
                    ComponentType.DHT22 -> Color(0xFFF8FAFC)
                    ComponentType.MQ2_GAS -> Color(0xFFCBD5E1)
                    ComponentType.PIR_MOTION -> Color(0xFFE2E8F0)
                    else -> Color(0xFF1E293B)
                }
                addLitBox(sceneQuads, pLocal(0f, 0f, 0.056f), Vec3(hx * 0.46f, hy * 0.46f, 0.018f), rot, topElCol, Color(0xFF334155), Color(0xFF475569), camTarget, w, h, yawDeg, pitchDeg, camDist)
            }
        }
    }

    // 3. Draw all depth-sorted 3D Hardware Bodies
    sceneQuads.sortedByDescending { it.avgDepth }.forEach { drawSceneQuad(it) }

    // 4. Draw High-Arch 3D DuPont Jumper Wires with Black Pin Connector Boots!
    val partMap = diagram.parts.associateBy { it.id }
    diagram.wires.forEachIndexed { idx, wConn ->
        val p1 = partMap[wConn.fromPartId]?.pinWorldPos(wConn.fromPin) ?: return@forEachIndexed
        val p2 = partMap[wConn.toPartId]?.pinWorldPos(wConn.toPin) ?: return@forEachIndexed
        val (x1, y1) = c2w(p1.first, p1.second)
        val (x2, y2) = c2w(p2.first, p2.second)
        val wireCol = wireColorFromName(wConn.colorName)
        val archH = 0.18f + (idx % 4) * 0.035f
        val segs = 8
        val wirePath = Path()
        var started = false
        var startBoot: ProjPt? = null
        var endBoot: ProjPt? = null
        for (s in 0..segs) {
            val t = s.toFloat() / segs
            val wxPt = x1 + (x2 - x1) * t
            val wyPt = y1 + (y2 - y1) * t
            val wzPt = 0.055f + 4f * t * (1f - t) * archH
            val pr = project3D(Vec3(wxPt, wyPt, wzPt), camTarget, w, h, yawDeg, pitchDeg, camDist)
            if (pr.valid) {
                if (s == 0) startBoot = pr
                if (s == segs) endBoot = pr
                if (!started) {
                    wirePath.moveTo(pr.pt.x, pr.pt.y)
                    started = true
                } else {
                    wirePath.lineTo(pr.pt.x, pr.pt.y)
                }
            }
        }
        if (started) {
            drawPath(wirePath, Color(0x66000000), style = Stroke(width = 5.4f, cap = StrokeCap.Round))
            drawPath(wirePath, wireCol, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            startBoot?.let { drawCircle(Color(0xFF0F172A), 4.2f, it.pt) }
            endBoot?.let { drawCircle(Color(0xFF0F172A), 4.2f, it.pt) }
        }
    }

    // 5. Render Glowing LEDs, Buzzers & Live Display Screen Text over the 3D Hardware!
    postEffects.forEach { it() }
}
