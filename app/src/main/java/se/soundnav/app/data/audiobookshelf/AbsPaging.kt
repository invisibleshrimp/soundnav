package se.soundnav.app.data.audiobookshelf

internal data class AbsPage<T>(
    val items: List<T>,
    val total: Int?,
)

private const val MAX_ABS_PAGES = 10_000

internal suspend fun <T, K> collectAbsPages(
    pageSize: Int = 50,
    keySelector: (T) -> K,
    fetchPage: suspend (page: Int, limit: Int) -> AbsPage<T>,
): List<T> {
    require(pageSize > 0) { "Page size must be positive" }

    val results = mutableListOf<T>()
    val seen = mutableSetOf<K>()
    var page = 0

    while (true) {
        check(page < MAX_ABS_PAGES) {
            "Audiobookshelf pagination exceeded $MAX_ABS_PAGES pages"
        }
        val response = fetchPage(page, pageSize)
        val batch = response.items
        if (batch.isEmpty()) break

        val uniqueItems = batch.filter { seen.add(keySelector(it)) }
        results += uniqueItems

        if (
            uniqueItems.isEmpty() ||
            (response.total != null && results.size >= response.total) ||
            (response.total == null && batch.size < pageSize)
        ) {
            break
        }
        page++
    }

    return results
}
