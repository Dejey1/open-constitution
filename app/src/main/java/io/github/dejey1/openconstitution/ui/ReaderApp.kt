package io.github.dejey1.openconstitution.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dejey1.openconstitution.Appearance
import io.github.dejey1.openconstitution.Destination
import io.github.dejey1.openconstitution.Navigation
import io.github.dejey1.openconstitution.ReaderSettings
import io.github.dejey1.openconstitution.library.Contents
import io.github.dejey1.openconstitution.library.Document
import io.github.dejey1.openconstitution.library.Entry
import io.github.dejey1.openconstitution.library.Library
import io.github.dejey1.openconstitution.library.Passage

@Composable
fun ReaderApp(library: Library, settings: ReaderSettings) {
    var navigation by rememberSaveable { mutableStateOf(Navigation()) }
    val states = rememberSaveableStateHolder()
    val paneFocus = remember { FocusRequester() }
    fun navigate(next: Navigation) {
        // Keep focus on a stable, unscrolled pane while its children change. Otherwise
        // older Android versions can focus a text field and scroll past the saved offset.
        paneFocus.requestFocus()
        // Discard only popped visits. All three roots retain their own list and query.
        var old = navigation
        while (old.trail.size > next.trail.size) {
            states.removeState(old.slot)
            old = old.back()
        }
        navigation = next
    }
    fun open(passage: Passage) = navigate(navigation.open(passage.id))
    fun browse(entry: Entry) = when (entry) {
        is Contents -> navigate(navigation.open(entry.id))
        is Document -> open(library.inDocument(entry).first())
    }
    fun back() = navigate(navigation.back())

    BackHandler(enabled = navigation.canGoBack) { back() }
    val about = navigation.current == Navigation.ABOUT
    val index = navigation.current?.let(library::index)
    val passage = navigation.current?.takeUnless { about || index != null }?.let(library::passage)
    val title = if (about) "About" else index?.title ?: passage?.document?.title
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Scaffold(
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        // Button-navigation icons follow the device theme even when the reader overrides it.
        modifier = Modifier.background(systemPaper)
            .windowInsetsPadding(
                WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        topBar = {
            if (typing) {
                Spacer(Modifier.statusBarsPadding())
            } else {
                Header(
                    title = title,
                    settings = settings,
                    onBack = ::back,
                    onAbout = if (about) null else { { navigate(navigation.open(Navigation.ABOUT)) } },
                )
            }
        },
        bottomBar = {
            if (!typing) {
                Destinations(navigation.destination) { navigate(Navigation(it)) }
            }
        },
    ) { padding ->
        Box(
            Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                Modifier.widthIn(max = 660.dp).fillMaxSize()
                    .focusRequester(paneFocus).focusable()
                    .semantics { paneTitle = passage?.label ?: title ?: navigation.destination.name },
            ) {
                states.SaveableStateProvider(navigation.slot) {
                    when {
                        about -> About(library)
                        index != null -> Collection(index, library, ::browse)
                        passage != null -> {
                            val parent = navigation.trail.firstNotNullOfOrNull(library::index)
                            Reader(passage, library, settings, library.next(passage.document, parent), ::open)
                        }
                        else -> when (navigation.destination) {
                            Destination.Read -> Collection(library.home, library, ::browse)
                            Destination.Search -> Search(library, ::open, ::browse)
                            Destination.Saved -> Saved(library, settings, ::open)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    title: String?,
    settings: ReaderSettings,
    onBack: () -> Unit,
    onAbout: (() -> Unit)?,
) {
    val compact = LocalWindowInfo.current.containerDpSize.width < 400.dp &&
        LocalDensity.current.fontScale >= 1.35f && onAbout != null
    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (title == null) {
                Spacer(Modifier.width(12.dp))
                Glyph(Symbol.Book, color = colors.primary, size = 26.dp)
                Spacer(Modifier.width(10.dp))
            } else {
                IconButton(onClick = onBack) { Glyph(Symbol.Back, "Back", colors.primary) }
            }
            Text(
                title ?: "Open Constitution",
                Modifier.weight(1f).semantics { heading() },
                style = fonts.titleMedium,
                color = colors.primary,
            )
            Box {
                var expanded by remember { mutableStateOf(false) }
                IconButton(onClick = { expanded = true }) {
                    if (compact) Glyph(Symbol.More, "More options", colors.primary)
                    else Glyph(Symbol.Appearance, "Appearance", colors.primary)
                }
                DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                    if (compact) Text(
                        "Appearance", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = fonts.labelMedium, color = colors.onSurfaceVariant,
                    )
                    Appearance.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.name) },
                            leadingIcon = {
                                if (mode == settings.appearance) Glyph(Symbol.Check, "Selected")
                            },
                            onClick = {
                                settings.choose(mode)
                                expanded = false
                            },
                        )
                    }
                    if (compact) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("About") },
                            leadingIcon = { Glyph(Symbol.Info) },
                            onClick = {
                                expanded = false
                                onAbout()
                            },
                        )
                    }
                }
            }
            if (onAbout != null && !compact) {
                IconButton(onClick = onAbout) { Glyph(Symbol.Info, "About", colors.primary) }
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

@Composable
private fun Destinations(selected: Destination, choose: (Destination) -> Unit) {
    Column(Modifier.navigationBarsPadding()) {
        HorizontalDivider(color = colors.outlineVariant)
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            Destination.entries.forEach { tab ->
                val active = selected == tab
                val tint = if (active) colors.primary else colors.onSurfaceVariant
                Column(
                    Modifier.weight(1f).selectable(
                        selected = active, role = Role.Tab, onClick = { choose(tab) },
                    ).padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(
                        Modifier.width(54.dp).height(3.dp)
                            .background(if (active) colors.primary else colors.surface),
                    )
                    Spacer(Modifier.height(10.dp))
                    Glyph(
                        when (tab) {
                            Destination.Read -> Symbol.Book
                            Destination.Search -> Symbol.Search
                            Destination.Saved -> if (active) Symbol.Saved else Symbol.Bookmark
                        },
                        color = tint,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tab.name, style = fonts.labelMedium, color = tint,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
