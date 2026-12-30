package com.example.mycompose.simulator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.data.CurriculumRepository
import com.example.mycompose.simulator.model.ContentItem
import com.example.mycompose.simulator.model.KnowledgeTopic
import com.example.mycompose.simulator.ui.components.AppIcon
import com.example.mycompose.simulator.ui.components.AppIconType
import com.example.mycompose.simulator.ui.components.ComponentThumbnail
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.ArduinoTealLight
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.CodeBg
import com.example.mycompose.simulator.ui.theme.SurfaceLight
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceLight)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Contents",
                color = ArduinoTeal,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (!searchOpen) searchQuery = ""
            }) {
                AppIcon(AppIconType.SEARCH, tint = ArduinoTeal)
            }
            IconButton(onClick = { showSettings = true }) {
                AppIcon(AppIconType.SETTINGS, tint = ArduinoTeal)
            }
        }

        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search lessons, sensors, ESP32...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        // Scrollable Tab Row matching Arduino Lab
        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = Color.White,
            contentColor = ArduinoTeal,
            edgePadding = 12.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                    color = ArduinoTeal,
                    height = 3.dp
                )
            }
        ) {
            ContentsTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = {
                        Text(
                            text = tab.label,
                            fontSize = 13.sp,
                            fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == tab) ArduinoTeal else TextSecondary
                        )
                    }
                )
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

                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "$doneCount / $totalCount lessons completed",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { if (totalCount == 0) 0f else doneCount.toFloat() / totalCount },
                                    color = ArduinoTeal,
                                    trackColor = ArduinoTealLight,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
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
                        Text(
                            text = "No favorites yet. Add items from lesson, project, or ESP32 detail pages.",
                            color = TextSecondary,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                }
                            )
                            TextButton(onClick = { showPartsPicker = true }) {
                                Text("Select Parts", color = ArduinoTeal)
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

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Simulator Settings", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Simulation Speed: ${(simSpeed * 100).roundToInt()}%", fontSize = 14.sp)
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
                        Text("Dark Simulation Canvas", fontSize = 14.sp)
                        Switch(checked = darkCanvas, onCheckedChange = onUpdateDarkCanvas)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Buzzer Audio Tone", fontSize = 14.sp)
                        Switch(checked = soundEnabled, onCheckedChange = onUpdateSoundEnabled)
                    }
                    HorizontalDivider()
                    TextButton(onClick = {
                        onResetProgress()
                        showSettings = false
                    }) {
                        Text("Reset Lesson Progress & Favorites", color = Color(0xFFD32F2F))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) {
                    Text("Done", color = ArduinoTeal)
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
            title = { Text("Parts I Have", fontWeight = FontWeight.Bold) },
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
                            Text(part, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPartsPicker = false
                    if (ownedParts.isNotEmpty()) filterByOwnedParts = true
                }) {
                    Text("Apply", color = ArduinoTeal)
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
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                ComponentThumbnail(type = item.previewComponent, size = 54.dp)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.numberLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ArduinoTeal
                )
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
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
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(ArduinoTealLight),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(AppIconType.CHECK_CIRCLE, tint = ArduinoTeal, size = 18.dp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0F2F1))
                    )
                }
                if (isFavorite) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppIcon(AppIconType.HEART_FILLED, tint = Color(0xFFE53935), size = 14.dp)
                }
            }
        }
    }
}

@Composable
private fun KnowledgeCard(topic: KnowledgeTopic) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = topic.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ArduinoTeal
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = topic.summary, fontSize = 13.sp, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CodeBg)
                    .padding(10.dp)
            ) {
                Text(
                    text = topic.syntaxExample,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = Color(0xFF0F172A)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = topic.explanation, fontSize = 13.sp, color = TextSecondary)
        }
    }
}
