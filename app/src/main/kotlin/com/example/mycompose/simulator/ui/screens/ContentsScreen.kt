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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.data.CurriculumRepository
import com.example.mycompose.simulator.model.ContentCategory
import com.example.mycompose.simulator.model.ContentItem
import com.example.mycompose.simulator.model.KnowledgeTopic
import com.example.mycompose.simulator.ui.components.AppIcon
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.components.Card3D
import com.example.mycompose.simulator.ui.components.ComponentThumbnail
import com.example.mycompose.simulator.ui.components.Lab3DBackground
import com.example.mycompose.simulator.ui.components.Pedestal3D
import com.example.mycompose.simulator.ui.components.TopHeader3D
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.ArduinoTealLight
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.CodeBg
import com.example.mycompose.simulator.ui.theme.LabCardSocket
import com.example.mycompose.simulator.ui.theme.LabCardTop
import com.example.mycompose.simulator.ui.theme.LabDockBg
import com.example.mycompose.simulator.ui.theme.NeonCyan
import com.example.mycompose.simulator.ui.theme.NeonPurple
import com.example.mycompose.simulator.ui.theme.NeonTeal
import com.example.mycompose.simulator.ui.theme.TextPrimary
import com.example.mycompose.simulator.ui.theme.TextSecondary
import kotlin.math.roundToInt

enum class ContentsTab(val label: String) {
    LESSONS("LESSONS"),
    FAVORITES("FAVORITES"),
    PROJECTS("PROJECTS"),
    ESP32("ESP32"),
    KNOWLEDGE("CODING KNOWLEDGE")
}

@Composable
fun ContentsScreen(
    completedIds: Set<String>,
    favoriteIds: Set<String>,
    ownedParts: Set<String>,
    simSpeed: Float,
    darkCanvas: Boolean,
    soundEnabled: Boolean,
    onToggleOwnedPart: (String) -> Unit,
    onUpdateSimSpeed: (Float) -> Unit,
    onUpdateDarkCanvas: (Boolean) -> Unit,
    onUpdateSoundEnabled: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onOpenItem: (ContentItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(ContentsTab.LESSONS) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var filterByOwnedParts by remember { mutableStateOf(false) }
    var showPartsPicker by remember { mutableStateOf(false) }

    Lab3DBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 3D Glowing Header Bar
            TopHeader3D(
                title = "Arduino Lab 3D",
                subtitle = "Circuits • ESP32 • Robotics Proving Ground",
                accentColor = NeonTeal,
                trailing = {
                    Surface(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (searchOpen) ArduinoTeal else LabCardTop,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                    ) {
                        Box(modifier = Modifier.padding(8.dp)) {
                            AppIcon(AppIconType.SEARCH, tint = Color.White, size = 19.dp)
                        }
                    }
                    Surface(
                        onClick = { showSettings = true },
                        shape = RoundedCornerShape(10.dp),
                        color = LabCardTop,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                    ) {
                        Box(modifier = Modifier.padding(8.dp)) {
                            AppIcon(AppIconType.SETTINGS, tint = NeonTeal, size = 19.dp)
                        }
                    }
                }
            )

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search lessons, sensors, ESP32...", color = TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = LabCardSocket,
                        unfocusedContainerColor = LabCardSocket
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            // 3D Floating Pill Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LabDockBg.copy(alpha = 0.72f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ContentsTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val tabColor = when (tab) {
                        ContentsTab.LESSONS -> NeonTeal
                        ContentsTab.FAVORITES -> Color(0xFFF43F5E)
                        ContentsTab.PROJECTS -> NeonCyan
                        ContentsTab.ESP32 -> NeonPurple
                        ContentsTab.KNOWLEDGE -> Color(0xFFF59E0B)
                    }
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) tabColor.copy(alpha = 0.22f) else LabCardTop.copy(alpha = 0.75f),
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 1.dp,
                            color = if (selected) tabColor else CardBorder
                        ),
                        shadowElevation = if (selected) 6.dp else 1.dp
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            val query = searchQuery.trim().lowercase()

            when (selectedTab) {
                ContentsTab.LESSONS -> {
                    val list = CurriculumRepository.lessons.filter {
                        query.isEmpty() || it.title.lowercase().contains(query) || it.subtitle.lowercase().contains(query)
                    }
                    val doneCount = CurriculumRepository.lessons.count { it.id in completedIds }
                    val totalCount = CurriculumRepository.lessons.size
                    val pct = if (totalCount == 0) 0 else ((doneCount * 100f) / totalCount).roundToInt()

                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Card3D(accentColor = NeonTeal, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Course Progress: $doneCount / $totalCount lessons",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = NeonTeal.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, NeonTeal.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = "$pct%",
                                                color = NeonTeal,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { if (totalCount == 0) 0f else doneCount.toFloat() / totalCount },
                                        color = NeonTeal,
                                        trackColor = LabCardSocket,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }

                        items(list, key = { it.id }) { item ->
                            ContentItemCard(
                                item = item,
                                isCompleted = item.id in completedIds,
                                isFavorite = item.id in favoriteIds,
                                onClick = { onOpenItem(item) }
                            )
                        }
                    }
                }

                ContentsTab.FAVORITES -> {
                    val favs = CurriculumRepository.allItems.filter {
                        it.id in favoriteIds && (query.isEmpty() || it.title.lowercase().contains(query))
                    }
                    if (favs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card3D(accentColor = Color(0xFFF43F5E)) {
                                Text(
                                    text = "No favorites yet. Tap the heart icon on any lesson, project, or ESP32 page to pin it here.",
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
                            items(favs, key = { it.id }) { item ->
                                ContentItemCard(
                                    item = item,
                                    isCompleted = item.id in completedIds,
                                    isFavorite = true,
                                    onClick = { onOpenItem(item) }
                                )
                            }
                        }
                    }
                }

                ContentsTab.PROJECTS, ContentsTab.ESP32 -> {
                    val baseList = if (selectedTab == ContentsTab.PROJECTS) {
                        CurriculumRepository.projects
                    } else {
                        CurriculumRepository.esp32Projects
                    }
                    val filtered = baseList.filter { item ->
                        val matchesQuery = query.isEmpty() || item.title.lowercase().contains(query) || item.subtitle.lowercase().contains(query)
                        val matchesParts = !filterByOwnedParts || ownedParts.isEmpty() || item.materials.any { m ->
                            ownedParts.any { owned -> m.contains(owned, ignoreCase = true) }
                        }
                        matchesQuery && matchesParts
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = filterByOwnedParts,
                                    onClick = {
                                        if (ownedParts.isEmpty()) showPartsPicker = true
                                        else filterByOwnedParts = !filterByOwnedParts
                                    },
                                    label = {
                                        Text(
                                            if (ownedParts.isEmpty()) "Parts I have"
                                            else "Parts I have (${ownedParts.size})"
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ArduinoTeal,
                                        selectedLabelColor = Color.White,
                                        containerColor = LabCardTop,
                                        labelColor = TextSecondary
                                    )
                                )
                                TextButton(onClick = { showPartsPicker = true }) {
                                    Text("Select Parts", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        items(filtered, key = { it.id }) { item ->
                            ContentItemCard(
                                item = item,
                                isCompleted = item.id in completedIds,
                                isFavorite = item.id in favoriteIds,
                                onClick = { onOpenItem(item) }
                            )
                        }
                    }
                }

                ContentsTab.KNOWLEDGE -> {
                    val topics = CurriculumRepository.knowledgeTopics.filter {
                        query.isEmpty() || it.title.lowercase().contains(query) || it.summary.lowercase().contains(query)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(topics, key = { it.id }) { topic ->
                            KnowledgeCard(topic)
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = LabCardTop,
            title = { Text("Simulator Settings", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Simulation Speed: ${(simSpeed * 100).roundToInt()}%", fontSize = 14.sp, color = TextPrimary)
                    Slider(
                        value = simSpeed,
                        onValueChange = onUpdateSimSpeed,
                        valueRange = 0.5f..2.0f,
                        steps = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Dark Simulation Canvas", fontSize = 14.sp, color = TextPrimary)
                        Switch(checked = darkCanvas, onCheckedChange = onUpdateDarkCanvas)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Buzzer & Engine Audio", fontSize = 14.sp, color = TextPrimary)
                        Switch(checked = soundEnabled, onCheckedChange = onUpdateSoundEnabled)
                    }
                    HorizontalDivider(color = CardBorder)
                    TextButton(onClick = {
                        onResetProgress()
                        showSettings = false
                    }) {
                        Text("Reset Lesson Progress & Favorites", color = Color(0xFFF87171))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) {
                    Text("Done", color = NeonTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPartsPicker) {
        val commonParts = listOf(
            "Arduino Uno", "ESP32", "LED", "Pushbutton", "Potentiometer",
            "LDR", "MQ2", "DHT22", "HC-SR04", "PIR", "Buzzer", "Servo",
            "Stepper", "LCD", "OLED", "7-Segment"
        )
        AlertDialog(
            onDismissRequest = { showPartsPicker = false },
            containerColor = LabCardTop,
            title = { Text("Parts I Have", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(commonParts) { part ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleOwnedPart(part) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = part in ownedParts,
                                onCheckedChange = { onToggleOwnedPart(part) }
                            )
                            Text(part, fontSize = 14.sp, color = TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPartsPicker = false
                    if (ownedParts.isNotEmpty()) filterByOwnedParts = true
                }) {
                    Text("Apply", color = NeonTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ContentItemCard(
    item: ContentItem,
    isCompleted: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val accent = when (item.category) {
        ContentCategory.LESSON -> NeonTeal
        ContentCategory.PROJECT -> NeonCyan
        ContentCategory.ESP32 -> NeonPurple
    }
    Card3D(
        accentColor = accent,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pedestal3D(size = 64.dp, accentColor = accent) {
                ComponentThumbnail(type = item.previewComponent, size = 52.dp)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = item.numberLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isCompleted) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(NeonTeal.copy(alpha = 0.35f), ArduinoTealLight)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(AppIconType.CHECK_CIRCLE, tint = NeonTeal, size = 20.dp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(LabCardSocket)
                    )
                }
                if (isFavorite) {
                    Spacer(modifier = Modifier.height(5.dp))
                    AppIcon(AppIconType.HEART_FILLED, tint = Color(0xFFF43F5E), size = 15.dp)
                }
            }
        }
    }
}

@Composable
private fun KnowledgeCard(topic: KnowledgeTopic) {
    Card3D(
        accentColor = Color(0xFFF59E0B),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = topic.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeonCyan
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = topic.summary, fontSize = 13.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = CodeBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = topic.syntaxExample,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = NeonTeal,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = topic.explanation, fontSize = 13.sp, color = TextSecondary)
        }
    }
}
