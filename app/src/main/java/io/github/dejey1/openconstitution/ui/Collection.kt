package io.github.dejey1.openconstitution.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dejey1.openconstitution.BuildConfig
import io.github.dejey1.openconstitution.ReaderSettings
import io.github.dejey1.openconstitution.library.Contents
import io.github.dejey1.openconstitution.library.Entry
import io.github.dejey1.openconstitution.library.Library
import io.github.dejey1.openconstitution.library.Passage
import kotlinx.coroutines.launch

internal val margin = 24.dp

@Composable
internal fun Collection(index: Contents, library: Library, open: (Entry) -> Unit) {
    val home = index == library.home
    val compact = home && (LocalWindowInfo.current.containerDpSize.height < 700.dp ||
        LocalDensity.current.fontScale >= 1.4f)
    val entries = library.entries(index)
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyColumn(
        Modifier.fillMaxSize().testTag("contents"),
        state = list,
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        if (compact) item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = margin, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        index.title, Modifier.semantics { heading() },
                        color = colors.primary, style = fonts.titleLarge,
                    )
                    Text(index.summary, style = fonts.bodySmall, color = colors.onSurfaceVariant)
                }
                if (LocalDensity.current.fontScale < 1.4f) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.width(90.dp)) { Capitol() }
                }
            }
        } else if (home) item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = margin, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.widthIn(max = 410.dp)) { Capitol() }
                Spacer(Modifier.height(18.dp))
                Text(
                    index.title, Modifier.semantics { heading() },
                    color = colors.primary, style = fonts.headlineLarge, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    index.summary,
                    style = fonts.bodySmall, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        } else item {
            Column(Modifier.padding(horizontal = margin, vertical = 18.dp)) {
                Text(
                    index.introduction ?: index.summary, style = fonts.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                if (entries.size > 12) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (start in entries.indices step 10) {
                            TextButton(
                                onClick = { scope.launch { list.scrollToItem(start + 1) } },
                                modifier = Modifier.testTag("range-${start + 1}"),
                            ) {
                                Text(
                                    "${start + 1}–${minOf(start + 10, entries.size)}",
                                    Modifier.clearAndSetSemantics {
                                        contentDescription = "Jump to ${entries[start].title}"
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        items(entries, key = { it.id }) { entry ->
            Rule()
            Row(
                Modifier.fillMaxWidth().testTag("entry-${entry.id}").clickable(role = Role.Button) {
                    open(entry)
                }.padding(horizontal = margin, vertical = when {
                    compact -> 7.dp
                    home -> 19.dp
                    else -> 15.dp
                }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = fonts.titleLarge, color = colors.primary)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        entry.summary,
                        style = if (compact) fonts.bodySmall else fonts.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Glyph(Symbol.Next, color = colors.secondary, size = 20.dp)
            }
        }
        if (home) item {
            Rule()
            Text(
                "Transcribed by the National Archives",
                Modifier.fillMaxWidth().padding(top = 24.dp, start = margin, end = margin),
                style = fonts.bodySmall, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun Rule() {
    HorizontalDivider(Modifier.padding(horizontal = margin), color = colors.outlineVariant)
}

@Composable
internal fun ScreenTitle(title: String) {
    Text(
        title, Modifier.padding(start = margin, end = margin, top = 22.dp, bottom = 16.dp)
            .semantics { heading() },
        style = fonts.headlineLarge, color = colors.primary,
    )
}

@Composable
internal fun Saved(library: Library, settings: ReaderSettings, open: (Passage) -> Unit) {
    val saved = library.passages.filter { it.id in settings.saved }
    LazyColumn(Modifier.fillMaxSize().testTag("savedList"), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenTitle("Saved") }
        if (saved.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 54.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Glyph(Symbol.Bookmark, color = colors.secondary, size = 40.dp)
                    Spacer(Modifier.height(20.dp))
                    Text("No saved passages", style = fonts.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Tap the bookmark beside a passage to keep it here on this device.",
                        style = fonts.bodyMedium, color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        items(saved, key = { it.id }) { passage ->
            Rule()
            Row(Modifier.fillMaxWidth().padding(end = 10.dp)) {
                Column(
                    Modifier.weight(1f).clickable(role = Role.Button) { open(passage) }
                        .padding(start = margin, end = 6.dp, top = 18.dp, bottom = 18.dp),
                ) {
                    Text(passage.label, style = fonts.titleLarge, color = colors.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        passage.text, style = fonts.bodyMedium, color = colors.onSurfaceVariant,
                        maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton({ settings.toggle(passage.id) }, Modifier.padding(top = 10.dp)) {
                    Glyph(Symbol.Saved, "Remove ${passage.label} from Saved", colors.primary)
                }
            }
        }
    }
}

@Composable
internal fun About(library: Library) {
    LazyColumn(
        Modifier.fillMaxSize().testTag("about"),
        contentPadding = PaddingValues(horizontal = margin, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("Open Constitution", style = fonts.headlineMedium, color = colors.primary)
            Spacer(Modifier.height(6.dp))
            Text(
                "Offline reader · ${BuildConfig.VERSION_NAME}",
                style = fonts.labelLarge, color = colors.secondary,
            )
        }
        item {
            Text(
                "Read ${library.edition.coverage}. The Bill of Rights shortcut opens the same " +
                    "Amendments I–X listed in All amendments.",
                style = fonts.bodyMedium,
            )
        }
        item {
            AboutSection("Text and changes",
                "The four National Archives transcriptions are bundled with the app. Ratification " +
                    "dates, topics, change notices and footnote markers stay out of quotes. " +
                    "Paragraph numbers and signature groups help locate passages. Underlining " +
                    "identifies specific wording linked or bracketed by the Archives. The links " +
                    "cover the changes identified in these transcriptions.")
        }
        items(library.sources) { source ->
            Column {
                Text(source.title, style = fonts.labelLarge)
                Text("Retrieved ${source.retrieved}", style = fonts.bodySmall, color = colors.onSurfaceVariant)
                SelectionContainer {
                    Text(source.url, style = fonts.bodySmall, color = colors.primary)
                }
            }
        }
        item {
            AboutSection("On this device",
                "No account, ads, tracking, internet access or cloud backup. Only bookmarks and " +
                    "appearance are stored as preferences. Remove bookmarks in Saved. Copy sends " +
                    "text to the Android clipboard. Share opens the Android chooser.")
        }
        item {
            AboutSection("Development and license",
                "OpenAI’s ChatGPT assisted with planning and design. Codex implemented the reader, " +
                    "extracted the source text, wrote tests and ran build and emulator checks. " +
                    "No AI runs in the app. The project code is licensed under Apache 2.0.")
        }
    }
}

@Composable
private fun AboutSection(title: String, body: String) {
    Text(
        title, Modifier.semantics { heading() }, style = fonts.titleMedium,
        fontWeight = FontWeight.SemiBold, color = colors.primary,
    )
    Spacer(Modifier.height(6.dp))
    Text(body, style = fonts.bodyMedium)
}
