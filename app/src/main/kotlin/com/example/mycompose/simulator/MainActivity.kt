package com.example.mycompose.simulator

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.data.CurriculumRepository
import com.example.mycompose.simulator.data.UserProgressStore
import com.example.mycompose.simulator.engine.SimulationSnapshot
import com.example.mycompose.simulator.mcp.SimulatorBridgeHooks
import com.example.mycompose.simulator.mcp.SimulatorBridgeServer
import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.ContentItem
import com.example.mycompose.simulator.model.DiagramJsonCodec
import com.example.mycompose.simulator.ui.components.AppIcon
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.screens.ComponentsCatalogScreen
import com.example.mycompose.simulator.ui.screens.ContentsScreen
import com.example.mycompose.simulator.ui.screens.DetailScreen
import com.example.mycompose.simulator.ui.screens.IdeScratchpadScreen
import com.example.mycompose.simulator.ui.screens.SavedProjectsScreen
import com.example.mycompose.simulator.ui.screens.SimulatorScreen
import com.example.mycompose.simulator.ui.screens.SplashScreen
import com.example.mycompose.simulator.ui.screens.defaultUnoScratch
import com.example.mycompose.simulator.ui.screens.templateForBoard
import com.example.mycompose.simulator.ui.theme.ComposeEmptyActivityTheme
import com.example.mycompose.simulator.ui.theme.LocalLabPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SimulatorBridgeServer.start()
        val store = UserProgressStore(applicationContext)
        setContent {
            var darkUi by remember { mutableStateOf(store.isDarkUi()) }
            ComposeEmptyActivityTheme(darkTheme = darkUi) {
                ArduinoLabApp(
                    store = store,
                    darkUi = darkUi,
                    onUpdateDarkUi = {
                        darkUi = it
                        store.setDarkUi(it)
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        SimulatorBridgeServer.stop()
        super.onDestroy()
    }
}

private enum class BottomNavDest(val label: String, val icon: AppIconType) {
    CONTENTS("Contents", AppIconType.CONTENTS),
    IDE("IDE", AppIconType.CODE),
    SAVED("Profile", AppIconType.BOOKMARK),
    PARTS("Components", AppIconType.CHIP)
}

private sealed interface AppRoute {
    data object Splash : AppRoute
    data object Home : AppRoute
    data class Detail(val item: ContentItem) : AppRoute
    data class Simulator(
        val title: String,
        val diagram: CircuitDiagram,
        val sketch: String,
        val returnTo: AppRoute,
        val fromSandbox: Boolean = false,
        val autoSaveId: String? = null
    ) : AppRoute
}

@Composable
private fun ArduinoLabApp(
    store: UserProgressStore,
    darkUi: Boolean,
    onUpdateDarkUi: (Boolean) -> Unit
) {
    val p = LocalLabPalette.current
    var route by remember { mutableStateOf<AppRoute>(AppRoute.Splash) }
    var bottomTab by remember { mutableStateOf(BottomNavDest.CONTENTS) }
    var lastBackPressMs by remember { mutableStateOf(0L) }
    val ctx = LocalContext.current

    var completedIds by remember { mutableStateOf(store.getCompletedIds()) }
    var favoriteIds by remember { mutableStateOf(store.getFavoriteIds()) }
    var ownedParts by remember { mutableStateOf(store.getOwnedParts()) }
    var simSpeed by remember { mutableFloatStateOf(store.getSimSpeed()) }
    var darkCanvas by remember { mutableStateOf(store.isDarkCanvas()) }
    var soundEnabled by remember { mutableStateOf(store.isSoundEnabled()) }
    var savedProjects by remember {
        val starters = listOfNotNull(
            CurriculumRepository.findById("esp32_smart_car"),
            CurriculumRepository.findById("proj_rc_car"),
            CurriculumRepository.findById("proj_line_car"),
            CurriculumRepository.findById("esp32_helicopter"),
            CurriculumRepository.findById("proj_quad_drone"),
            CurriculumRepository.findById("esp32_drone_micropython"),
            CurriculumRepository.findById("proj_air_control")
        )
        mutableStateOf(store.seedProfileProjectsIfNeeded(starters))
    }

    val defaultUno = remember { defaultUnoScratch() }
    var sandboxSketch by remember { mutableStateOf(defaultUno.first) }
    var sandboxDiagram by remember { mutableStateOf(defaultUno.second) }
    var bridgeSession by remember { mutableStateOf(0) }

    fun buildAutoProjectName(baseTitle: String, diagram: CircuitDiagram): String {
        if (!baseTitle.startsWith("MCP Simulation") && !baseTitle.startsWith("IDE Simulation")) {
            return baseTitle
        }
        val names = diagram.parts.map { it.type.displayName }.distinct()
        return if (names.isEmpty()) baseTitle else names.take(3).joinToString(" + ")
    }

    fun openByBridge(itemId: String?, boardName: String?): Boolean {
        if (!itemId.isNullOrBlank()) {
            val item = CurriculumRepository.findById(itemId) ?: return false
            bridgeSession++
            val saveId = "mcp_${item.id}"
            savedProjects = store.upsertCustomProject(saveId, item.title, item.sketchCode, item.diagram)
            route = AppRoute.Simulator(
                title = item.title,
                diagram = item.diagram,
                sketch = item.sketchCode,
                returnTo = AppRoute.Home,
                autoSaveId = saveId
            )
            return true
        }
        if (!boardName.isNullOrBlank()) {
            val bType = ComponentType.entries.find { it.name.equals(boardName, ignoreCase = true) } ?: return false
            bridgeSession++
            val t = templateForBoard(bType)
            sandboxSketch = t.first
            sandboxDiagram = t.second
            val saveId = "mcp_${System.currentTimeMillis()}"
            savedProjects = store.upsertCustomProject(saveId, "${bType.displayName} Project", t.first, t.second)
            route = AppRoute.Simulator(
                title = "MCP Simulation (${bType.displayName})",
                diagram = t.second,
                sketch = t.first,
                returnTo = AppRoute.Home,
                fromSandbox = true,
                autoSaveId = saveId
            )
            return true
        }
        return false
    }

    if (route !is AppRoute.Simulator) {
        DisposableEffect(route, sandboxDiagram, sandboxSketch) {
            SimulatorBridgeServer.hooks = object : SimulatorBridgeHooks {
                override fun getStatusJson(): String = SimulatorBridgeServer.formatStatusJson(
                    screen = route::class.simpleName ?: "Home",
                    title = "Arduino Lab",
                    runningState = "STOPPED",
                    diagram = sandboxDiagram,
                    snapshot = SimulationSnapshot(),
                    serialText = ""
                )
                override fun getSerialText(): String = ""
                override fun openItemOrBoard(itemId: String?, boardName: String?): Boolean =
                    openByBridge(itemId, boardName)
                override fun addComponent(typeName: String, id: String?, x: Float, y: Float): String {
                    openByBridge(null, "ARDUINO_UNO")
                    return "Opened simulator"
                }
                override fun connectWire(fromPart: String, fromPin: String, toPart: String, toPin: String, color: String): String =
                    "Open a simulator project first"
                override fun setSketch(code: String): Boolean {
                    sandboxSketch = code
                    return true
                }
                override fun controlSim(action: String): String = "STOPPED"
                override fun setInput(
                    partId: String, analogLevel: Float?, airLeak: Boolean?, pressed: Boolean?,
                    switchOn: Boolean?, distanceCm: Float?, tempC: Float?, motion: Boolean?
                ): Boolean = false
            }
            onDispose {}
        }
    }

    BackHandler(enabled = route !is AppRoute.Splash) {
        when (val r = route) {
            is AppRoute.Detail -> route = AppRoute.Home
            is AppRoute.Simulator -> route = r.returnTo
            is AppRoute.Home -> {
                if (bottomTab != BottomNavDest.CONTENTS) {
                    bottomTab = BottomNavDest.CONTENTS
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressMs < 2000L) {
                        (ctx as? ComponentActivity)?.finish()
                    } else {
                        lastBackPressMs = now
                        Toast.makeText(ctx, "Press Back again to exit", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            else -> {}
        }
    }

    when (val current = route) {
        is AppRoute.Splash -> {
            SplashScreen(onFinished = { route = AppRoute.Home })
        }

        is AppRoute.Home -> {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = p.bgTop,
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            p.accentCyan.copy(alpha = 0.55f),
                                            p.accentTeal.copy(alpha = 0.55f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        NavigationBar(containerColor = p.dockBg, tonalElevation = 8.dp) {
                            BottomNavDest.entries.forEach { dest ->
                                val selected = bottomTab == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { bottomTab = dest },
                                    icon = {
                                        AppIcon(
                                            type = dest.icon,
                                            tint = if (selected) p.accentTeal else p.textSecondary,
                                            size = 21.dp
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) p.accentTeal else p.textSecondary
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = p.chipFillActive.copy(alpha = 0.90f)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    when (bottomTab) {
                        BottomNavDest.CONTENTS -> {
                            ContentsScreen(
                                completedIds = completedIds,
                                favoriteIds = favoriteIds,
                                ownedParts = ownedParts,
                                simSpeed = simSpeed,
                                darkCanvas = darkCanvas,
                                darkUi = darkUi,
                                soundEnabled = soundEnabled,
                                onToggleOwnedPart = { ownedParts = store.toggleOwnedPart(it) },
                                onUpdateSimSpeed = {
                                    simSpeed = it
                                    store.setSimSpeed(it)
                                },
                                onUpdateDarkCanvas = {
                                    darkCanvas = it
                                    store.setDarkCanvas(it)
                                },
                                onUpdateDarkUi = onUpdateDarkUi,
                                onUpdateSoundEnabled = {
                                    soundEnabled = it
                                    store.setSoundEnabled(it)
                                },
                                onResetProgress = {
                                    store.resetProgress()
                                    completedIds = emptySet()
                                    favoriteIds = emptySet()
                                },
                                onOpenItem = { item -> route = AppRoute.Detail(item) }
                            )
                        }

                        BottomNavDest.IDE -> {
                            IdeScratchpadScreen(
                                scratchSketch = sandboxSketch,
                                scratchDiagram = sandboxDiagram,
                                savedProjects = savedProjects,
                                onSketchChange = { sandboxSketch = it },
                                onSelectBoardTemplate = { boardType ->
                                    val t = templateForBoard(boardType)
                                    sandboxSketch = t.first
                                    sandboxDiagram = t.second
                                },
                                onSaveProject = { name ->
                                    savedProjects = store.saveCustomProject(name, sandboxSketch, sandboxDiagram)
                                },
                                onLoadProject = { proj ->
                                    sandboxSketch = proj.sketchCode
                                    sandboxDiagram = DiagramJsonCodec.decode(proj.diagramJson)
                                },
                                onDeleteProject = { id ->
                                    savedProjects = store.deleteCustomProject(id)
                                },
                                onLaunchSimulator = {
                                    route = AppRoute.Simulator(
                                        title = "IDE Simulation",
                                        diagram = sandboxDiagram,
                                        sketch = sandboxSketch,
                                        returnTo = AppRoute.Home,
                                        fromSandbox = true
                                    )
                                }
                            )
                        }

                        BottomNavDest.SAVED -> {
                            SavedProjectsScreen(
                                savedProjects = savedProjects,
                                onCreateProject = { customName, kitId ->
                                    val pair = when (kitId) {
                                        "blank_esp32" -> templateForBoard(ComponentType.ESP32_DEVKIT)
                                        "blank_uno" -> templateForBoard(ComponentType.ARDUINO_UNO)
                                        else -> CurriculumRepository.findById(kitId)?.let { it.sketchCode to it.diagram }
                                            ?: templateForBoard(ComponentType.ARDUINO_UNO)
                                    }
                                    val newId = "custom_${System.currentTimeMillis()}"
                                    savedProjects = store.upsertCustomProject(newId, customName, pair.first, pair.second)
                                    route = AppRoute.Simulator(
                                        title = customName,
                                        diagram = pair.second,
                                        sketch = pair.first,
                                        returnTo = AppRoute.Home,
                                        fromSandbox = true,
                                        autoSaveId = newId
                                    )
                                },
                                onSimulateProject = { proj ->
                                    val diag = DiagramJsonCodec.decode(proj.diagramJson)
                                    route = AppRoute.Simulator(
                                        title = proj.name,
                                        diagram = diag,
                                        sketch = proj.sketchCode,
                                        returnTo = AppRoute.Home,
                                        fromSandbox = true,
                                        autoSaveId = proj.id
                                    )
                                },
                                onOpenInIde = { proj ->
                                    sandboxSketch = proj.sketchCode
                                    sandboxDiagram = DiagramJsonCodec.decode(proj.diagramJson)
                                    bottomTab = BottomNavDest.IDE
                                },
                                onDeleteProject = { id ->
                                    savedProjects = store.deleteCustomProject(id)
                                }
                            )
                        }

                        BottomNavDest.PARTS -> {
                            ComponentsCatalogScreen(
                                onAddToSandbox = { type ->
                                    val newId = "${type.name.lowercase().take(6)}_${sandboxDiagram.parts.size + 1}"
                                    val updated = if (type in setOf(
                                            ComponentType.ARDUINO_UNO,
                                            ComponentType.ARDUINO_NANO,
                                            ComponentType.ARDUINO_MEGA,
                                            ComponentType.ESP32_DEVKIT,
                                            ComponentType.ESP32_CAM,
                                            ComponentType.RASPBERRY_PI_PICO,
                                            ComponentType.RASPBERRY_PI_4
                                        )
                                    ) {
                                        templateForBoard(type).second
                                    } else {
                                        sandboxDiagram.copy(
                                            parts = sandboxDiagram.parts + CircuitComponent(newId, type, 210f, 45f)
                                        )
                                    }
                                    sandboxDiagram = updated
                                    route = AppRoute.Simulator(
                                        title = "Sandbox (${type.displayName})",
                                        diagram = updated,
                                        sketch = sandboxSketch,
                                        returnTo = AppRoute.Home,
                                        fromSandbox = true
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        is AppRoute.Detail -> {
            val item = current.item
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    DetailScreen(
                        item = item,
                        isCompleted = item.id in completedIds,
                        isFavorite = item.id in favoriteIds,
                        onBack = { route = AppRoute.Home },
                        onToggleCompleted = { completedIds = store.toggleCompleted(item.id) },
                        onToggleFavorite = { favoriteIds = store.toggleFavorite(item.id) },
                        onRunSimulation = {
                            route = AppRoute.Simulator(
                                title = "Simulation",
                                diagram = item.diagram,
                                sketch = item.sketchCode,
                                returnTo = current
                            )
                        },
                        onOpenInIde = {
                            sandboxSketch = item.sketchCode
                            sandboxDiagram = item.diagram
                            bottomTab = BottomNavDest.IDE
                            route = AppRoute.Home
                        }
                    )
                }
            }
        }

        is AppRoute.Simulator -> {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    key(bridgeSession, current.autoSaveId ?: current.title) {
                        SimulatorScreen(
                        title = current.title,
                        initialDiagram = current.diagram,
                        initialSketch = current.sketch,
                        defaultSpeed = simSpeed,
                        darkCanvas = darkCanvas,
                        soundEnabled = soundEnabled,
                        onBack = { route = current.returnTo },
                        onSaveChanges = if (current.fromSandbox) {
                            { d, s ->
                                sandboxDiagram = d
                                sandboxSketch = s
                                val key = current.autoSaveId ?: "ide_latest"
                                savedProjects = store.upsertCustomProject(key, buildAutoProjectName(current.title, d), s, d)
                            }
                        } else null,
                        onAutoSaveProject = { titleHint, d, s ->
                            val key = current.autoSaveId ?: "mcp_${titleHint.hashCode().toUInt()}"
                            savedProjects = store.upsertCustomProject(key, buildAutoProjectName(titleHint, d), s, d)
                            if (current.fromSandbox) {
                                sandboxDiagram = d
                                sandboxSketch = s
                            }
                        },
                            onBridgeOpen = { itemId, boardName -> openByBridge(itemId, boardName) }
                        )
                    }
                }
            }
        }
    }
}
