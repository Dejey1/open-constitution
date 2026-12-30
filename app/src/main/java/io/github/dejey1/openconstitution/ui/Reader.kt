package io.github.dejey1.openconstitution.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dejey1.openconstitution.ReaderSettings
import io.github.dejey1.openconstitution.library.Library
import io.github.dejey1.openconstitution.library.Link
import io.github.dejey1.openconstitution.library.Passage

@Composable
internal fun Reader(
    target: Passage,
    library: Library,
    settings: ReaderSettings,
    next: Passage?,
    open: (Passage) -> Unit,
) {
    val document = target.document
    val passages = library.inDocument(document)
    // Item zero is the introduction. The first passage opens with its date and context.
    val scroll = rememberLazyListState(if (target.number == 1) 0 else target.number)
    LazyColumn(
        Modifier.fillMaxSize().testTag("reader"),
        state = scroll,
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        item("introduction") {
            Column(Modifier.padding(horizontal = margin, vertical = 22.dp)) {
                Text(
                    document.summary, Modifier.semantics { heading() },
                    style = fonts.headlineMedium, color = colors.primary,
                )
                document.ratified?.let {
                    Spacer(Modifier.height(6.dp))
                    Text("Ratified $it", style = fonts.bodyMedium, color = colors.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Hold a word to select text.",
                    style = fonts.bodySmall, color = colors.onSurfaceVariant,
                )
                val jumps = library.jumpsFor(document)
                if (jumps.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        jumps.forEach { jump ->
                            TextButton(
                                onClick = { open(jump.target) },
                                modifier = Modifier.testTag("jump-${jump.target.id}"),
                            ) { Text(jump.label) }
                        }
                    }
                }
            }
        }
        items(passages, key = { it.id }) { passage ->
            Rule()
            val links = library.linksFor(passage)
            PassageBlock(
                passage = passage,
                saved = passage.id in settings.saved,
                toggle = { settings.toggle(passage.id) },
                links = links,
                open = open,
            )
        }
        if (next != null) item("next") {
            Rule()
            Row(
                Modifier.fillMaxWidth().testTag("next").clickable(role = Role.Button) { open(next) }
                    .padding(horizontal = margin, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Continue reading", style = fonts.labelMedium, color = colors.secondary)
                    Text(next.document.title, style = fonts.titleLarge, color = colors.primary)
                }
                Glyph(Symbol.Next, color = colors.primary, size = 20.dp)
            }
        }
    }
}

@Composable
internal fun ChangeLink(link: Link, passage: Passage, open: (Passage) -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
    ) {
        Row(
            Modifier.testTag("link-${passage.id}-${link.target.id}")
                .clickable(role = Role.Button) { open(link.target) }
                .heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(link.label, style = fonts.labelLarge)
                if (link.marked != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "See the underlined wording",
                        Modifier.clearAndSetSemantics {
                            contentDescription = "Changed wording. " + passage.text.substring(link.marked)
                        },
                        style = fonts.bodySmall,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Glyph(Symbol.Arrow, size = 20.dp)
        }
    }
}

@Composable
internal fun Bookmark(saved: Boolean, passage: Passage, toggle: () -> Unit) {
    IconButton(onClick = toggle, modifier = Modifier.testTag("save-${passage.id}")) {
        Glyph(
            if (saved) Symbol.Saved else Symbol.Bookmark,
            if (saved) "Remove ${passage.label} from Saved" else "Save ${passage.label}",
            colors.primary,
        )
    }
}
