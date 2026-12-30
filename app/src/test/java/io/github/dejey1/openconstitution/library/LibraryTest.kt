package io.github.dejey1.openconstitution.library

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class LibraryTest {
    private val library = Library.load { File(System.getProperty("library.dir"), it).inputStream() }
    private fun reference(name: String) = checkNotNull(javaClass.getResourceAsStream("/$name.tsv"))
        .bufferedReader().use { it.readLines() }

    @Test fun allPassagesMatchIndependentArchivesReferenceInOrder() {
        val fingerprints = reference("reference")
        assertEquals(201, fingerprints.size)
        assertEquals(fingerprints, library.passages.map { passage ->
            val hash = MessageDigest.getInstance("SHA-256").digest(passage.text.toByteArray())
                .joinToString("") { "%02x".format(it) }
            "${passage.id}\t$hash"
        })
    }

    @Test fun sourceAndDateAreDistinctFromHistoricalText() {
        val amendments = library.documents.filter { it.ratified != null }
        assertEquals((1..27).map { "amend-$it" }, amendments.map { it.id })
        assertEquals(reference("ratification"), amendments.mapIndexed { i, doc -> "${i + 1}\t${doc.ratified}" })
        assertEquals(4, library.sources.size)
        library.sources.forEach {
            assertEquals("2026-12-30", it.retrieved)
            assertTrue(it.url.startsWith("https://www.archives.gov/founding-docs/"))
        }
    }

    @Test fun fullRepealGoesToSectionOneFromEverySectionAndLinksBack() {
        for (i in 1..3) {
            val link = library.linksFor(library.passage("amend-18-s$i")).single()
            assertEquals("Repealed by Amendment XXI", link.label)
            assertNull(link.marked)
            assertEquals("amend-21-s1", link.target.id)
            assertEquals("amend-18-s1", library.linksFor(link.target).single().target.id)
        }
    }

    @Test fun onlyTheTwoArchivesLinkSpansAreMarkedInArticleOneSectionThree() {
        val clauses = library.inDocument(library.passage("art-1-s3-c1").document)
        val first = clauses[0]
        val second = clauses[1]
        assertEquals("chosen by the Legislature", first.text.substring(library.linksFor(first).single().marked!!))
        val vacancy = library.linksFor(second).single().marked!!
        assertEquals(second.text.indexOf("and if Vacancies"), vacancy.first)
        assertEquals(second.text.lastIndex, vacancy.last)
        for (i in 1..2) {
            val link = library.linksFor(clauses[i - 1]).single()
            assertFalse(link.label.contains("repeal", ignoreCase = true))
            assertEquals("amend-17-p$i", link.target.id)
            assertEquals(clauses[i - 1], library.linksFor(link.target).single().target)
        }
        assertTrue(clauses.drop(2).all { library.linksFor(it).isEmpty() })
    }

    @Test fun badIdsAndUnanchoredChangesFailInsteadOfSilentlyMisleadingReaders() {
        fun damaged(filename: String, old: String, replacement: String) = Library.load { file ->
            val data = File(System.getProperty("library.dir"), file).readText()
            (if (file == filename) data.replaceFirst(old, replacement) else data).byteInputStream()
        }
        assertThrows(NoSuchElementException::class.java) {
            damaged("changes.tsv", "amend-21-s1", "missing")
        }
        assertThrows(IllegalArgumentException::class.java) {
            damaged("changes.tsv", "chosen by the Legislature", "missing words")
        }
        assertThrows(IllegalArgumentException::class.java) {
            damaged("passages.tsv", "amend-21-s1", "amend-18-s1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            damaged("markers.tsv", "1466", "1467")
        }
        assertThrows(IllegalArgumentException::class.java) {
            damaged("contents.tsv", "preamble|art-1", "home|art-1")
        }
    }

    @Test fun prohibitionIsOnlyATopicButWordsInTheBodyAreVerbatim() {
        val hit = library.search.find("  PROHIBITION ")
        assertTrue(hit.literal.isEmpty())
        assertEquals(listOf("amend-18-s1", "amend-21-s1"), hit.related.map { it.target.id })
        assertEquals(0, library.search.find("\"prohibition\"").count)
        val literal = library.search.find("Intoxicating   LIQUORS").literal
        assertEquals(listOf("amend-18-s1", "amend-21-s2"), literal.map { it.passage.id })
        literal.forEach { assertEquals("intoxicating liquors", it.passage.text.substring(it.range)) }
        assertTrue(library.search.find("senate").related.isNotEmpty())
        assertTrue(library.search.find("“senate”").related.isEmpty())
        assertEquals(0, library.search.find("Ratified April 8").count)
        assertEquals(0, library.search.find("   ").count)
    }

    @Test fun theBundledExamplesResolveAsAdvertised() {
        val edition = library.edition
        val topic = library.search.find(edition.sampleTopic)
        assertTrue(topic.literal.isEmpty() && topic.related.isNotEmpty())
        val phrase = library.search.find("“${edition.samplePhrase}”")
        assertTrue(phrase.literal.isNotEmpty() && phrase.related.isEmpty())
        assertNotNull(library.search.lookup(edition.sampleCitation))
    }

    @Test fun citationsRoundTripAndNeverSubstituteADifferentKindOfDocument() {
        val search = library.search
        library.passages.forEach {
            assertEquals(it, search.lookup(it.citation))
            assertEquals(it, search.lookup(it.label))
        }
        assertEquals("art-1-s3-c1", search.lookup("art. I § 3")?.id)
        assertEquals("art-1-s3-c2", search.lookup("ARTICLE 1 section 3 cl.2")?.id)
        assertEquals("amend-21-s1", search.find("Amendment XXI, Section 1").citation?.id)
        assertEquals("amend-21-s2", search.lookup("amend 21 §2")?.id)
        assertEquals("amend-18-s1", search.lookup("18th Amendment")?.id)
        assertEquals("art-4", search.find("Article IV").contents?.id)
        assertEquals("art-4-s3-c2", search.lookup("Art. IV § 3 cl 2")?.id)
        assertEquals("amend-4-p1", search.lookup("Amendment IV")?.id)
        assertEquals("amend-4-p1", search.lookup("Fourth Amendment")?.id)
        assertEquals("amend-27-p1", search.lookup("Twenty-seventh Amendment")?.id)
        assertEquals("amend-25-s4", search.lookup("25th Amendment, Section 4")?.id)
        assertEquals("art-6-c2", search.lookup("Article VI, Clause 2")?.id)
        assertEquals("decl-p2", search.lookup("Declaration of Independence, ¶ 2")?.id)
        assertNull(search.lookup("Article VI, § 2"))
        assertNull(search.lookup("Article XVII"))
        assertNull(search.lookup("Amendment XVII, Section 1"))
        assertNull(search.lookup("Amendment XVIII, Section 4"))
    }

    @Test fun selectionsCopyOnlyThoseCharactersAndTheCorrectUnit() {
        val passage = library.passage("amend-21-s1")
        val words = "hereby repealed."
        val start = passage.text.indexOf(words)
        assertEquals(words, passage.quote(start, passage.text.length, cite = false))
        assertEquals("$words\n\n— U.S. Const. amend. XXI, § 1", passage.quote(passage.text.length, start))
        assertEquals("U.S. Const. art. I, § 3, cl. 2", library.passage("art-1-s3-c2").citation)
        assertEquals("U.S. Const. amend. XVII, para. 1", library.passage("amend-17-p1").citation)
        assertEquals("U.S. Const. pmbl.", library.passage("preamble").citation)
        assertEquals("U.S. Const. art. V", library.passage("art-5-c1").citation)
        assertEquals("U.S. Const. amend. I", library.passage("amend-1-p1").citation)
        assertEquals("The Declaration of Independence, para. 2", library.passage("decl-p2").citation)
        assertThrows(IllegalArgumentException::class.java) { passage.quote(3, 3) }
        library.passages.forEach {
            assertEquals(it.text, it.quote(cite = false))
            assertEquals(it.text + "\n\n— " + it.citation, it.quote())
        }
    }
}
