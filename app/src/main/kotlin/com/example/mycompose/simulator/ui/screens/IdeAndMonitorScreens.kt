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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.components.Card3D
import com.example.mycompose.simulator.ui.components.ComponentThumbnail
import com.example.mycompose.simulator.ui.components.Lab3DBackground
import com.example.mycompose.simulator.ui.components.Pedestal3D
import com.example.mycompose.simulator.ui.components.PillButton3D
import com.example.mycompose.simulator.ui.components.TopHeader3D
import com.example.mycompose.simulator.ui.theme.ActionBlue
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.ArduinoTealLight
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.LabCardSocket
import com.example.mycompose.simulator.ui.theme.LabCardTop
import com.example.mycompose.simulator.ui.theme.LabDockBg
import com.example.mycompose.simulator.ui.theme.NeonCyan
import com.example.mycompose.simulator.ui.theme.NeonPurple
import com.example.mycompose.simulator.ui.theme.NeonTeal
import com.example.mycompose.simulator.ui.theme.SimPlayGreen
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

    Lab3DBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopHeader3D(
                title = "Studio IDE",
                subtitle = "C++ / Arduino & MicroPython Compiler",
                accentColor = NeonCyan,
                trailing = {
                    PillButton3D(
                        text = "Simulate",
                        accentColor = SimPlayGreen,
                        onClick = onLaunchSimulator,
                        iconType = AppIconType.PLAY,
                        modifier = Modifier.width(126.dp)
                    )
                }
            )

            // 3D Board Template Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LabDockBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                    Surface(
                        onClick = { onSelectBoardTemplate(boardType) },
                        shape = RoundedCornerShape(10.dp),
                        color = LabCardTop,
                        border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "New $label",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NeonTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    onClick = { showSaveDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = ActionBlue.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "Save Project",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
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
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF064E3B),
                    border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "New MicroPython",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    onClick = { showLoadDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = NeonPurple.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "Saved (${savedProjects.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE9D5FF),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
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
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = LabCardTop,
            title = { Text("Save Custom Project", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    placeholder = { Text("Project name (e.g. Air Leak Alarm)", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CardBorder
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveProject(projectName)
                    projectName = ""
                    showSaveDialog = false
                }) { Text("Save", color = NeonTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showLoadDialog) {
        AlertDialog(
            onDismissRequest = { showLoadDialog = false },
            containerColor = LabCardTop,
            title = { Text("Saved Projects", fontWeight = FontWeight.Bold, color = TextPrimary) },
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
                                Text(proj.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, color = TextPrimary)
                                TextButton(onClick = { onDeleteProject(proj.id) }) {
                                    Text("Delete", color = Color(0xFFF87171), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoadDialog = false }) { Text("Close", color = NeonTeal) }
            }
        )
    }
}

@Composable
fun ComponentsCatalogScreen(
    onAddToSandbox: (ComponentType) -> Unit,
    modifier: Modifier = Modifier
) {
    Lab3DBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopHeader3D(
                title = "Component Vault (${ComponentType.entries.size})",
                subtitle = "Boards • Sensors • Actuators • 3D Vehicles",
                accentColor = NeonTeal
            )

            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(ComponentType.entries, key = { it.name }) { type ->
                    val dummy = CircuitComponent("ref", type, 0f, 0f)
                    Card3D(
                        accentColor = NeonCyan,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Pedestal3D(size = 64.dp, accentColor = NeonCyan) {
                                ComponentThumbnail(type = type, size = 52.dp)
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
                                Spacer(modifier = Modifier.height(5.dp))
                                Surface(
                                    color = LabCardSocket,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.8.dp, CardBorder)
                                ) {
                                    Text(
                                        text = "Pins: ${dummy.getPins().joinToString(", ") { it.label }.take(44)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = NeonTeal,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = { onAddToSandbox(type) },
                                shape = RoundedCornerShape(10.dp),
                                color = ArduinoTeal.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonTeal)
                            ) {
                                Text(
                                    text = "Try",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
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

    Lab3DBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopHeader3D(
                title = "Project Profile (${savedProjects.size})",
                subtitle = "2D Circuit → Play → 3D Test Arena",
                accentColor = NeonPurple,
                trailing = {
                    PillButton3D(
                        text = "New Project",
                        accentColor = ActionBlue,
                        onClick = { showCreateDialog = true },
                        iconType = AppIconType.ADD,
                        modifier = Modifier.width(134.dp)
                    )
                }
            )

            if (savedProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card3D(accentColor = NeonCyan) {
                        Text(
                            text = "No saved projects yet.\nProjects built via AI / MCP or saved from IDE automatically appear here for one-tap access.",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(savedProjects, key = { it.id }) { proj ->
                        val decoded = remember(proj.diagramJson) { DiagramJsonCodec.decode(proj.diagramJson) }
                        val previewType = decoded.parts.firstOrNull()?.type ?: ComponentType.ARDUINO_UNO
                        val isAiBuilt = proj.id.startsWith("mcp_")
                        val accent = if (isAiBuilt) NeonTeal else NeonCyan
                        Card3D(
                            accentColor = accent,
                            onClick = { onSimulateProject(proj) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Pedestal3D(size = 58.dp, accentColor = accent) {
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
                                                    color = NeonTeal,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(ArduinoTealLight)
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
                                            color = NeonCyan
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PillButton3D(
                                        text = "Open & Run",
                                        accentColor = SimPlayGreen,
                                        onClick = { onSimulateProject(proj) },
                                        iconType = AppIconType.PLAY,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = { onOpenInIde(proj) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = LabCardSocket,
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "IDE",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonCyan,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                    TextButton(onClick = { onDeleteProject(proj.id) }) {
                                        Text("Delete", fontSize = 12.sp, color = Color(0xFFF87171))
                                    }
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
            containerColor = LabCardTop,
            title = { Text("Create New Project", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newProjName,
                        onValueChange = { newProjName = it },
                        placeholder = { Text("Project Name (e.g. My 3D Car)", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Select Starter Chassis / Template:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    LazyColumn(modifier = Modifier.height(210.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(starterKits, key = { it.first }) { (kitId, label) ->
                            val selected = selectedKitId == kitId
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) ArduinoTealLight else LabCardSocket
                                ),
                                border = BorderStroke(1.dp, if (selected) NeonTeal else CardBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedKitId = kitId }
                            ) {
                                Text(
                                    text = if (selected) "✓ $label" else label,
                                    color = if (selected) NeonTeal else TextPrimary,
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
                    Text("Create & Open", color = NeonTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = TextSecondary) }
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
