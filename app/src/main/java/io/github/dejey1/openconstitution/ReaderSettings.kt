package io.github.dejey1.openconstitution

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Appearance { System, Light, Dark }

/** A private, backup-excluded preference file contains only stable IDs and appearance. */
class ReaderSettings(private val preferences: SharedPreferences) {
    var saved by mutableStateOf(preferences.getStringSet("bookmarks", null).orEmpty().toSet())
        private set
    var appearance by mutableStateOf(
        Appearance.entries.find { it.name == preferences.getString("appearance", null) }
            ?: Appearance.System,
    )
        private set

    fun toggle(id: String) {
        saved = if (id in saved) saved - id else saved + id
        preferences.edit { putStringSet("bookmarks", saved) }
    }

    fun choose(mode: Appearance) {
        appearance = mode
        preferences.edit { putString("appearance", mode.name) }
    }
}
