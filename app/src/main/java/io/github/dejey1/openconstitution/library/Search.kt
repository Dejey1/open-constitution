package io.github.dejey1.openconstitution.library

data class TextMatch(val passage: Passage, val range: IntRange)

data class Results(
    val citation: Passage? = null,
    val literal: List<TextMatch> = emptyList(),
    val related: List<Topic> = emptyList(),
) {
    val count get() = (if (citation == null) 0 else 1) + literal.size + related.size
}

/** No stemming or fuzzy matches. A text result must identify actual words in a passage. */
class SearchIndex(passages: List<Passage>, private val topics: List<Topic>) {
    private val text = passages.toList()
    private val citations = buildMap {
        for (passage in passages) {
            put(citationKey(passage.label), passage)
            if (passage.number == 1) put(citationKey(passage.document.title), passage)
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
        val literal = text.mapNotNull { passage ->
            val start = passage.text.indexOf(phrase, ignoreCase = true)
            if (start < 0) null else TextMatch(passage, start until start + phrase.length)
        }
        if (quoted) return Results(literal = literal)
        val related = topics.filter { topic ->
            topic.aliases.any { it.equals(phrase, ignoreCase = true) ||
                (phrase.length >= 3 && it.startsWith(phrase, ignoreCase = true)) }
        }
        return Results(lookup(phrase), literal, related)
    }
}

private val whitespace = Regex("\\s+")
private val roman = listOf(
    "i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x",
    "xi", "xii", "xiii", "xiv", "xv", "xvi", "xvii", "xviii", "xix", "xx",
    "xxi", "xxii", "xxiii", "xxiv", "xxv", "xxvi", "xxvii",
).mapIndexed { index, value -> value to (index + 1).toString() }.toMap()
private val prefix = Regex("^u\\.?\\s*s\\.?\\s+const(?:itution)?\\.?\\s+")
private val ordinal = Regex("^(\\d+)(?:st|nd|rd|th)\\s+amendment$")
private val tokens = Regex("[a-z]+|[0-9]+|§|[^a-z0-9.,\\s]")

// Keep the document kind in the key. Article IV and Amendment IV must never collide.
internal fun citationKey(input: String): String {
    val value = input.trim().lowercase().replace(prefix, "").replace(ordinal, "amendment $1")
    return tokens.findAll(value).joinToString(" ") { match ->
        when (val word = match.value) {
            "article", "art" -> "article"
            "amendment", "amend", "amdt" -> "amendment"
            "section", "sec", "§" -> "section"
            "clause", "cl" -> "clause"
            "paragraph", "para" -> "paragraph"
            else -> roman[word] ?: word
        }
    }
}
