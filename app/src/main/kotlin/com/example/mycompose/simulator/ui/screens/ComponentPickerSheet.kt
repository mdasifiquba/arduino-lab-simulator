package com.example.mycompose.simulator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mycompose.simulator.model.ComponentCategory
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.ui.components.ComponentThumbnail
import com.example.mycompose.simulator.ui.theme.ArduinoTeal

@Composable
fun ComponentPickerDialog(
    onDismiss: () -> Unit,
    onSelectComponent: (ComponentType) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ComponentCategory?>(null) }
    val q = search.trim().lowercase()

    val categories = listOf(
        ComponentCategory.POWER,
        ComponentCategory.CAMERA,
        ComponentCategory.BOARD,
        ComponentCategory.SENSOR,
        ComponentCategory.DISPLAY,
        ComponentCategory.BASIC,
        ComponentCategory.INPUT,
        ComponentCategory.OUTPUT,
        ComponentCategory.LOGIC,
        ComponentCategory.BREADBOARD
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF1F2227),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Add Item (${ComponentType.entries.size} Parts)",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFF90CAF9))
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search Camera, Mega, Nano, Sensors...", color = Color(0xFF9E9E9E), fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ArduinoTeal,
                        unfocusedBorderColor = Color(0xFF3E444E)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )

                // Category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArduinoTeal,
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFCFD8DC)
                        )
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label.substringBefore(" ("), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ArduinoTeal,
                                selectedLabelColor = Color.White,
                                labelColor = Color(0xFFCFD8DC)
                            )
                        )
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    categories
                        .filter { selectedCategory == null || it == selectedCategory }
                        .forEach { cat ->
                            val itemsInCat = ComponentType.entries.filter {
                                it.category == cat && (
                                    q.isEmpty() ||
                                        it.displayName.lowercase().contains(q) ||
                                        it.description.lowercase().contains(q)
                                    )
                            }
                            if (itemsInCat.isNotEmpty()) {
                                item(key = "header_${cat.name}") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF16181C))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = cat.label,
                                            color = Color(0xFF80CBC4),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                items(itemsInCat, key = { it.name }) { type ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectComponent(type) }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ComponentThumbnail(type = type, size = 44.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = type.displayName,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = type.description,
                                                color = Color(0xFF9AA0A6),
                                                fontSize = 11.sp,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = Color(0xFF2D3138))
                                }
                            }
                        }
                }
            }
        }
    }
}
