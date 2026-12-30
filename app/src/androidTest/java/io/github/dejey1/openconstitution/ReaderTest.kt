package io.github.dejey1.openconstitution

import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.KeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.dejey1.openconstitution.library.Contents
import io.github.dejey1.openconstitution.library.Document
import io.github.dejey1.openconstitution.library.Library
import io.github.dejey1.openconstitution.ui.shareIntent
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Run on a disposable emulator. These tests use the actual activity and private preferences. */
class ReaderTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun tab(name: String) {
        ui.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .performClick()
    }

    private fun search(query: String) {
        tab("Search")
        ui.onNodeWithTag("query").performTextReplacement(query)
        ui.onNodeWithTag("query").performImeAction()
        ui.waitForIdle()
    }

    private fun browse(vararg ids: String) {
        for (id in ids) {
            val tag = "entry-$id"
            ui.onNodeWithTag("contents").performScrollToNode(hasTestTag(tag))
            ui.onNodeWithTag(tag).assertIsDisplayed().performClick()
        }
    }

    private fun back() {
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        ui.waitForIdle()
    }

    private fun scrollValue(tag: String) = ui.onNodeWithTag(tag).fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange].value()

    @Test fun prohibitionIsATopicAndBackRestoresTheQuery() {
        search("Prohibition")
        ui.onNodeWithText("Verbatim match").assertDoesNotExist()
        ui.onNode(hasText("Topic match") and hasText("Amendment XVIII")).performClick()
        ui.onNodeWithText("Ratified January 16, 1919").assertExists()
        ui.onNodeWithTag("link-amend-18-s1-amend-21-s1")
            .assertTextContains("Repealed by Amendment XXI").performScrollTo().performClick()
        ui.onNodeWithText("Ratified December 5, 1933").assertExists()
        ui.onNodeWithText("Repeals Amendment XVIII").assertExists()
        ui.onNodeWithTag("text-amend-21-s1").assertExists()
        back()
        ui.onNodeWithText("Amendment XVIII").assertExists()
        back()
        ui.onNodeWithTag("query").assertTextContains("Prohibition")
        ui.onNode(hasText("Topic match") and hasText("Amendment XVIII")).assertIsDisplayed()
    }

    @Test fun aQuotedPhraseAndACitationHaveDistinctResults() {
        search("“intoxicating liquors”")
        ui.onNode(hasText("Verbatim match") and hasText("Amendment XVIII")).assertIsDisplayed()
        ui.onNodeWithText("Topic match").assertDoesNotExist()
        ui.onNodeWithTag("query").performTextReplacement("Art. I, § 3, cl. 2")
        ui.onNodeWithTag("query").performImeAction()
        ui.onNode(hasText("Citation match") and hasText("Clause 2")).performClick()
        ui.onNodeWithText("Article I, Section 3").assertIsDisplayed()
        ui.onNodeWithText("Clause 2").assertIsDisplayed()
        ui.onNodeWithText("Vacancies changed by Amendment XVII").assertIsDisplayed()
        back()
        ui.onNodeWithTag("query").assertTextContains("Art. I, § 3, cl. 2")
    }

    @Test fun backRestoresTwoIndependentNonzeroScrollPositions() {
        search("the")
        val match = hasText("Amendment XVIII") and hasText("Section 1")
        val library = Library.load { instrumentation.targetContext.assets.open("library/$it") }
        val position = library.search.find("the").literal.indexOfFirst { it.passage.id == "amend-18-s1" }
        assertTrue(position > 50)
        ui.onNodeWithTag("results").performScrollToIndex(position + 1)
        val resultOffset = scrollValue("results")
        // The Compose root can move by a status bar inset on recreation. Compare
        // the pixels actually visible in the window as well as both list offsets.
        val resultBounds = ui.onNode(match).fetchSemanticsNode().boundsInWindow
        assertTrue(resultOffset > 0)
        ui.onNode(match).performClick()
        ui.onNodeWithText("Amendment XVIII").assertExists()
        ui.onNodeWithTag("reader").performScrollToIndex(2)
        val sectionTwo = ui.onNodeWithTag("link-amend-18-s2-amend-21-s1")
        sectionTwo.performScrollTo().assertIsDisplayed()
        val readingOffset = scrollValue("reader")
        val readingBounds = sectionTwo.fetchSemanticsNode().boundsInWindow
        assertTrue(readingOffset > 0)
        sectionTwo.performTouchInput { click() }
        ui.onNodeWithText("Amendment XXI").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Amendment XXI").assertExists()
        back()
        ui.onNodeWithText("Amendment XVIII").assertExists()
        assertEquals(readingBounds, sectionTwo.fetchSemanticsNode().boundsInWindow)
        assertEquals(readingOffset, scrollValue("reader"), 0.01f)
        back()
        ui.onNodeWithTag("query").assertTextContains("the")
        ui.onNode(match).assertIsDisplayed()
        assertEquals(resultBounds, ui.onNode(match).fetchSemanticsNode().boundsInWindow)
        assertEquals(resultOffset, scrollValue("results"), 0.01f)
    }

    @Test fun bookmarksSurviveRecreationAndCanBeRemoved() {
        browse("amendments", "amend-18")
        val title = "Amendment XVIII, Section 1"
        ui.onNodeWithContentDescription("Save $title").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        tab("Saved")
        ui.onNodeWithText(title).assertExists().performClick()
        ui.onNodeWithContentDescription("Remove $title from Saved").assertExists()
        back()
        ui.onNodeWithContentDescription("Remove $title from Saved").performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText(title).assertDoesNotExist()
        ui.onNodeWithText("No saved passages").assertExists()
    }

    @Test fun selectedWordsAndPlainTextReachTheClipboardWithoutEditorialNotes() {
        browse("amendments", "amend-21")
        val id = "amend-21-s1"
        val text = ui.onNodeWithTag("text-$id")
        val passage = text.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        val words = "hereby repealed"
        val index = passage.indexOf(words)
        val selected = TextRange(index, index + words.length)
        val cited = "$words\n\n— U.S. Const. amend. XXI, § 1"
        for (cite in listOf(true, false)) {
            text.performTextInputSelection(selected)
            ui.onNodeWithTag("quote-$id").performClick()
            if (!cite) ui.onNodeWithText("Include citation").assertIsDisplayed().performClick()
            val expected = if (cite) cited else words
            ui.onNodeWithTag("quotePreview").assertTextEquals(expected)
            ui.onNodeWithText("Copy").assertIsDisplayed().performClick()
            ui.waitForIdle()
            ui.runOnIdle {
                val clipboard = ui.activity.getSystemService(ClipboardManager::class.java)
                assertEquals(expected, clipboard.primaryClip!!.getItemAt(0).text.toString())
                val intent = shareIntent(expected)
                assertEquals(Intent.ACTION_SEND, intent.action)
                assertEquals("text/plain", intent.type)
                assertEquals(expected, intent.getStringExtra(Intent.EXTRA_TEXT))
            }
        }
    }

    @Test fun longQuoteKeepsControlsVisibleAndExcludesArchivesFootnotes() {
        search("Amendment XII")
        ui.onNode(hasText("Citation match") and hasText("Amendment XII")).performClick()
        ui.onNodeWithTag("quote-amend-12-p1").performScrollTo().performClick()
        val preview = ui.onNodeWithTag("quotePreview")
        val words = preview.fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        assertTrue(words.length > 2_300)
        assertFalse(words.any { it in "[]*" })
        assertTrue(words.endsWith("\n\n— U.S. Const. amend. XII"))
        ui.onNodeWithText("Copy").assertIsDisplayed()
        ui.onNodeWithText("Share").assertIsDisplayed()
        preview.performTouchInput { swipeUp() }
        ui.onNodeWithText("Include citation").assertIsDisplayed().performClick()
        preview.assertTextEquals(words.substringBeforeLast("\n\n— "))
        ui.onNodeWithText("Copy").assertIsDisplayed()
        ui.onNodeWithText("Share").assertIsDisplayed()
    }

    @Test fun eachDisplayedTranscriptMatchesTheIndependentFingerprints() {
        val reference = instrumentation.context.assets.open("reference.tsv").bufferedReader()
            .use { it.readLines() }.associate { it.substringBefore('\t') to it.substringAfter('\t') }
        val library = Library.load { instrumentation.targetContext.assets.open("library/$it") }
        val displayed = mutableMapOf<String, String>()
        fun verifyDocument(doc: Document) {
            doc.ratified?.let { ui.onNodeWithText("Ratified $it").assertExists() }
            for (passage in library.inDocument(doc)) {
                ui.onNodeWithTag("reader").performScrollToIndex(passage.number)
                val node = ui.onNodeWithTag("text-${passage.id}").assertIsDisplayed()
                val body = node.fetchSemanticsNode().config[SemanticsProperties.EditableText]
                val underlined = body.spanStyles
                    .filter { it.item.textDecoration == TextDecoration.Underline }
                    .map { it.start until it.end }
                assertEquals(passage.id, library.linksFor(passage).mapNotNull { it.marked }, underlined)
                displayed[passage.id] = MessageDigest.getInstance("SHA-256").digest(body.text.toByteArray())
                    .joinToString("") { "%02x".format(it) }
            }
        }
        fun walk(index: Contents) {
            for ((position, entry) in library.entries(index).withIndex()) {
                // The shortcut is tested separately. Visit each original document once.
                if (entry.id == "bill-of-rights") continue
                ui.onNodeWithTag("contents").performScrollToIndex(position + 1)
                ui.onNodeWithTag("entry-${entry.id}").assertIsDisplayed().performClick()
                when (entry) {
                    is Contents -> walk(entry)
                    is Document -> {
                        verifyDocument(entry)
                        for (jump in library.jumpsFor(entry).filter { it.target.document != entry }) {
                            ui.onNodeWithTag("reader").performScrollToIndex(0)
                            ui.onNodeWithTag("jump-${jump.target.id}").performScrollTo().performClick()
                            verifyDocument(jump.target.document)
                            back()
                        }
                    }
                }
                back()
            }
        }
        walk(library.home)
        assertEquals(201, displayed.size)
        assertEquals(reference, displayed)
    }

    @Test fun senateLinksGoToTheRightParagraphAndNeverSayRepealed() {
        browse("constitution", "art-1", "art-1-s3")
        ui.onNodeWithText("Repealed", substring = true).assertDoesNotExist()
        ui.onNodeWithText("Changed by Amendment XVII").performScrollTo().performClick()
        ui.onNodeWithText("Paragraph 1").assertIsDisplayed()
        ui.onNodeWithText("Changes Article I, Section 3, Clause 1").performScrollTo().performClick()
        ui.onNodeWithTag("reader").performScrollToIndex(2)
        ui.onNodeWithText("Vacancies changed by Amendment XVII").performScrollTo().performClick()
        ui.onNodeWithText("Paragraph 2").assertIsDisplayed()
        ui.onNodeWithText("Changes Article I, Section 3, Clause 2").performScrollTo().performClick()
        ui.onNodeWithText("Clause 2").assertIsDisplayed()
    }

    @Test fun billOfRightsAndAllAmendmentsShareOneBookmarkAndTenTexts() {
        browse("bill-of-rights")
        ui.onNodeWithText("Congress proposed twelve articles", substring = true).assertIsDisplayed()
        for (i in 1..10) {
            ui.onNodeWithTag("contents").performScrollToIndex(i)
            ui.onNodeWithTag("entry-amend-$i").performClick()
            ui.onNodeWithText("Ratified December 15, 1791").assertIsDisplayed()
            ui.onNodeWithTag("text-amend-$i-p1").performScrollTo().assertIsDisplayed()
            if (i == 1) ui.onNodeWithTag("save-amend-1-p1").performScrollTo().performClick()
            if (i == 10) ui.onNodeWithTag("next").assertDoesNotExist()
            back()
        }
        back()
        browse("amendments", "amend-1")
        ui.onNodeWithContentDescription("Remove Amendment I from Saved").assertExists()
        tab("Saved")
        ui.onAllNodesWithText("Amendment I").assertCountEquals(1)
        ui.onNodeWithContentDescription("Remove Amendment I from Saved").performClick()
        ui.onNodeWithText("No saved passages").assertExists()
    }

    @Test fun lookupDistinguishesAnArticleFromAnAmendmentAndTheShortcut() {
        search("Article IV")
        ui.onNode(hasText("Contents") and hasText("Article IV")).performClick()
        browse("art-4-s1")
        ui.onNodeWithTag("text-art-4-s1-c1").assertExists()
        back()
        back()
        ui.onNodeWithTag("query").performTextReplacement("Amendment IV")
        ui.onNode(hasText("Citation match") and hasText("Amendment IV")).performClick()
        ui.onNodeWithTag("text-amend-4-p1").assertExists()
        back()
        ui.onNodeWithTag("query").performTextReplacement("Bill of Rights")
        ui.onNode(hasText("Contents") and hasText("Bill of Rights")).performClick()
        browse("amend-10")
        ui.onNodeWithTag("text-amend-10-p1").assertExists()
    }

    @Test fun preambleContinuesToArticleOneAndRangeShortcutReachesTheLastAmendment() {
        browse("constitution", "preamble")
        ui.onNodeWithTag("reader").performScrollToNode(hasTestTag("next"))
        ui.onNodeWithTag("next").assertTextContains("Article I, Section 1").performClick()
        ui.onNodeWithTag("text-art-1-s1-c1").assertExists()
        back()
        ui.onNodeWithTag("next").assertIsDisplayed()
        tab("Read")
        browse("amendments")
        ui.onNodeWithContentDescription("Jump to Amendment XXI").performScrollTo().performClick()
        ui.waitForIdle()
        ui.onNodeWithTag("entry-amend-21").assertIsDisplayed()
        browse("amend-27")
        ui.onNodeWithText("Ratified May 7, 1992").assertIsDisplayed()
        ui.onNodeWithTag("text-amend-27-p1").assertExists()
        ui.onNodeWithTag("next").assertDoesNotExist()
        back()
        ui.onNodeWithTag("entry-amend-27").assertIsDisplayed()
    }

    @Test fun declarationJumpsToTheClosingParagraphsAndLastSigner() {
        browse("declaration")
        ui.onNodeWithTag("jump-decl-p30").performScrollTo().performClick()
        ui.onNodeWithTag("text-decl-p30").assertIsDisplayed()
        back()
        val signatures = ui.onNodeWithTag("jump-decl-sign-ga").performScrollTo()
        val original = signatures.fetchSemanticsNode().boundsInWindow
        signatures.performClick()
        ui.onNodeWithTag("reader").performScrollToIndex(15)
        ui.onNodeWithTag("text-decl-sign-nh-2").assertTextEquals("Matthew Thornton")
        ui.onNodeWithTag("quote-decl-sign-nh-2").performClick()
        ui.onNodeWithTag("quotePreview").assertTextEquals(
            "Matthew Thornton\n\n— The Declaration of Independence, signatures, New Hampshire (second group)",
        )
        ui.onNodeWithContentDescription("Close quote").performClick()
        ui.onNodeWithTag("quotePreview").assertDoesNotExist()
        // Send the system key to the reader only after the dialog window releases focus.
        ui.waitUntil(timeoutMillis = 5_000) { ui.runOnUiThread { ui.activity.hasWindowFocus() } }
        ui.onNodeWithText("Declaration signatures").assertIsDisplayed()
        back()
        ui.onNodeWithText("Declaration of Independence").assertIsDisplayed()
        assertEquals(original, signatures.fetchSemanticsNode().boundsInWindow)
        ui.onNodeWithTag("text-decl-dateline").assertExists()
    }

    @Test fun aSectionCanLinkToAnAmendmentThatWasItselfChanged() {
        browse("constitution", "art-2", "art-2-s1")
        ui.onNodeWithTag("reader").performScrollToIndex(3)
        ui.onNodeWithTag("link-art-2-s1-c3-amend-12-p1").performClick()
        ui.onNodeWithTag("link-amend-12-p1-amend-20-s3").performScrollTo().performClick()
        ui.onNodeWithTag("text-amend-20-s3").assertIsDisplayed()
        ui.onNodeWithTag("link-amend-20-s3-amend-12-p1").performClick()
        ui.onNodeWithTag("link-amend-12-p1-art-2-s1-c3").performScrollTo().performClick()
        ui.onNodeWithTag("text-art-2-s1-c3").assertIsDisplayed()
    }

    @Test fun installedAppHasNoNetworkPermissionOrBackup() {
        val app = instrumentation.targetContext
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        val allowed = "${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        assertTrue(info.requestedPermissions.orEmpty().all { it == allowed })
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test fun navigationAndPassagesExposeAccessibleNamesAndActions() {
        for (label in listOf("Read", "Search", "Saved")) {
            ui.onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
                .assertHasClickAction().assertHeightIsAtLeast(48.dp)
        }
        browse("constitution", "art-1", "art-1-s3")
        val label = "Article I, Section 3, Clause 1"
        ui.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, label)).assertExists()
        ui.onNodeWithContentDescription("Save $label").assertHasClickAction()
        ui.onNodeWithContentDescription("Quote $label").assertHasClickAction()
        ui.onNodeWithContentDescription("Changed wording. chosen by the Legislature")
            .assertHasClickAction().assertHeightIsAtLeast(48.dp)
        val transcript = ui.onNodeWithTag("text-art-1-s3-c1").fetchSemanticsNode().config
        assertTrue(transcript[SemanticsActions.CustomActions].any { it.label == "Quote Clause 1" })
        ui.onNodeWithContentDescription("About").performClick()
        ui.onNodeWithText("Text and changes").performScrollTo().assertIsDisplayed()
        back()
        ui.onNodeWithContentDescription("Quote $label").assertExists()
    }
}
