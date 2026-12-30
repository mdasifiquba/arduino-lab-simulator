package com.example.mycompose.simulator.data

import android.content.Context
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ContentItem
import com.example.mycompose.simulator.model.DiagramJsonCodec

data class SavedCustomProject(
    val id: String,
    val name: String,
    val sketchCode: String,
    val diagramJson: String
)

class UserProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("arduino_lab_prefs", Context.MODE_PRIVATE)

    fun getCompletedIds(): Set<String> =
        prefs.getStringSet("completed_ids", emptySet())?.toSet() ?: emptySet()

    fun toggleCompleted(id: String): Set<String> {
        val next = getCompletedIds().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs.edit().putStringSet("completed_ids", next).apply()
        return next
    }

    fun getFavoriteIds(): Set<String> =
        prefs.getStringSet("favorite_ids", emptySet())?.toSet() ?: emptySet()

    fun toggleFavorite(id: String): Set<String> {
        val next = getFavoriteIds().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs.edit().putStringSet("favorite_ids", next).apply()
        return next
    }

    fun getOwnedParts(): Set<String> =
        prefs.getStringSet("owned_parts", emptySet())?.toSet() ?: emptySet()

    fun toggleOwnedPart(part: String): Set<String> {
        val next = getOwnedParts().toMutableSet()
        if (!next.add(part)) next.remove(part)
        prefs.edit().putStringSet("owned_parts", next).apply()
        return next
    }

    fun getSavedProjects(): List<SavedCustomProject> {
        val ids = prefs.getStringSet("saved_proj_ids", emptySet())?.toList()?.sortedDescending() ?: emptyList()
        return ids.mapNotNull { id ->
            val name = prefs.getString("saved_proj_name_$id", null) ?: return@mapNotNull null
            val sketch = prefs.getString("saved_proj_sketch_$id", "") ?: ""
            val diag = prefs.getString("saved_proj_diag_$id", "") ?: ""
            SavedCustomProject(id, name, sketch, diag)
        }
    }

    fun seedProfileProjectsIfNeeded(starters: List<ContentItem>): List<SavedCustomProject> {
        if (!prefs.getBoolean("profile_seeded_v3", false)) {
            val ids = (prefs.getStringSet("saved_proj_ids", emptySet()) ?: emptySet()).toMutableSet()
            val edit = prefs.edit()
            for (item in starters) {
                val sid = "starter_${item.id}"
                ids.add(sid)
                edit.putString("saved_proj_name_$sid", item.title)
                edit.putString("saved_proj_sketch_$sid", item.sketchCode)
                edit.putString("saved_proj_diag_$sid", DiagramJsonCodec.encode(item.diagram))
            }
            edit.putStringSet("saved_proj_ids", ids)
            edit.putBoolean("profile_seeded_v3", true)
            edit.apply()
        }
        return getSavedProjects()
    }

    fun saveCustomProject(name: String, sketch: String, diagram: CircuitDiagram): List<SavedCustomProject> {
        val id = "p_${System.currentTimeMillis()}"
        return upsertCustomProject(id, name, sketch, diagram)
    }

    fun upsertCustomProject(id: String, name: String, sketch: String, diagram: CircuitDiagram): List<SavedCustomProject> {
        val cleanId = id.ifBlank { "p_${System.currentTimeMillis()}" }
        val ids = (prefs.getStringSet("saved_proj_ids", emptySet()) ?: emptySet()).toMutableSet()
        ids.add(cleanId)
        prefs.edit()
            .putStringSet("saved_proj_ids", ids)
            .putString("saved_proj_name_$cleanId", name.ifBlank { "My Circuit" })
            .putString("saved_proj_sketch_$cleanId", sketch)
            .putString("saved_proj_diag_$cleanId", DiagramJsonCodec.encode(diagram))
            .apply()
        return getSavedProjects()
    }

    fun deleteCustomProject(id: String): List<SavedCustomProject> {
        val ids = (prefs.getStringSet("saved_proj_ids", emptySet()) ?: emptySet()).toMutableSet()
        ids.remove(id)
        prefs.edit()
            .putStringSet("saved_proj_ids", ids)
            .remove("saved_proj_name_$id")
            .remove("saved_proj_sketch_$id")
            .remove("saved_proj_diag_$id")
            .apply()
        return getSavedProjects()
    }

    fun getSimSpeed(): Float = prefs.getFloat("sim_speed", 1.0f)
    fun setSimSpeed(speed: Float) = prefs.edit().putFloat("sim_speed", speed).apply()

    fun isDarkCanvas(): Boolean = prefs.getBoolean("dark_canvas", false)
    fun setDarkCanvas(dark: Boolean) = prefs.edit().putBoolean("dark_canvas", dark).apply()

    fun isDarkUi(): Boolean = prefs.getBoolean("dark_ui_theme", false)
    fun setDarkUi(dark: Boolean) = prefs.edit().putBoolean("dark_ui_theme", dark).apply()

    fun isSoundEnabled(): Boolean = prefs.getBoolean("buzzer_sound", true)
    fun setSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean("buzzer_sound", enabled).apply()

    fun resetProgress() {
        prefs.edit().remove("completed_ids").remove("favorite_ids").apply()
    }
}
