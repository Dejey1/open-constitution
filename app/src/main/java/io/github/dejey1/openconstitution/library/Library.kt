package io.github.dejey1.openconstitution.library

import java.io.InputStream
import java.util.Properties

data class Edition(
    val coverage: String,
    val sampleTopic: String,
    val samplePhrase: String,
    val sampleCitation: String,
)

data class Source(val id: String, val title: String, val url: String, val retrieved: String)

sealed interface Entry {
    val id: String
    val title: String
    val summary: String
}

/** Multiple indexes can point to the same document without duplicating it in search or Saved. */
data class Contents(
    override val id: String,
    override val title: String,
    override val summary: String,
    val introduction: String?,
    val children: List<String>,
) : Entry

data class Document(
    override val id: String,
    override val title: String,
    override val summary: String,
    val citation: String,
    val source: Source,
    val ratified: String?,
) : Entry

data class Passage(
    val id: String,
    val document: Document,
    val number: Int, // Position in the reader. Only the supplied locator belongs in a citation.
    val heading: String,
    val citation: String,
    val text: String,
) {
    val label = if (heading == "Text") document.title else "${document.title}, $heading"

    /** Offsets always refer to the selectable transcript, even for a backwards selection. */
    fun quote(start: Int = 0, end: Int = text.length, cite: Boolean = true): String {
        val words = text.substring(minOf(start, end), maxOf(start, end))
        require(words.isNotBlank())
        return if (cite) "$words\n\n— $citation" else words
    }
}

enum class Scope { Span, Clause, Document, Reference }
data class Link(val label: String, val target: Passage, val scope: Scope, val marked: IntRange? = null)
data class Jump(val label: String, val target: Passage)
data class Topic(val label: String, val target: Passage, val aliases: List<String>)

/** All historical and editorial data comes from local UTF-8 assets. */
class Library private constructor(
    val edition: Edition,
    val documents: List<Document>,
    val passages: List<Passage>,
    val topics: List<Topic>,
    private val indexes: Map<String, Contents>,
    private val links: Map<String, List<Link>>,
    private val jumps: Map<String, List<Jump>>,
) {
    val home = indexes.getValue("home")
    val sources = documents.map { it.source }.distinct()
    private val byId = passages.associateBy { it.id }
    private val byDocument = passages.groupBy { it.document.id }
    private val entries = documents.associateBy { it.id } + indexes
    private val following = documents.zipWithNext().associate { (a, b) -> a.id to inDocument(b).first() }
    val search = SearchIndex(passages, topics, indexes.values.filterNot { it == home })

    fun passage(id: String): Passage = byId.getValue(id)
    fun index(id: String): Contents? = indexes[id]
    fun entries(contents: Contents): List<Entry> = contents.children.map(entries::getValue)
    fun inDocument(document: Document): List<Passage> = byDocument.getValue(document.id)
    fun jumpsFor(document: Document): List<Jump> = jumps[document.id].orEmpty()

    fun next(document: Document, parent: Contents?): Passage? {
        // Only a top-level list ends a reading sequence. Article section pickers
        // are nested, so the Preamble and successive articles stay connected.
        if (parent != null && parent.id in home.children && parent.children.last() == document.id) return null
        val next = following[document.id] ?: return null
        val bothAmendments = document.ratified != null && next.document.ratified != null
        if (!bothAmendments && document.source != next.document.source) return null
        return next
    }

    // A document-wide change follows every section. A partial change belongs to one passage.
    fun linksFor(passage: Passage): List<Link> =
        links[passage.document.id].orEmpty() + links[passage.id].orEmpty()

    companion object {
        fun load(open: (String) -> InputStream): Library {
            val properties = Properties()
            open("edition.properties").bufferedReader(Charsets.UTF_8).use { properties.load(it) }
            fun property(key: String) = requireNotNull(properties.getProperty(key)) { "Missing $key" }
            val edition = Edition(
                property("coverage"), property("sample.topic"), property("sample.phrase"),
                property("sample.citation"),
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
            val docs = rows("documents", "id title summary citation source ratified")
                .map { fields ->
                    Document(
                        fields[0], fields[1], fields[2], fields[3], sources.getValue(fields[4]),
                        fields[5].takeUnless { it == "-" },
                    )
                }.uniqueById { it.id }
            val indexes = rows("contents", "id title summary introduction children")
                .map { (id, title, summary, note, children) ->
                    Contents(id, title, summary, note.takeUnless { it == "-" }, children.split('|'))
                }.uniqueById { it.id }

            // The Archives inserts footnote markers in two transcriptions. Check every
            // literal at its recorded offset before omitting it from selection and search.
            val markers = rows("markers", "passage offset marker").groupBy { it.first() }
            val counts = mutableMapOf<String, Int>()
            val passages = rows("passages", "id document heading locator text")
                .map { (id, doc, heading, locator, raw) ->
                    val document = docs.getValue(doc)
                    val position = (counts[doc] ?: 0) + 1
                    counts[doc] = position
                    val citation = document.citation + if (locator == "-") "" else ", $locator"
                    var text = raw.replace("\\n", "\n")
                    var limit = text.length
                    for ((_, offset, marker) in markers[id].orEmpty().asReversed()) {
                        val start = offset.toInt()
                        require(marker in setOf("[", "]*", "*") && start + marker.length <= limit &&
                            text.startsWith(marker, start)) { "Bad footnote marker in $id" }
                        text = text.removeRange(start, start + marker.length)
                        limit = start
                    }
                    Passage(id, document, position, if (heading == "-") "Text" else heading, citation, text)
                }.uniqueById { it.id }
            require(counts.keys == docs.keys && markers.keys.all { it in passages })
            require(passages.keys.none { it in indexes })
            val byDocument = passages.values.groupBy { it.document.id }
            val topics = rows("topics", "label target aliases").map { (label, target, aliases) ->
                Topic(label, passages.getValue(target), aliases.split('|'))
            }
            val jumps = rows("jumps", "from target label").groupBy(
                { docs.getValue(it[0]).id },
                { Jump(it[2], passages.getValue(it[1])) },
            )
            checkContents(indexes, docs.keys, jumps)
            val links = mutableMapOf<String, MutableList<Link>>()
            rows("changes", "from to scope marked forward backward").forEach { row ->
                val (from, to, kind, marked, forward) = row
                val scope = Scope.valueOf(kind)
                val target = passages.getValue(to)
                val original = if (scope == Scope.Document) byDocument.getValue(from).first()
                    else passages.getValue(from)
                val range = if (scope == Scope.Span) {
                    val start = original.text.indexOf(marked)
                    require(marked != "-" && start >= 0 && start == original.text.lastIndexOf(marked)) {
                        "Missing or ambiguous change in $from"
                    }
                    require(marked.length < original.text.length)
                    start until start + marked.length
                } else {
                    require(marked == "-")
                    null
                }
                require(original != target)
                links.getOrPut(from) { mutableListOf() }.add(Link(forward, target, scope, range))
                links.getOrPut(to) { mutableListOf() }.add(Link(row[5], original, Scope.Reference))
            }
            return Library(edition, docs.values.toList(), passages.values.toList(), topics, indexes, links, jumps)
        }

        private fun checkContents(
            indexes: Map<String, Contents>,
            documents: Set<String>,
            jumps: Map<String, List<Jump>>,
        ) {
            require(indexes.keys.none { it in documents })
            val visited = mutableSetOf<String>()
            val path = mutableSetOf<String>()
            fun visit(id: String) {
                if (id in documents) {
                    if (visited.add(id)) jumps[id]?.forEach { visit(it.target.document.id) }
                    return
                }
                require(path.add(id)) { "Circular contents at $id" }
                if (visited.add(id)) {
                    val children = indexes.getValue(id).children
                    require(children.distinct().size == children.size)
                    children.forEach(::visit)
                }
                path.remove(id)
            }
            visit("home")
            require(visited.containsAll(indexes.keys))
            require(visited.containsAll(documents))
        }

        private fun <T> List<T>.uniqueById(id: (T) -> String): Map<String, T> =
            associateBy(id).also { require(it.size == size) { "Duplicate identifier" } }
    }
}
