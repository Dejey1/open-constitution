package io.github.dejey1.openconstitution.library

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class CollectionTest {
    private val library = Library.load { File(System.getProperty("library.dir"), it).inputStream() }

    private fun children(id: String) = library.entries(requireNotNull(library.index(id)))
    private fun passages(id: String) = library.inDocument(library.documents.single { it.id == id })
    private fun reference(file: String) = checkNotNull(javaClass.getResourceAsStream("/$file.tsv"))
        .bufferedReader().use { it.readLines() }

    @Test fun preambleAndSevenArticlesIncludeEveryClauseInOrder() {
        assertEquals(
            listOf("preamble") + (1..7).map { "art-$it" } + "signatures",
            children("constitution").map { it.id },
        )
        assertEquals("preamble", library.search.lookup("U.S. Const. pmbl.")?.id)
        assertEquals("preamble", library.search.find("We the People").literal.single().passage.id)
        val clauses = listOf(
            listOf(1, 5, 7, 2, 4, 2, 3, 18, 8, 3),
            listOf(8, 3, 1, 1), listOf(1, 3, 2), listOf(1, 3, 2, 1),
        )
        for ((index, counts) in clauses.withIndex()) {
            val id = "art-${index + 1}"
            assertEquals(counts.indices.map { "$id-s${it + 1}" }, children(id).map { it.id })
            assertEquals(counts, children(id).map { passages(it.id).size })
        }
        assertEquals(listOf(1, 3, 1), (5..7).map { passages("art-$it").size })
        assertEquals(84, library.passages.count { it.id.startsWith("art-") })
    }

    @Test fun billOfRightsIsAnIndexOfTheSameTenDocuments() {
        val all = children("amendments")
        val rights = children("bill-of-rights")
        assertEquals((1..27).map { "amend-$it" }, all.map { it.id })
        assertEquals(10, rights.size)
        rights.forEachIndexed { i, entry ->
            assertSame(all[i], entry)
            val amendment = entry as Document
            assertEquals("rights", amendment.source.id)
            assertEquals("December 15, 1791", amendment.ratified)
            assertEquals("amend-${i + 1}-p1", library.inDocument(amendment).single().id)
        }
        val tenth = rights.last() as Document
        assertNull(library.next(tenth, library.index("bill-of-rights")))
        assertEquals("amend-11-p1", library.next(tenth, library.index("amendments"))!!.id)
        assertEquals("bill-of-rights", library.search.find("Bill of Rights").contents?.id)
        assertEquals(0, library.search.find("Article the first...").count)
        assertEquals(listOf("amend-1-p1"),
            library.search.find("“freedom of speech”").literal.map { it.passage.id })
        assertEquals(listOf(1, 1, 2, 5, 2, 1, 3, 3, 2, 6, 3, 2, 2, 2, 4, 2, 1),
            all.drop(10).map { passages(it.id).size })
    }

    @Test fun continuousReadingReachesEachSectionAndStopsAtTheCollectionBoundary() {
        val constitution = library.documents.takeWhile { it.source.id == "constitution" }
        val amendments = library.documents.filter { it.ratified != null }
        val declaration = library.documents.takeLast(2)
        for ((parent, sequence) in listOf(
            library.index("constitution") to constitution,
            library.index("amendments") to amendments,
            library.index("bill-of-rights") to amendments.take(10),
            null to declaration,
        )) {
            for ((from, to) in sequence.zipWithNext()) {
                assertSame(library.inDocument(to).first(), library.next(from, parent))
            }
            assertNull(library.next(sequence.last(), parent))
        }
        assertEquals("art-2-s1-c1", library.next(passages("art-1-s10").first().document,
            library.index("art-1"))?.id)
    }

    @Test fun bothSignerListsPreserveStateHeadingsOrderAndSplitDelegations() {
        val constitution = passages("signatures")
        assertEquals(listOf("sign-corrections", "sign-attest", "sign-convention", "sign-president"),
            constitution.take(4).map { it.id })
        // The president signed separately and his second line describes his role.
        assertEquals(2, constitution[3].text.lines().size)
        assertEquals(39, 1 + constitution.drop(4).sumOf { it.text.lines().size })
        val declaration = passages("declaration-signatures")
        assertEquals(56, declaration.sumOf { it.text.lines().size })
        assertEquals(13, declaration.map { it.heading.substringBefore(" (") }.distinct().size)
        assertEquals(reference("signers"), (constitution.drop(4) + declaration).map {
            "${it.id}\t${it.heading.removeSuffix(" (continued)")}\t${it.text.lines().size}"
        })
        assertEquals(listOf("sign-ct", "decl-sign-ct"),
            library.search.find("Roger Sherman").literal.map { it.passage.id })
        assertEquals("decl-sign-nh-2", library.search.find("Matthew Thornton").literal.single().passage.id)
        assertNotEquals(library.passage("decl-sign-ma").citation, library.passage("decl-sign-ma-2").citation)
    }

    @Test fun declarationIncludesDatelineAllParagraphsAndJumps() {
        val declaration = passages("declaration")
        assertEquals(listOf("decl-dateline") + (1..32).map { "decl-p$it" }, declaration.map { it.id })
        assertEquals("decl-p2", library.search.find("all men are created equal").literal.single().passage.id)
        assertEquals("decl-p32", library.search.find("sacred Honor").literal.single().passage.id)
        assertEquals(listOf("decl-p3", "decl-p30", "decl-sign-ga"),
            library.jumpsFor(declaration.first().document).map { it.target.id })
        assertEquals("decl-sign-ga", library.next(declaration.last().document, null)?.id)
    }

    @Test fun archivesMarkersAreVerifiableButDoNotEnterSearchOrQuotes() {
        val raw = File(System.getProperty("library.dir"), "passages.tsv").readLines().drop(1)
            .associate { it.substringBefore('\t') to it.substringAfterLast('\t') }
        for (line in reference("annotated")) {
            val (id, expected) = line.split('\t')
            val source = raw.getValue(id)
            val hash = MessageDigest.getInstance("SHA-256").digest(source.toByteArray())
                .joinToString("") { "%02x".format(it) }
            assertEquals(expected, hash)
            val words = library.passage(id).quote(cite = false)
            assertEquals(source.filterNot { it in "[]*" }, words)
            assertTrue(library.passage(id).quote().startsWith("$words\n\n— "))
        }
        assertTrue(library.search.find("]*").literal.isEmpty())
        assertTrue(library.search.find("Superseded by").literal.isEmpty())
    }

    @Test fun preciseTitlesDoNotRepeatTheSamePassageAsATopic() {
        for (query in listOf("Preamble", "Seventeenth Amendment", "Eighteenth Amendment", "Twenty-first Amendment")) {
            val result = library.search.find(query)
            assertNotNull(result.citation)
            assertTrue(result.related.isEmpty())
        }
        assertEquals("amend-18-s1", library.search.find("eighteen").related.single().target.id)
    }

    @Test fun searchPreservesOffsetsAcrossBreaksAndNonbreakingSpaces() {
        for ((id, phrase) in listOf(
            "amend-23-s1" to "direct: A number", "amend-25-s4" to "Acting President. Thereafter",
            "art-4-s4-c1" to "convened) against", "sign-ct" to "Johnson Roger Sherman",
        )) {
            val hit = library.search.find(phrase).literal.single()
            assertEquals(id, hit.passage.id)
            assertEquals(phrase, hit.passage.text.substring(hit.range).replace(Regex("[\\s\\u00a0]+"), " "))
        }
        for (id in listOf("amend-23-s1", "amend-25-s4")) {
            val section = library.passage(id)
            assertEquals(2, section.text.split("\n\n").size)
            assertEquals(section.text, section.quote(cite = false))
        }
    }

    @Test fun everyChangeOpensItsCounterpartAndReturnsToTheRightPassage() {
        val pairs = mapOf(
            "art-1-s2-c3" to "amend-14-s2", "art-1-s3-c1" to "amend-17-p1",
            "art-1-s3-c2" to "amend-17-p2", "art-1-s4-c2" to "amend-20-s2",
            "art-1-s9-c4" to "amend-16-p1", "art-2-s1-c3" to "amend-12-p1",
            "art-2-s1-c6" to "amend-25-s1", "art-3-s2-c1" to "amend-11-p1",
            "art-4-s2-c3" to "amend-13-s1", "amend-12-p1" to "amend-20-s3",
            "amend-14-s2" to "amend-26-s1", "amend-18-s1" to "amend-21-s1",
        )
        for ((from, to) in pairs) {
            val original = library.passage(from)
            val linked = library.linksFor(original).single { it.target.id == to }
            assertTrue(library.linksFor(linked.target).any { it.target.id == from })
        }
        val all = library.passages.flatMap(library::linksFor)
        assertEquals(26, all.size) // Twelve pairs plus the repeal link on sections 2 and 3.
        assertEquals(7, all.count { it.scope == Scope.Span && it.marked != null })
        assertEquals(3, all.count { it.scope == Scope.Clause && it.marked == null })
        assertTrue(all.filter { it.scope == Scope.Document }.all { it.target.id == "amend-21-s1" })
    }
}
