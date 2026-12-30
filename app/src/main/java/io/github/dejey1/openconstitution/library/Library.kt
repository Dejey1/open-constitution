package io.github.dejey1.openconstitution.library

import java.io.InputStream
import java.util.Properties

data class Edition(
    val title: String,
    val summary: String,
    val coverage: String,
    val sampleTopic: String,
    val samplePhrase: String,
    val sampleCitation: String,
)

data class Source(val id: String, val title: String, val url: String, val retrieved: String)

enum class UnitName(val abbreviation: String) {
    Clause("cl."), Paragraph("para."), Section("§")
}

data class Document(
    val id: String,
    val title: String,
    val summary: String,
    val unit: UnitName,
    val citation: String,
    val source: Source,
    val ratified: String?,
)

data class Passage(val id: String, val document: Document, val number: Int, val text: String) {
    val heading = "${document.unit} $number"
    val label = "${document.title}, $heading"
    val citation = "${document.citation}, ${document.unit.abbreviation} $number"

    /** Offsets always refer to the unmodified transcript, even for a backwards selection. */
    fun quote(start: Int = 0, end: Int = text.length, cite: Boolean = true): String {
        val words = text.substring(minOf(start, end), maxOf(start, end))
        require(words.isNotBlank())
        return if (cite) "$words\n\n— $citation" else words
    }
}

data class Link(val label: String, val target: Passage, val marked: IntRange? = null)
data class Topic(val label: String, val target: Passage, val aliases: List<String>)

/** Read-only content. All files are UTF-8 TSV with a header and no escaping. */
class Library private constructor(
    val edition: Edition,
    val documents: List<Document>,
    val passages: List<Passage>,
    val topics: List<Topic>,
    private val links: Map<String, List<Link>>,
) {
    val sources = documents.map { it.source }.distinct()
    private val byId = passages.associateBy { it.id }
    private val byDocument = passages.groupBy { it.document.id }
    val search = SearchIndex(passages, topics)

    fun passage(id: String): Passage = byId.getValue(id)
    fun inDocument(document: Document): List<Passage> = byDocument.getValue(document.id)

    // A document-wide change follows every section. A partial change belongs to one passage.
    fun linksFor(passage: Passage): List<Link> =
        links[passage.document.id].orEmpty() + links[passage.id].orEmpty()

    companion object {
        fun load(open: (String) -> InputStream): Library {
            val properties = Properties()
            open("edition.properties").bufferedReader(Charsets.UTF_8).use { properties.load(it) }
            fun property(key: String) = requireNotNull(properties.getProperty(key)) { "Missing $key" }
            val edition = Edition(
                property("title"), property("summary"), property("coverage"),
                property("sample.topic"), property("sample.phrase"), property("sample.citation"),
            )

            fun rows(file: String, header: String): List<List<String>> {
                val lines = open("$file.tsv").bufferedReader(Charsets.UTF_8).use { it.readLines() }
                val columns = header.split(' ')
                require(lines.first().split('\t') == columns) { "Invalid header for $file" }
                return lines.drop(1).mapIndexed { index, row ->
                    row.split('\t').also { fields ->
                        require(fields.size == columns.size && fields.all { it.isNotBlank() }) {
                            "Malformed $file row ${index + 2}"
                        }
                    }
                }
            }

            val sources = rows("sources", "id title url retrieved")
                .map { (id, title, url, date) -> Source(id, title, url, date) }
                .uniqueById { it.id }
            val docs = rows("documents", "id title summary unit citation source ratified")
                .map { fields ->
                    Document(
                        fields[0], fields[1], fields[2], UnitName.valueOf(fields[3]),
                        fields[4], sources.getValue(fields[5]), fields[6].takeUnless { it == "-" },
                    )
                }.uniqueById { it.id }
            val passages = rows("passages", "id document number text")
                .map { (id, doc, number, text) -> Passage(id, docs.getValue(doc), number.toInt(), text) }
                .uniqueById { it.id }
            val byDocument = passages.values.groupBy { it.document.id }
            require(byDocument.keys == docs.keys && passages.keys.intersect(docs.keys).isEmpty())
            byDocument.values.forEach { group ->
                require(group.map { it.number } == (1..group.size).toList())
            }
            val topics = rows("topics", "label target aliases").map { (label, target, aliases) ->
                Topic(label, passages.getValue(target), aliases.split('|'))
            }

            val links = mutableMapOf<String, MutableList<Link>>()
            rows("changes", "from to marked forward backward").forEach { row ->
                val (from, to, marked, forward, backward) = row
                val target = passages.getValue(to)
                val original = byDocument[from]?.first() ?: passages.getValue(from)
                val range = if (from in docs) {
                    require(marked == "-") { "A full-document change cannot specify a range" }
                    null
                } else {
                    val start = original.text.indexOf(marked)
                    require(start >= 0 && start == original.text.lastIndexOf(marked)) {
                        "Missing or ambiguous change in $from"
                    }
                    require(marked.length < original.text.length)
                    start until start + marked.length
                }
                links.getOrPut(from) { mutableListOf() }.add(Link(forward, target, range))
                links.getOrPut(to) { mutableListOf() }.add(Link(backward, original))
            }
            return Library(edition, docs.values.toList(), passages.values.toList(), topics, links)
        }

        private fun <T> List<T>.uniqueById(id: (T) -> String): Map<String, T> =
            associateBy(id).also { require(it.size == size) { "Duplicate identifier" } }
    }
}
