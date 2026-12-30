package io.github.dejey1.openconstitution.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.contextmenu.modifier.filterTextContextMenuComponents
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.dejey1.openconstitution.library.Link
import io.github.dejey1.openconstitution.library.Passage

private enum class QuoteAction(val label: String, val cite: Boolean, val share: Boolean) {
    Copy("Copy with citation", true, false),
    Share("Share with citation", true, true),
    CopyPlain("Copy plain text", false, false),
    SharePlain("Share plain text", false, true),
}

internal fun shareIntent(text: String) = Intent(Intent.ACTION_SEND)
    .setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)

private fun deliver(context: Context, text: String, share: Boolean) {
    if (share) {
        context.startActivity(Intent.createChooser(shareIntent(text), null))
    } else {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("Open Constitution", text))
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun PassageBlock(
    passage: Passage,
    saved: Boolean,
    toggle: () -> Unit,
    links: List<Link>,
    open: (Passage) -> Unit,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var selection by remember { mutableStateOf(TextRange.Zero) }
    var preview by remember { mutableStateOf<TextRange?>(null) }
    val full = TextRange(0, passage.text.length)
    fun selectedOrFull(): TextRange = if (selection.collapsed) full else selection
    fun send(range: TextRange, cite: Boolean, share: Boolean) {
        if (passage.text.substring(range.min, range.max).isBlank()) return
        val output = passage.quote(range.start, range.end, cite)
        preview = null
        selection = TextRange.Zero
        focus.clearFocus(force = true)
        deliver(context, output, share)
    }

    val underline = SpanStyle(
        background = colors.secondaryContainer,
        color = colors.onSecondaryContainer,
        textDecoration = TextDecoration.Underline,
    )
    val transcript = remember(passage, links, underline) {
        buildAnnotatedString {
            append(passage.text)
            links.mapNotNull { it.marked }.forEach { addStyle(underline, it.first, it.last + 1) }
        }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        val stacked = LocalDensity.current.fontScale >= 1.35f &&
            LocalWindowInfo.current.containerDpSize.width < 400.dp
        if (stacked) {
            Text(
                passage.heading,
                Modifier.padding(start = margin, end = margin, top = 12.dp).semantics { heading() },
                style = fonts.titleMedium, color = colors.primary,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(
                start = margin, end = 10.dp, top = if (stacked) 0.dp else 6.dp, bottom = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (stacked) Spacer(Modifier.weight(1f)) else Text(
                passage.heading, Modifier.weight(1f).semantics { heading() },
                style = fonts.titleMedium, color = colors.primary,
            )
            TextButton(
                onClick = { preview = selectedOrFull() },
                modifier = Modifier.testTag("quote-${passage.id}"),
            ) {
                if (LocalDensity.current.fontScale < 1.5f) {
                    Glyph(Symbol.Quote, size = 19.dp)
                    Spacer(Modifier.width(5.dp))
                }
                Text("Quote", Modifier.clearAndSetSemantics {
                    contentDescription = "Quote ${passage.label}"
                })
            }
            Bookmark(saved, passage, toggle)
        }
        Column(Modifier.padding(horizontal = margin)) {
            links.forEach { ChangeLink(it, passage, open) }
            // Only the exact transcript is selectable. Styling never changes character offsets.
            BasicTextField(
                value = TextFieldValue(transcript, selection),
                onValueChange = {
                    val range = it.selection
                    selection = if (passage.text.substring(range.min, range.max).isBlank()) {
                        TextRange(range.start)
                    } else range
                },
                readOnly = true,
                textStyle = transcriptStyle.copy(color = colors.onSurface),
                modifier = Modifier.fillMaxWidth().testTag("text-${passage.id}")
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction("Quote ${passage.heading}") {
                                preview = selectedOrFull()
                                true
                            },
                        )
                    }
                    .filterTextContextMenuComponents {
                        it.key is QuoteAction || it.key == TextContextMenuKeys.SelectAllKey
                    }
                    .appendTextContextMenuComponents {
                        if (!selection.collapsed) {
                            QuoteAction.entries.forEach { action ->
                                item(key = action, label = action.label) {
                                    val selected = selection
                                    close()
                                    send(selected, action.cite, action.share)
                                }
                            }
                        }
                    },
            )
        }
    }
    preview?.let { range ->
        QuoteDialog(
            passage, range,
            dismiss = { preview = null },
            send = { cite, share -> send(range, cite, share) },
        )
    }
}

@Composable
private fun QuoteDialog(
    passage: Passage,
    range: TextRange,
    dismiss: () -> Unit,
    send: (cite: Boolean, share: Boolean) -> Unit,
) {
    var cite by rememberSaveable { mutableStateOf(true) }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.padding(16.dp).widthIn(max = 480.dp).fillMaxWidth(),
            color = colors.surface,
        ) {
            BoxWithConstraints {
                // Keep actions within reach for long passages. In a short landscape
                // window, let the entire dialog scroll so controls can always be reached.
                val short = maxHeight < 380.dp
                val icons = maxWidth >= 340.dp && LocalDensity.current.fontScale < 1.5f
                val container = if (short) Modifier.verticalScroll(rememberScrollState()) else Modifier
                Column(container.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    QuoteContents(passage, range, cite, { cite = it }, short, icons, dismiss, send)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.QuoteContents(
    passage: Passage,
    range: TextRange,
    cite: Boolean,
    setCite: (Boolean) -> Unit,
    short: Boolean,
    icons: Boolean,
    dismiss: () -> Unit,
    send: (Boolean, Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (cite) "With citation" else "Plain text",
            Modifier.weight(1f).semantics { heading() }, style = fonts.titleLarge,
        )
        IconButton(onClick = dismiss) { Glyph(Symbol.Close, "Close quote") }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        passage.quote(range.start, range.end, cite),
        Modifier.testTag("quotePreview").then(
            if (short) Modifier else Modifier.weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ),
        style = transcriptStyle, color = colors.onSurface,
    )
    HorizontalDivider(Modifier.padding(top = 12.dp), color = colors.outlineVariant)
    Row(
        Modifier.fillMaxWidth().toggleable(cite, role = Role.Checkbox, onValueChange = setCite),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(cite, onCheckedChange = null, modifier = Modifier.padding(vertical = 16.dp))
        Spacer(Modifier.width(10.dp))
        Text("Include citation", style = fonts.bodyMedium)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val action = Modifier.weight(1f).heightIn(min = 48.dp)
        val padding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        Button({ send(cite, false) }, action, contentPadding = padding) {
            if (icons) {
                Glyph(Symbol.Copy, size = 18.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text("Copy")
        }
        OutlinedButton({ send(cite, true) }, action, contentPadding = padding) {
            if (icons) {
                Glyph(Symbol.Share, size = 18.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text("Share")
        }
    }
}
