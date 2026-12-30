package io.github.dejey1.openconstitution

import java.io.Serializable

enum class Destination { Read, Search, Saved }

/** Each visit has its own saveable UI state, even if the reader follows a link twice. */
data class Navigation(
    val destination: Destination = Destination.Read,
    val trail: List<String> = emptyList(),
) : Serializable {
    val current get() = trail.lastOrNull()
    val canGoBack get() = current != null || destination != Destination.Read
    val slot get() = if (trail.isEmpty()) destination.name else "page-${trail.size}-$current"

    fun open(id: String) = copy(trail = trail + id)
    fun back() = if (trail.isEmpty()) Navigation() else copy(trail = trail.dropLast(1))

    companion object {
        const val ABOUT = "about"
    }
}
