package se.soundnav.app.data.network

internal const val DEFAULT_NETWORK_PAGE_SIZE = 500
private const val MAX_NETWORK_PAGES = 10_000

/**
 * Collects an offset-based endpoint without silently dropping results.
 *
 * Duplicate detection also prevents an infinite loop when an older server ignores the offset.
 * [limit] is only used by explicitly sampled callers; null means collect the complete result.
 */
internal suspend fun <T, K> collectOffsetPages(
    limit: Int? = null,
    pageSize: Int = DEFAULT_NETWORK_PAGE_SIZE,
    keySelector: (T) -> K,
    fetchPage: suspend (offset: Int, size: Int) -> List<T>,
): List<T> {
    require(limit == null || limit >= 0) { "Limit must not be negative" }
    require(pageSize > 0) { "Page size must be positive" }
    if (limit == 0) return emptyList()

    val results = mutableListOf<T>()
    val seen = mutableSetOf<K>()
    var offset = 0
    var pagesFetched = 0

    while (true) {
        check(pagesFetched < MAX_NETWORK_PAGES) {
            "Pagination exceeded $MAX_NETWORK_PAGES pages without reaching the end"
        }
        val requestedSize = limit
            ?.let { remaining -> minOf(pageSize, remaining - results.size) }
            ?: pageSize
        if (requestedSize <= 0) break

        val batch = fetchPage(offset, requestedSize)
        pagesFetched++
        if (batch.isEmpty()) break

        val uniqueItems = batch.filter { seen.add(keySelector(it)) }
        results += uniqueItems

        if (
            results.size == limit ||
            batch.size < requestedSize ||
            uniqueItems.isEmpty()
        ) {
            break
        }
        offset += batch.size
    }

    return limit?.let(results::take) ?: results
}
