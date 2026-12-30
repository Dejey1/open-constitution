package io.github.dejey1.openconstitution.library

data class TextMatch(val passage: Passage, val range: IntRange)

data class Results(
    val citation: Passage? = null,
    val contents: Contents? = null,
    val literal: List<TextMatch> = emptyList(),
    val related: List<Topic> = emptyList(),
) {
    val count get() = (if (citation != null || contents != null) 1 else 0) + literal.size + related.size
}

/** No stemming or fuzzy matches. Ranges always point into the original selectable text. */
class SearchIndex(passages: List<Passage>, private val topics: List<Topic>, indexes: List<Contents>) {
    private val text = passages.map(::IndexedText)
    private val directories = indexes.associateBy { citationKey(it.title) }
    private val citations = buildMap {
        for (passage in passages) {
            fun register(value: String) {
                val previous = put(citationKey(value), passage)
                require(previous == null || previous == passage) { "Ambiguous citation $value" }
            }
            register(passage.label)
            register(passage.citation)
            if (passage.number == 1) {
                register(passage.document.title)
                register(passage.document.citation)
            }
        }
    }

    fun lookup(query: String): Passage? = citations[citationKey(query)]

    fun find(query: String): Results {
        val trimmed = query.trim().replace(whitespace, " ")
        val quoted = trimmed.length >= 2 &&
            ((trimmed.first() == '"' && trimmed.last() == '"') ||
                (trimmed.first() == '“' && trimmed.last() == '”'))
        val phrase = if (quoted) trimmed.drop(1).dropLast(1).trim() else trimmed
        if (phrase.isEmpty()) return Results()
        val literal = text.mapNotNull { it.match(phrase) }
        if (quoted) return Results(literal = literal)
        val key = citationKey(phrase)
        val citation = citations[key]
        val related = topics.filter { topic ->
            topic.target != citation && topic.aliases.any { it.equals(phrase, ignoreCase = true) ||
                (phrase.length >= 3 && it.startsWith(phrase, ignoreCase = true)) }
        }
        return Results(citation, directories[key], literal, related)
    }
}

/** Keep original offsets for nonbreaking spaces, signer lines and multi-paragraph sections. */
private class IndexedText(private val passage: Passage) {
    private val value = passage.text.replace(whitespace, " ")
    private val offsets = if (value.length == passage.text.length) null else {
        val starts = mutableListOf<Int>()
        for ((index, char) in passage.text.withIndex()) {
            if (index == 0 || !char.isWhitespace() || !passage.text[index - 1].isWhitespace()) {
                starts.add(index)
            }
        }
        (starts + passage.text.length).toIntArray()
    }

    fun match(phrase: String): TextMatch? {
        val start = value.indexOf(phrase, ignoreCase = true)
        if (start < 0) return null
        val end = start + phrase.length
        return TextMatch(passage, (offsets?.get(start) ?: start) until (offsets?.get(end) ?: end))
    }
}

private val whitespace = Regex("[\\s\\u00a0]+")
private val roman = listOf(
    "i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x",
    "xi", "xii", "xiii", "xiv", "xv", "xvi", "xvii", "xviii", "xix", "xx",
    "xxi", "xxii", "xxiii", "xxiv", "xxv", "xxvi", "xxvii",
).mapIndexed { index, value -> value to (index + 1).toString() }.toMap()
private val ordinals = listOf(
    "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth",
    "eleventh", "twelfth", "thirteenth", "fourteenth", "fifteenth", "sixteenth", "seventeenth",
    "eighteenth", "nineteenth", "twentieth", "twenty first", "twenty second", "twenty third",
    "twenty fourth", "twenty fifth", "twenty sixth", "twenty seventh",
)
private val prefix = Regex("^u\\.?\\s*s\\.?\\s+const(?:itution)?\\.?[,]?\\s+")
private val ordinal = Regex("^(\\d+)(?:st|nd|rd|th)\\s+amendment\\b")
private val tokens = Regex("[a-z]+|[0-9]+|§|[^a-z0-9.,\\s]")

// Keep the document kind in the key. Article IV and Amendment IV must never collide.
internal fun citationKey(input: String): String {
    var value = input.trim().lowercase().replace(prefix, "").replace(ordinal, "amendment $1")
    val named = value.substringBefore(" amendment").replace('-', ' ')
    if (value.contains(" amendment") && named in ordinals) {
        value = "amendment ${ordinals.indexOf(named) + 1}" + value.substringAfter(" amendment")
    }
    return tokens.findAll(value).joinToString(" ") { match ->
        when (val word = match.value) {
            "article", "art" -> "article"
            "amendment", "amend", "amdt" -> "amendment"
            "section", "sec", "§" -> "section"
            "clause", "cl" -> "clause"
            "paragraph", "para", "¶" -> "paragraph"
            "pmbl" -> "preamble"
            else -> roman[word] ?: word
        }
    }
}
