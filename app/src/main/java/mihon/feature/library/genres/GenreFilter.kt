package mihon.feature.library.genres

/**
 * The library's filter by the genres its sources list, such as Action or Romance, and by type, such as Manhwa.
 * Genres are compared by [genreKey], so "Action" and "action " count as one.
 *
 * Types are genres too, as sources list them among the tags, but picking two types shows either; picking two
 * other genres shows series with any or, if [matchAll], all of them.
 */
data class GenreFilter(
    val included: Set<String> = emptySet(),
    val excluded: Set<String> = emptySet(),
    val matchAll: Boolean = false,
) {
    val isActive: Boolean
        get() = included.isNotEmpty() || excluded.isNotEmpty()

    fun matches(genres: List<String>?): Boolean {
        if (!isActive) return true
        val keys = genres.orEmpty().mapTo(HashSet(), ::genreKey)

        if (excluded.any { it in keys }) return false

        val (types, others) = included.partition { it in TYPE_KEYS }
        val typeMatches = types.isEmpty() || types.any { it in keys }
        val genreMatches = when {
            others.isEmpty() -> true
            matchAll -> others.all { it in keys }
            else -> others.any { it in keys }
        }
        return typeMatches && genreMatches
    }
}

/**
 * A genre found in the library, with how many entries list it.
 *
 * @param label the spelling most entries use.
 */
data class GenreCount(
    val key: String,
    val label: String,
    val count: Int,
) {
    val isType: Boolean
        get() = key in TYPE_KEYS
}

fun genreKey(genre: String): String = genre.trim().lowercase()

/**
 * Counts how many entries list each genre, most common first.
 */
fun countGenres(genreLists: List<List<String>?>): List<GenreCount> {
    val spellings = HashMap<String, MutableMap<String, Int>>()
    val counts = HashMap<String, Int>()
    for (genres in genreLists) {
        genres.orEmpty()
            .filter { it.isNotBlank() }
            .distinctBy(::genreKey)
            .forEach { genre ->
                val key = genreKey(genre)
                counts[key] = (counts[key] ?: 0) + 1
                val spelling = spellings.getOrPut(key) { HashMap() }
                spelling[genre.trim()] = (spelling[genre.trim()] ?: 0) + 1
            }
    }
    return counts
        .map { (key, count) ->
            val label = spellings[key]!!.maxWith(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).key
            GenreCount(key = key, label = label, count = count)
        }
        .sortedWith(compareByDescending<GenreCount> { it.count }.thenBy { it.key })
}

/**
 * Tags that say what kind of comic an entry is rather than what it's about.
 */
val TYPE_KEYS = setOf("manga", "manhwa", "manhua", "webtoon", "webtoons", "comic", "comics", "one shot", "oneshot")
