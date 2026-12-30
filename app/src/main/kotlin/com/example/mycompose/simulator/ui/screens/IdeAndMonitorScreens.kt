package com.example.mycompose.simulator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.data.SavedCustomProject
import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.DiagramJsonCodec
import com.example.mycompose.simulator.model.WireConnection
import com.example.mycompose.simulator.ui.components.AppIcon
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.components.ComponentThumbnail
import com.example.mycompose.simulator.ui.theme.ActionBlue
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.CodeBg
import com.example.mycompose.simulator.ui.theme.SurfaceLight
import com.example.mycompose.simulator.ui.theme.TextPrimary
import com.example.mycompose.simulator.ui.theme.TextSecondary

@Composable
fun IdeScratchpadScreen(
    scratchSketch: String,
    scratchDiagram: CircuitDiagram,
    savedProjects: List<SavedCustomProject>,
    onSketchChange: (String) -> Unit,
    onSelectBoardTemplate: (ComponentType) -> Unit,
    onSaveProject: (String) -> Unit,
    onLoadProject: (SavedCustomProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onLaunchSimulator: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var showLoadDialog by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Offline Arduino & ESP32 IDE",
                color = ArduinoTeal,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onLaunchSimulator,
                colors = ButtonDefaults.buttonColors(containerColor = ActionBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                AppIcon(AppIconType.PLAY, tint = Color.White, size = 16.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simulate", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Multiple Board Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF1F5F9))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                ComponentType.ARDUINO_UNO to "Uno",
                ComponentType.ARDUINO_NANO to "Nano",
                ComponentType.ARDUINO_MEGA to "Mega 2560",
                ComponentType.ESP32_DEVKIT to "ESP32",
                ComponentType.ESP32_CAM to "ESP32-CAM",
                ComponentType.RASPBERRY_PI_PICO to "Pi Pico",
                ComponentType.RASPBERRY_PI_4 to "Raspberry Pi 4"
            ).forEach { (boardType, label) ->
                OutlinedButton(
                    onClick = { onSelectBoardTemplate(boardType) },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("New $label", fontSize = 12.sp, color = ArduinoTeal)
                }
            }
            OutlinedButton(
                onClick = { showSaveDialog = true },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Project", fontSize = 12.sp, color = Color(0xFF1565C0))
            }
            OutlinedButton(
                onClick = {
                    onSelectBoardTemplate(ComponentType.ESP32_DEVKIT)
                    onSketchChange(
                        """
                        from machine import Pin, PWM
                        import time

                        led = Pin(2, Pin.OUT)
                        pwm = PWM(Pin(5), freq=1000)
                        duty = 0

                        while True:
                            led.toggle()
                            pwm.duty(duty)
                            duty = (duty + 128) % 1024
                            print(f"ESP32 MicroPython PWM duty={duty}")
                            time.sleep(0.35)
                        """.trimIndent()
                    )
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("New MicroPython", fontSize = 12.sp, color = Color(0xFF00695C))
            }
            OutlinedButton(
                onClick = { showLoadDialog = true },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Saved (${savedProjects.size})", fontSize = 12.sp, color = Color(0xFF7B1FA2))
            }
        }

        CodeEditorView(
            sketchCode = scratchSketch,
            diagramJson = DiagramJsonCodec.encode(scratchDiagram),
            onSketchChange = onSketchChange,
            onApplyDiagramJson = { null },
            modifier = Modifier.weight(1f)
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Project", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    placeholder = { Text("Project name (e.g. Air Leak Alarm)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveProject(projectName)
                    projectName = ""
                    showSaveDialog = false
                }) { Text("Save", color = ArduinoTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLoadDialog) {
        AlertDialog(
            onDismissRequest = { showLoadDialog = false },
            title = { Text("Saved Projects", fontWeight = FontWeight.Bold) },
            text = {
                if (savedProjects.isEmpty()) {
                    Text("No saved projects yet. Tap 'Save Project' to save your sketch & circuit.", color = TextSecondary)
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(savedProjects, key = { it.id }) { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLoadProject(proj)
                                        showLoadDialog = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(proj.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                TextButton(onClick = { onDeleteProject(proj.id) }) {
                                    Text("Delete", color = Color(0xFFD32F2F), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoadDialog = false }) { Text("Close", color = ArduinoTeal) }
            }
        )
    }
}

@Composable
fun ComponentsCatalogScreen(
    onAddToSandbox: (ComponentType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "All Components (${ComponentType.entries.size})",
                color = ArduinoTeal,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(ComponentType.entries, key = { it.name }) { type ->
                val dummy = CircuitComponent("ref", type, 0f, 0f)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CodeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            ComponentThumbnail(type = type, size = 50.dp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = type.displayName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = type.description,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Pins: ${dummy.getPins().joinToString(", ") { it.label }.take(48)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = ArduinoTeal
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        OutlinedButton(
                            onClick = { onAddToSandbox(type) },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Try", fontSize = 12.sp, color = ArduinoTeal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedProjectsScreen(
    savedProjects: List<SavedCustomProject>,
    onCreateProject: (String, String) -> Unit,
    onSimulateProject: (SavedCustomProject) -> Unit,
    onOpenInIde: (SavedCustomProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newProjName by remember { mutableStateOf("") }
    var selectedKitId by remember { mutableStateOf("esp32_smart_car") }

    val starterKits = remember {
        listOf(
            "esp32_smart_car" to "ESP32 4-Sonar 3D Car",
            "proj_rc_car" to "Arduino L298N RC Car",
            "proj_line_car" to "2WD Dual-TT Motor Car",
            "proj_quad_drone" to "Quadcopter Drone (Arduino)",
            "esp32_drone_micropython" to "ESP32 MicroPython Drone",
            "esp32_helicopter" to "ESP32 3D Helicopter",
            "proj_air_control" to "Air Pressure + Color TFT",
            "blank_esp32" to "Blank ESP32 DevKit",
            "blank_uno" to "Blank Arduino Uno"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Project Profile (${savedProjects.size})",
                    color = ArduinoTeal,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "2D Circuit -> Play -> 3D Test Arena",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ActionBlue),
                shape = RoundedCornerShape(10.dp)
            ) {
                AppIcon(AppIconType.ADD, tint = Color.White, size = 15.dp)
                Spacer(modifier = Modifier.width(5.dp))
                Text("Create Project", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (savedProjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved projects yet.\nProjects built via AI / MCP or saved from IDE automatically appear here for one-tap access.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(savedProjects, key = { it.id }) { proj ->
                    val decoded = remember(proj.diagramJson) { DiagramJsonCodec.decode(proj.diagramJson) }
                    val previewType = decoded.parts.firstOrNull()?.type ?: ComponentType.ARDUINO_UNO
                    val isAiBuilt = proj.id.startsWith("mcp_")
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSimulateProject(proj) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CodeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ComponentThumbnail(type = previewType, size = 46.dp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = proj.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isAiBuilt) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "AI / MCP",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ArduinoTeal,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFFE0F2F1))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${decoded.parts.size} components • ${decoded.wires.size} wires",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = decoded.parts.joinToString(", ") { it.type.displayName }.take(64),
                                        fontSize = 11.sp,
                                        color = ArduinoTeal
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onSimulateProject(proj) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ActionBlue),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppIcon(AppIconType.PLAY, tint = Color.White, size = 15.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open & Run", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onOpenInIde(proj) },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("IDE", fontSize = 12.sp, color = ArduinoTeal)
                                }
                                TextButton(onClick = { onDeleteProject(proj.id) }) {
                                    Text("Delete", fontSize = 12.sp, color = Color(0xFFD32F2F))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create New Project", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newProjName,
                        onValueChange = { newProjName = it },
                        placeholder = { Text("Project Name (e.g. My 3D Car)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Select Starter Chassis / Template:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    LazyColumn(modifier = Modifier.height(210.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(starterKits, key = { it.first }) { (kitId, label) ->
                            val selected = selectedKitId == kitId
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) Color(0xFFE0F2F1) else Color(0xFFF8FAFC)
                                ),
                                border = BorderStroke(1.dp, if (selected) ArduinoTeal else CardBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedKitId = kitId }
                            ) {
                                Text(
                                    text = if (selected) "✓ $label" else label,
                                    color = if (selected) ArduinoTeal else TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val chosenLabel = starterKits.firstOrNull { it.first == selectedKitId }?.second ?: "Custom Project"
                    onCreateProject(newProjName.ifBlank { chosenLabel }, selectedKitId)
                    newProjName = ""
                    showCreateDialog = false
                }) {
                    Text("Create & Open", color = ArduinoTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

fun templateForBoard(boardType: ComponentType): Pair<String, CircuitDiagram> = when (boardType) {
    ComponentType.ESP32_DEVKIT -> Pair(
        """
        void setup() {
          pinMode(2, OUTPUT);
          Serial.begin(115200);
          Serial.println("ESP32 DevKit V1 Ready!");
        }
        void loop() {
          digitalWrite(2, HIGH);
          Serial.println("ESP32 GPIO 2 HIGH");
          delay(500);
          digitalWrite(2, LOW);
          delay(500);
        }
        """.trimIndent(),
        CircuitDiagram(parts = listOf(CircuitComponent("esp32", ComponentType.ESP32_DEVKIT, 110f, 100f)))
    )
    ComponentType.ESP32_CAM -> Pair(
        """
        #define FLASH_LED 4
        void setup() {
          pinMode(FLASH_LED, OUTPUT);
          Serial.begin(115200);
          Serial.println("ESP32-CAM OV2640 Initialized (640x480)");
        }
        void loop() {
          digitalWrite(FLASH_LED, HIGH);
          Serial.println("Capturing frame with flash...");
          delay(600);
          digitalWrite(FLASH_LED, LOW);
          delay(1200);
        }
        """.trimIndent(),
        CircuitDiagram(parts = listOf(CircuitComponent("cam", ComponentType.ESP32_CAM, 120f, 100f)))
    )
    ComponentType.ARDUINO_NANO -> Pair(
        """
        void setup() {
          pinMode(13, OUTPUT);
          Serial.begin(9600);
          Serial.println("Arduino Nano Ready!");
        }
        void loop() {
          digitalWrite(13, HIGH);
          delay(400);
          digitalWrite(13, LOW);
          delay(400);
        }
        """.trimIndent(),
        CircuitDiagram(parts = listOf(CircuitComponent("nano", ComponentType.ARDUINO_NANO, 100f, 140f)))
    )
    ComponentType.ARDUINO_MEGA -> Pair(
        """
        void setup() {
          pinMode(13, OUTPUT);
          Serial.begin(9600);
          Serial.println("Arduino Mega 2560 Ready!");
        }
        void loop() {
          digitalWrite(13, HIGH);
          delay(500);
          digitalWrite(13, LOW);
          delay(500);
        }
        """.trimIndent(),
        CircuitDiagram(parts = listOf(CircuitComponent("mega", ComponentType.ARDUINO_MEGA, 60f, 130f)))
    )
    ComponentType.RASPBERRY_PI_PICO -> Pair(
        """
        void setup() {
          pinMode(LED_BUILTIN, OUTPUT);
          Serial.begin(115200);
          Serial.println("Raspberry Pi Pico RP2040 Ready!");
        }
        void loop() {
          digitalWrite(LED_BUILTIN, HIGH);
          Serial.println("Pico GP25 -> ON");
          delay(500);
          digitalWrite(LED_BUILTIN, LOW);
          delay(500);
        }
        """.trimIndent(),
        CircuitDiagram(parts = listOf(CircuitComponent("pico", ComponentType.RASPBERRY_PI_PICO, 120f, 95f)))
    )
    ComponentType.RASPBERRY_PI_4 -> Pair(
        """
        void setup() {
          pinMode(17, OUTPUT);
          Serial.begin(115200);
          Serial.println("Raspberry Pi 4 GPIO Ready!");
        }
        void loop() {
          digitalWrite(17, HIGH);
          Serial.println("Pi4 GP17 -> HIGH");
          delay(500);
          digitalWrite(17, LOW);
          delay(500);
        }
        """.trimIndent(),
        CircuitDiagram(parts = listOf(CircuitComponent("pi4", ComponentType.RASPBERRY_PI_4, 60f, 110f)))
    )
    else -> defaultUnoScratch()
}

fun defaultUnoScratch(): Pair<String, CircuitDiagram> = Pair(
    """
    void setup() {
      pinMode(13, OUTPUT);
      pinMode(8, OUTPUT);
      Serial.begin(9600);
      Serial.println("Custom Arduino Uno Sandbox Ready!");
    }

    void loop() {
      digitalWrite(8, HIGH);
      digitalWrite(13, HIGH);
      Serial.println("LED HIGH");
      delay(500);
      digitalWrite(8, LOW);
      digitalWrite(13, LOW);
      Serial.println("LED LOW");
      delay(500);
    }
    """.trimIndent(),
    CircuitDiagram(
        parts = listOf(
            CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 160f),
            CircuitComponent("led1", ComponentType.LED, 155f, 48f, attrs = mapOf("color" to "red"))
        ),
        wires = listOf(
            WireConnection("w1", "uno", "8", "led1", "A", "green"),
            WireConnection("w2", "led1", "C", "uno", "GND.1", "black")
        )
    )
)
