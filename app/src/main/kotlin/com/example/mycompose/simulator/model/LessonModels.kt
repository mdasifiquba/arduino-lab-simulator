package com.example.mycompose.simulator.model

enum class ContentCategory {
    LESSON,
    PROJECT,
    ESP32
}

data class BuildStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val highlightedWireIds: List<String> = emptyList()
)

data class ContentItem(
    val id: String,
    val numberLabel: String,
    val title: String,
    val subtitle: String,
    val category: ContentCategory,
    val materials: List<String>,
    val overview: String,
    val wiringNotes: String,
    val workingPrinciple: String,
    val buildSteps: List<BuildStep>,
    val sketchCode: String,
    val diagram: CircuitDiagram,
    val previewComponent: ComponentType
)

data class KnowledgeTopic(
    val id: String,
    val title: String,
    val summary: String,
    val syntaxExample: String,
    val explanation: String
)
