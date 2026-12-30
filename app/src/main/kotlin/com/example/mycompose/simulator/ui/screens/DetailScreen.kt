package com.example.mycompose.simulator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.ComponentOutputState
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ContentCategory
import com.example.mycompose.simulator.model.ContentItem
import com.example.mycompose.simulator.ui.components.AppIcon
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.components.ArduinoSyntaxHighlighter
import com.example.mycompose.simulator.ui.components.drawHardwareComponent
import com.example.mycompose.simulator.ui.theme.ActionBlue
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.ArduinoTealLight
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.CodeBg
import com.example.mycompose.simulator.ui.theme.SurfaceLight
import com.example.mycompose.simulator.ui.theme.TextPrimary
import com.example.mycompose.simulator.ui.theme.TextSecondary

@Composable
fun DetailScreen(
    item: ContentItem,
    isCompleted: Boolean,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleCompleted: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRunSimulation: () -> Unit,
    onOpenInIde: () -> Unit
) {
    val scroll = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    var copiedBanner by remember { mutableStateOf(false) }
    var showBuildGuide by remember { mutableStateOf(false) }
    val checkedMaterials = remember(item.id) { mutableStateMapOf<Int, Boolean>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceLight)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                AppIcon(AppIconType.BACK, tint = TextPrimary)
            }
            Text(
                text = when (item.category) {
                    ContentCategory.LESSON -> "Lesson Details"
                    ContentCategory.PROJECT -> "Project Details"
                    ContentCategory.ESP32 -> "Project Details"
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleFavorite) {
                AppIcon(
                    type = if (isFavorite) AppIconType.HEART_FILLED else AppIconType.HEART_OUTLINE,
                    tint = if (isFavorite) Color(0xFFE53935) else TextSecondary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${item.numberLabel} — ${item.title}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            // Mark as completed / Favorite pill
            Surface(
                onClick = onToggleCompleted,
                shape = RoundedCornerShape(24.dp),
                color = if (isCompleted) ArduinoTealLight else Color.White,
                border = BorderStroke(1.dp, if (isCompleted) ArduinoTeal else CardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(
                        AppIconType.CHECK_CIRCLE,
                        tint = if (isCompleted) ArduinoTeal else TextSecondary,
                        size = 18.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCompleted) "Completed" else "Mark as completed",
                        color = if (isCompleted) ArduinoTeal else TextPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }

            // Overview card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, ArduinoTeal.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.overview,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Materials checklist
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (item.category == ContentCategory.LESSON) "Necessary Materials" else "Bill of Materials",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    item.materials.forEachIndexed { idx, mat ->
                        val checked = checkedMaterials[idx] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { checkedMaterials[idx] = !checked }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { checkedMaterials[idx] = it }
                            )
                            Text(text = mat, fontSize = 14.sp, color = TextPrimary)
                        }
                    }
                }
            }

            // Circuit Preview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    DiagramPreviewCanvas(
                        diagram = item.diagram,
                        highlightedWireIds = emptySet(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = item.wiringNotes,
                        fontSize = 13.sp,
                        color = ArduinoTeal,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Interactive Build Guide Button
            OutlinedButton(
                onClick = { showBuildGuide = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, ActionBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                AppIcon(AppIconType.WRENCH, tint = ActionBlue, size = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "INTERACTIVE BUILD GUIDE",
                    color = ActionBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            // Run Simulation Primary CTA Button
            Button(
                onClick = onRunSimulation,
                colors = ButtonDefaults.buttonColors(containerColor = ActionBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                AppIcon(AppIconType.PLAY, tint = Color.White, size = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RUN SIMULATION",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            // Working Principle
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, ArduinoTeal.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Detailed Explanation & Working Principle",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.workingPrinciple,
                        fontSize = 14.sp,
                        color = TextSecondary,
                        lineHeight = 20.sp
                    )
                }
            }

            // Code Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "sketch.ino",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (copiedBanner) {
                            Text("Copied!", color = ArduinoTeal, fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(item.sketchCode))
                            copiedBanner = true
                        }) {
                            AppIcon(AppIconType.COPY, tint = ArduinoTeal, size = 18.dp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CodeBg)
                            .padding(10.dp)
                    ) {
                        val lines = item.sketchCode.lines()
                        Column {
                            lines.forEachIndexed { idx, line ->
                                Row {
                                    Text(
                                        text = "${idx + 1}".padStart(2, ' '),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        modifier = Modifier.width(26.dp)
                                    )
                                    Text(
                                        text = ArduinoSyntaxHighlighter.highlight(line),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenInIde,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppIcon(AppIconType.CODE, tint = ArduinoTeal, size = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OPEN IN IDE SCRATCHPAD", color = ArduinoTeal, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showBuildGuide && item.buildSteps.isNotEmpty()) {
        var stepIdx by remember { mutableIntStateOf(0) }
        val step = item.buildSteps[stepIdx.coerceIn(0, item.buildSteps.lastIndex)]
        AlertDialog(
            onDismissRequest = { showBuildGuide = false },
            title = {
                Text("Step ${step.stepNumber} of ${item.buildSteps.size}: ${step.title}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DiagramPreviewCanvas(
                        diagram = item.diagram,
                        highlightedWireIds = step.highlightedWireIds.toSet(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(text = step.instruction, fontSize = 14.sp, color = TextPrimary)
                }
            },
            confirmButton = {
                if (stepIdx < item.buildSteps.lastIndex) {
                    TextButton(onClick = { stepIdx++ }) {
                        Text("Next Step", color = ActionBlue, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = {
                        showBuildGuide = false
                        onRunSimulation()
                    }) {
                        Text("Run Simulation", color = ActionBlue, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (stepIdx > 0) {
                    TextButton(onClick = { stepIdx-- }) { Text("Previous") }
                } else {
                    TextButton(onClick = { showBuildGuide = false }) { Text("Close") }
                }
            }
        )
    }
}

@Composable
fun DiagramPreviewCanvas(
    diagram: CircuitDiagram,
    highlightedWireIds: Set<String>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(Color(0xFFF3F6F9))) {
        // Subtle breadboard/grid dots
        val step = 20f
        var gx = 0f
        while (gx < size.width) {
            var gy = 0f
            while (gy < size.height) {
                drawCircle(Color(0xFFD0D7DE), 1.2f, Offset(gx, gy))
                gy += step
            }
            gx += step
        }

        if (diagram.parts.isEmpty()) return@Canvas
        val minX = diagram.parts.minOf { it.x } - 20f
        val minY = diagram.parts.minOf { it.y } - 20f
        val maxX = diagram.parts.maxOf { it.x + it.type.defaultWidth } + 20f
        val maxY = diagram.parts.maxOf { it.y + it.type.defaultHeight } + 20f
        val contentW = (maxX - minX).coerceAtLeast(100f)
        val contentH = (maxY - minY).coerceAtLeast(100f)
        val s = minOf(size.width / contentW, size.height / contentH) * 0.92f
        val dx = (size.width - contentW * s) / 2f - minX * s
        val dy = (size.height - contentH * s) / 2f - minY * s

        translate(dx, dy) {
            scale(s, s, Offset.Zero) {
                for (part in diagram.parts) {
                    translate(part.x, part.y) {
                        drawHardwareComponent(
                            component = part,
                            output = ComponentOutputState(),
                            input = ComponentInputState(),
                            builtinLed = true,
                            isSelected = false,
                            showPins = true
                        )
                    }
                }
                val partMap = diagram.parts.associateBy { it.id }
                diagram.wires.forEachIndexed { idx, w ->
                    val p1 = partMap[w.fromPartId]?.pinWorldPos(w.fromPin) ?: return@forEachIndexed
                    val p2 = partMap[w.toPartId]?.pinWorldPos(w.toPin) ?: return@forEachIndexed
                    val color = wireColorFromName(w.colorName)
                    val isHighlighted = w.id in highlightedWireIds
                    val path = buildOrthogonalWirePath(p1.first, p1.second, p2.first, p2.second, idx)
                    if (isHighlighted) {
                        drawPath(path, Color(0xFFFFD54F), style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    drawPath(
                        path,
                        color.copy(alpha = if (highlightedWireIds.isEmpty() || isHighlighted) 1f else 0.35f),
                        style = Stroke(width = if (isHighlighted) 3.8f else 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

fun buildOrthogonalWirePath(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    wireIndex: Int = 0
): Path {
    val laneOffset = ((wireIndex % 5) - 2) * 5f
    return Path().apply {
        moveTo(x1, y1)
        val dx = kotlin.math.abs(x2 - x1)
        val dy = kotlin.math.abs(y2 - y1)
        if (dx < 3f || dy < 3f) {
            lineTo(x2, y2)
        } else if (dy >= dx * 0.4f) {
            val midY = (y1 + y2) / 2f + laneOffset
            lineTo(x1, midY)
            lineTo(x2, midY)
            lineTo(x2, y2)
        } else {
            val midX = (x1 + x2) / 2f + laneOffset
            lineTo(midX, y1)
            lineTo(midX, y2)
            lineTo(x2, y2)
        }
    }
}

fun wireColorFromName(name: String): Color = when (name.lowercase()) {
    "red" -> Color(0xFFE53935)
    "black" -> Color(0xFF212121)
    "blue" -> Color(0xFF1E88E5)
    "yellow" -> Color(0xFFFBC02D)
    "orange" -> Color(0xFFFB8C00)
    "purple" -> Color(0xFF8E24AA)
    "brown" -> Color(0xFF6D4C41)
    else -> Color(0xFF43A047)
}
