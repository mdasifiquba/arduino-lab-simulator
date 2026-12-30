package com.example.mycompose.simulator.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
}

internal fun cross(a: Vec3, b: Vec3) = Vec3(
    a.y * b.z - a.z * b.y,
    a.z * b.x - a.x * b.z,
    a.x * b.y - a.y * b.x
)

internal fun dot(a: Vec3, b: Vec3) = a.x * b.x + a.y * b.y + a.z * b.z

internal fun normalize(v: Vec3): Vec3 {
    val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z)
    return if (len < 1e-5f) Vec3(0f, 0f, 1f) else Vec3(v.x / len, v.y / len, v.z / len)
}

internal val SUN_DIR = normalize(Vec3(0.45f, -0.58f, 0.72f))

internal fun shadeColor(
    base: Color,
    normal: Vec3,
    ambient: Float = 0.44f,
    diffuseStrength: Float = 0.70f
): Color {
    val n = normalize(normal)
    val nDotL = dot(n, SUN_DIR).coerceAtLeast(0f)
    val rim = dot(n, Vec3(-0.4f, 0.5f, 0.35f)).coerceAtLeast(0f) * 0.14f
    val factor = (ambient + nDotL * diffuseStrength + rim).coerceIn(0.32f, 1.24f)
    return Color(
        red = (base.red * factor).coerceIn(0f, 1f),
        green = (base.green * factor).coerceIn(0f, 1f),
        blue = (base.blue * factor).coerceIn(0f, 1f),
        alpha = base.alpha
    )
}

internal data class ProjPt(val pt: Offset, val depth: Float, val valid: Boolean)

internal fun project3D(
    p: Vec3,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float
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

    val valid = yCam >= 0.25f
    val safeDepth = yCam.coerceAtLeast(0.25f)
    val fov = minOf(w, h) * 1.15f
    val sx = w * 0.50f + (x1 / safeDepth) * fov
    val sy = h * 0.58f - (zCam / safeDepth) * fov
    return ProjPt(Offset(sx, sy), safeDepth, valid)
}

internal data class SceneQuad(
    val pts: List<ProjPt>,
    val avgDepth: Float,
    val fill: Color,
    val stroke: Color? = null,
    val strokeWidth: Float = 1.1f
)

internal fun DrawScope.drawSceneQuad(q: SceneQuad) {
    if (q.pts.size < 3 || q.pts.any { !it.valid }) return
    val path = Path().apply {
        moveTo(q.pts[0].pt.x, q.pts[0].pt.y)
        for (i in 1 until q.pts.size) lineTo(q.pts[i].pt.x, q.pts[i].pt.y)
        close()
    }
    drawPath(path, q.fill)
    if (q.stroke != null) drawPath(path, q.stroke, style = Stroke(q.strokeWidth))
}

internal fun DrawScope.drawLine3D(
    a: Vec3,
    b: Vec3,
    color: Color,
    strokeWidth: Float,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float,
    cap: StrokeCap = StrokeCap.Butt
) {
    val pa = project3D(a, camTarget, w, h, yawDeg, pitchDeg, camDist)
    val pb = project3D(b, camTarget, w, h, yawDeg, pitchDeg, camDist)
    if (pa.valid && pb.valid) {
        drawLine(color, pa.pt, pb.pt, strokeWidth, cap = cap)
    }
}

internal fun addLitQuad(
    out: MutableList<SceneQuad>,
    v0: Vec3,
    v1: Vec3,
    v2: Vec3,
    v3: Vec3,
    baseColor: Color,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float,
    stroke: Color? = null,
    applyLighting: Boolean = true,
    depthBias: Float = 0f
) {
    val p0 = project3D(v0, camTarget, w, h, yawDeg, pitchDeg, camDist)
    val p1 = project3D(v1, camTarget, w, h, yawDeg, pitchDeg, camDist)
    val p2 = project3D(v2, camTarget, w, h, yawDeg, pitchDeg, camDist)
    val p3 = project3D(v3, camTarget, w, h, yawDeg, pitchDeg, camDist)
    if (!p0.valid || !p1.valid || !p2.valid || !p3.valid) return

    val fill = if (applyLighting) {
        val n = cross(v1 - v0, v2 - v0)
        shadeColor(baseColor, n)
    } else {
        baseColor
    }
    val avgD = ((p0.depth + p1.depth + p2.depth + p3.depth) * 0.25f) + depthBias
    out += SceneQuad(listOf(p0, p1, p2, p3), avgD, fill, stroke)
}

internal fun addLitBox(
    out: MutableList<SceneQuad>,
    center: Vec3,
    halfSize: Vec3,
    rotZDeg: Float,
    topColor: Color,
    sideColor: Color,
    frontColor: Color,
    camTarget: Vec3,
    w: Float,
    h: Float,
    yawDeg: Float,
    pitchDeg: Float,
    camDist: Float,
    edgeColor: Color? = Color(0x44FFFFFF),
    applyLighting: Boolean = true,
    depthBias: Float = 0f
) {
    val rad = rotZDeg * (PI / 180.0)
    val ca = cos(rad).toFloat()
    val sa = sin(rad).toFloat()
    fun ltw(lx: Float, ly: Float, lz: Float) = Vec3(
        center.x + lx * ca - ly * sa,
        center.y + lx * sa + ly * ca,
        center.z + lz
    )

    val hx = halfSize.x; val hy = halfSize.y; val hz = halfSize.z
    val b0 = ltw(-hx, -hy, -hz); val b1 = ltw(+hx, -hy, -hz)
    val b2 = ltw(+hx, +hy, -hz); val b3 = ltw(-hx, +hy, -hz)
    val t0 = ltw(-hx, -hy, +hz); val t1 = ltw(+hx, -hy, +hz)
    val t2 = ltw(+hx, +hy, +hz); val t3 = ltw(-hx, +hy, +hz)

    addLitQuad(out, b0, b1, t1, t0, sideColor, camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor, applyLighting, depthBias)
    addLitQuad(out, b1, b2, t2, t1, frontColor, camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor, applyLighting, depthBias)
    addLitQuad(out, b2, b3, t3, t2, sideColor, camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor, applyLighting, depthBias)
    addLitQuad(out, b3, b0, t0, t3, frontColor, camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor, applyLighting, depthBias)
    addLitQuad(out, t0, t1, t2, t3, topColor, camTarget, w, h, yawDeg, pitchDeg, camDist, edgeColor, applyLighting, depthBias)
}
