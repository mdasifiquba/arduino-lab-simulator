package com.example.mycompose.simulator.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.ui.components.ArduinoSyntaxVisualTransformation
import com.example.mycompose.simulator.ui.components.Card3D
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.CodeBg
import com.example.mycompose.simulator.ui.theme.LabBgMid
import com.example.mycompose.simulator.ui.theme.LabCardSocket
import com.example.mycompose.simulator.ui.theme.LabCardTop
import com.example.mycompose.simulator.ui.theme.LabDockBg
import com.example.mycompose.simulator.ui.theme.NeonCyan
import com.example.mycompose.simulator.ui.theme.NeonPurple
import com.example.mycompose.simulator.ui.theme.NeonTeal
import com.example.mycompose.simulator.ui.theme.TextPrimary
import com.example.mycompose.simulator.ui.theme.TextSecondary

enum class CodeSubTab(val label: String) {
    SKETCH("sketch.ino"),
    DIAGRAM("diagram.json"),
    LIBRARIES("Library Manager")
}

private data class BuiltinLibrary(
    val header: String,
    val name: String,
    val description: String,
    val snippet: String
)

private val builtinLibraries = listOf(
    BuiltinLibrary("Servo.h", "Servo", "Control standard RC servo motors (attach, write, read).", "#include <Servo.h>"),
    BuiltinLibrary("Stepper.h", "Stepper", "Drive 28BYJ-48 / unipolar & bipolar stepper motors.", "#include <Stepper.h>"),
    BuiltinLibrary("LiquidCrystal_I2C.h", "LiquidCrystal I2C", "16x2 character LCD over I2C bus (SDA/SCL).", "#include <LiquidCrystal_I2C.h>"),
    BuiltinLibrary("Adafruit_SSD1306.h", "Adafruit SSD1306", "128x64 monochrome OLED graphics & text display.", "#include <Adafruit_SSD1306.h>"),
    BuiltinLibrary("DHT.h", "DHT Sensor Library", "Read temperature & humidity from DHT11 / DHT22.", "#include <DHT.h>"),
    BuiltinLibrary("Wire.h", "Wire (I2C)", "Standard Arduino I2C communication bus.", "#include <Wire.h>")
)

@Composable
fun CodeEditorView(
    sketchCode: String,
    diagramJson: String,
    onSketchChange: (String) -> Unit,
    onApplyDiagramJson: (String) -> String?,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableStateOf(CodeSubTab.SKETCH) }
    var editedJson by remember(diagramJson) { mutableStateOf(diagramJson) }
    var jsonStatus by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isPy = com.example.mycompose.simulator.engine.MicroPythonRuntime.isMicroPython(sketchCode)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CodeBg)
    ) {
        TabRow(
            selectedTabIndex = subTab.ordinal,
            containerColor = LabDockBg,
            contentColor = NeonCyan,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[subTab.ordinal]),
                    color = NeonCyan,
                    height = 2.5.dp
                )
            }
        ) {
            CodeSubTab.entries.forEach { t ->
                Tab(
                    selected = subTab == t,
                    onClick = { subTab = t },
                    text = {
                        Text(
                            text = t.label,
                            fontSize = 12.sp,
                            fontWeight = if (subTab == t) FontWeight.Bold else FontWeight.Medium,
                            color = if (subTab == t) NeonCyan else TextSecondary
                        )
                    }
                )
            }
        }

        when (subTab) {
            CodeSubTab.SKETCH -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LabBgMid)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val snippets = if (isPy) {
                        listOf(
                            "Py" to "# MicroPython Mode\n",
                            "Pin()" to "led = Pin(2, Pin.OUT)\n",
                            "PWM()" to "pwm = PWM(Pin(5), freq=1000)\n",
                            "ADC()" to "adc = ADC(Pin(36))\n",
                            "sleep()" to "time.sleep(0.5)\n"
                        )
                    } else {
                        listOf(
                            "pinMode()" to "pinMode(8, OUTPUT);\n",
                            "digitalWrite()" to "digitalWrite(8, HIGH);\n",
                            "analogRead()" to "analogRead(A0)",
                            "delay()" to "delay(500);\n",
                            "Serial.println()" to "Serial.println();\n"
                        )
                    }
                    snippets.forEach { (label, snippet) ->
                        Surface(
                            onClick = { onSketchChange(sketchCode + "\n" + snippet) },
                            shape = RoundedCornerShape(8.dp),
                            color = LabCardTop,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = NeonTeal,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = CardBorder)

                val vScroll = rememberScrollState()
                val hScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(vScroll)
                        .padding(10.dp)
                ) {
                    val lineCount = sketchCode.lines().size.coerceAtLeast(1)
                    Column(modifier = Modifier.width(30.dp)) {
                        for (i in 1..lineCount) {
                            Text(
                                text = "$i",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = TextSecondary
                            )
                        }
                    }
                    BasicTextField(
                        value = sketchCode,
                        onValueChange = onSketchChange,
                        cursorBrush = SolidColor(NeonCyan),
                        visualTransformation = remember { ArduinoSyntaxVisualTransformation() },
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(hScroll)
                    )
                }
            }

            CodeSubTab.DIAGRAM -> {
                Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val err = onApplyDiagramJson(editedJson)
                                jsonStatus = err ?: "Circuit updated from diagram.json"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ArduinoTeal),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Apply JSON", fontSize = 12.sp, color = Color.White)
                        }
                        Surface(
                            onClick = {
                                clipboard.setText(AnnotatedString(editedJson))
                                jsonStatus = "Copied diagram.json"
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = LabCardTop,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Copy", fontSize = 12.sp, color = NeonCyan, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                        Surface(
                            onClick = {
                                val bundle = "// === sketch ===\n$sketchCode\n\n// === diagram.json ===\n$editedJson"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Arduino Lab Project")
                                    putExtra(Intent.EXTRA_TEXT, bundle)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Project"))
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = LabCardTop,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Share", fontSize = 12.sp, color = NeonTeal, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                        jsonStatus?.let {
                            Text(
                                text = it,
                                fontSize = 11.sp,
                                color = if (it.startsWith("Error")) Color(0xFFF87171) else NeonTeal
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = LabCardSocket,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            BasicTextField(
                                value = editedJson,
                                onValueChange = { editedJson = it },
                                cursorBrush = SolidColor(NeonCyan),
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = TextPrimary
                                ),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            CodeSubTab.LIBRARIES -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Built-in Offline Libraries (Pre-installed)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                    items(builtinLibraries, key = { it.header }) { lib ->
                        Card3D(
                            accentColor = NeonPurple,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lib.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                    Text(lib.header, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = NeonTeal)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(lib.description, fontSize = 12.sp, color = TextSecondary)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    onClick = {
                                        if (!sketchCode.contains(lib.snippet)) {
                                            onSketchChange("${lib.snippet}\n$sketchCode")
                                        }
                                        subTab = CodeSubTab.SKETCH
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = ArduinoTeal.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, NeonTeal)
                                ) {
                                    Text(
                                        text = "Include",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
