package io.github.dejey1.openconstitution.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.dejey1.openconstitution.library.Library
import io.github.dejey1.openconstitution.library.Entry
import io.github.dejey1.openconstitution.library.Passage
import io.github.dejey1.openconstitution.library.TextMatch

@Composable
internal fun Search(library: Library, open: (Passage) -> Unit, browse: (Entry) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val focus = LocalFocusManager.current
    val results = remember(query, library) { library.search.find(query) }
    fun update(value: String) {
        if (query != value) {
            query = value
            list.requestScrollToItem(0)
        }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = ::update,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)
                .testTag("query"),
            label = { Text("Search") },
            placeholder = { Text("Phrase, topic or citation") },
            singleLine = true,
            leadingIcon = { Glyph(Symbol.Search, color = colors.primary) },
            trailingIcon = if (query.isEmpty()) null else {
                { IconButton({ update("") }) { Glyph(Symbol.Close, "Clear search") } }
            },
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        )
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f).testTag("results"),
            state = list, contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (query.isBlank()) {
                item {
                    ScreenTitle("Try a search")
                    Text(
                        "Search all four transcriptions offline. Use quotation marks for text only.",
                        Modifier.padding(start = margin, end = margin, bottom = 22.dp),
                        style = fonts.bodyMedium, color = colors.onSurfaceVariant,
                    )
                }
                items(
                    listOf(
                        library.edition.sampleTopic to "Topic",
                        "“${library.edition.samplePhrase}”" to "Phrase",
                        library.edition.sampleCitation to "Citation",
                    ),
                ) { (sample, kind) ->
                    Rule()
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            focus.clearFocus()
                            update(sample)
                        }.padding(horizontal = margin, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(kind, style = fonts.labelMedium, color = colors.secondary)
                            Text(sample, style = fonts.titleLarge, color = colors.primary)
                        }
                        Glyph(Symbol.Arrow, color = colors.primary, size = 20.dp)
                    }
                }
            } else if (results.count == 0) {
                item {
                    ScreenTitle("No matches")
                    Text(
                        "Try a shorter phrase, a topic or a citation such as Amendment IV.",
                        Modifier.padding(horizontal = margin), style = fonts.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    val summary = if (results.count == 1) "1 result" else "${results.count} results"
                    Text(
                        summary,
                        Modifier.padding(horizontal = margin, vertical = 10.dp).semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                        },
                        style = fonts.labelLarge, color = colors.onSurfaceVariant,
                    )
                }
                results.contents?.let { index ->
                    item("index") {
                        Rule()
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Button) { browse(index) }
                                .padding(horizontal = margin, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Contents", style = fonts.labelMedium, color = colors.secondary)
                                Text(index.title, style = fonts.titleLarge, color = colors.primary)
                                Text(index.summary, style = fonts.bodyMedium)
                            }
                            Glyph(Symbol.Next, color = colors.primary, size = 20.dp)
                        }
                    }
                }
                results.citation?.let { passage ->
                    item("citation") {
                        Result("Citation match", passage, AnnotatedString(passage.text), open)
                    }
                }
                items(results.literal, key = { "text-" + it.passage.id }) { match ->
                    Result("Verbatim match", match.passage, excerpt(match), open)
                }
                items(results.related) { topic ->
                    Result("Topic match", topic.target, AnnotatedString(topic.label), open)
                }
            }
        }
    }
}

@Composable
private fun Result(kind: String, passage: Passage, preview: AnnotatedString, open: (Passage) -> Unit) {
    Rule()
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open(passage) }
            .padding(horizontal = margin, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(kind, style = fonts.labelMedium, color = colors.secondary)
            Spacer(Modifier.height(6.dp))
            Text(passage.document.title, style = fonts.titleLarge, color = colors.primary)
            Text(passage.heading, style = fonts.bodySmall, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                preview, style = fonts.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Glyph(Symbol.Next, color = colors.primary, size = 20.dp)
    }
}

@Composable
private fun excerpt(match: TextMatch): AnnotatedString {
    val body = match.passage.text
    val first = match.range.first
    val last = match.range.last + 1
    val from = if (first <= 32) 0 else body.indexOf(' ', first - 32).let {
        if (it in 0 until first) it + 1 else first
    }
    val emphasis = SpanStyle(
        background = colors.secondaryContainer, color = colors.onSecondaryContainer,
        fontWeight = FontWeight.Bold,
    )
    return buildAnnotatedString {
        if (from > 0) append("…")
        append(body.substring(from, first))
        withStyle(emphasis) { append(body.substring(first, last)) }
        append(body.substring(last))
    }
}
