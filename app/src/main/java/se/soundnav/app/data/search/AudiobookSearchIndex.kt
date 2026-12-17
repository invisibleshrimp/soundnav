package se.soundnav.app.data.search

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import se.soundnav.app.data.audiobookshelf.AbsBook
import se.soundnav.app.data.local.createEncryptedSharedPreferences

@Serializable
internal data class IndexedBooks(val scope: String, val fetchedAt: Long, val books: List<AbsBook>)
data class IndexedBookResults(val books: List<AbsBook>, val saved: Boolean, val refreshing: Boolean, val failed: Boolean = false)

/** One shared fetch per connection; canceling a typed query never restarts the library download. */
class AudiobookSearchIndex internal constructor(
    private val prefs: SharedPreferences?,
    private val scopeProvider: () -> String?,
    private val loadBooks: suspend () -> List<AbsBook>,
    private val clock: () -> Long = System::currentTimeMillis,
    private val workScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    constructor(context: Context, scopeProvider: () -> String?, loadBooks: suspend () -> List<AbsBook>) : this(
        createEncryptedSharedPreferences(context.applicationContext, "soundnav_search_index_encrypted"), scopeProvider, loadBooks)
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()
    private val fetchMutex = Mutex()
    private var memory: IndexedBooks? = null
    @Volatile private var flight: Pair<String, Deferred<Result<IndexedBooks>>>? = null
    private var epoch = 0L

    private fun cached(scope: String): IndexedBooks? = synchronized(lock) {
        memory?.takeIf { it.scope == scope && clock() - it.fetchedAt in 0..MAX_AGE } ?: runCatching {
            prefs?.getString("books", null)?.let { json.decodeFromString<IndexedBooks>(it) }
                ?.takeIf { it.scope == scope && clock() - it.fetchedAt in 0..MAX_AGE }
        }.getOrNull()?.also { memory = it }
    }
    fun identity(): String? = scopeProvider()

    private fun fresh(value: IndexedBooks) = clock() - value.fetchedAt in 0..FRESH_AGE
    private suspend fun fetch(scope: String, force: Boolean): IndexedBooks {
        val job = withContext(ioDispatcher) {
            fetchMutex.withLock {
                val existing = cached(scope)
                if (!force && existing != null && fresh(existing)) return@withLock CompletableDeferred(Result.success(existing))
                val startedEpoch = synchronized(lock) { epoch }
                flight?.takeIf { it.first == scope && it.second.isActive }?.second ?: workScope.async {
                    runCatching {
                        val books = loadBooks()
                        val value = IndexedBooks(scope, clock(), books)
                        if (scopeProvider() == scope) synchronized(lock) {
                            if (epoch == startedEpoch) {
                                memory = value
                                runCatching { prefs?.edit()?.putString("books", json.encodeToString(value))?.commit() }
                            }
                        }
                        value
                    }
                }.also { flight = scope to it }
            }
        }
        return job.await().getOrThrow()
    }

    fun search(query: String, force: Boolean = false): Flow<IndexedBookResults> = flow {
        val scope = scopeProvider() ?: return@flow emit(IndexedBookResults(emptyList(), false, false))
        val old = withContext(ioDispatcher) { cached(scope) }
        if (old != null) {
            emit(IndexedBookResults(withContext(computeDispatcher) { filter(old.books, query) }, !fresh(old), force || !fresh(old)))
            if (!force && fresh(old)) return@flow
        }
        try {
            val latest = fetch(scope, force)
            if (scopeProvider() == scope) emit(IndexedBookResults(withContext(computeDispatcher) { filter(latest.books, query) }, false, false))
        } catch (error: CancellationException) { throw error }
        catch (_: Exception) {
            if (scopeProvider() == scope) emit(IndexedBookResults(withContext(computeDispatcher) { filter(old?.books.orEmpty(), query) }, old != null, false, true))
        }
    }

    suspend fun booksForBrowse(): List<AbsBook> {
        val scope = scopeProvider() ?: return emptyList()
        return withContext(ioDispatcher) { cached(scope) }?.books ?: fetch(scope, false).books
    }
    fun clear() = synchronized(lock) { epoch++; flight = null; memory = null; prefs?.edit()?.clear()?.apply(); Unit }
    private fun filter(books: List<AbsBook>, query: String): List<AbsBook> {
        val text = query.trim()
        if (text.isBlank()) return emptyList()
        return books.filter { listOfNotNull(it.title, it.subtitle, it.author, it.narrator).any { value -> value.contains(text, true) } }
    }
    private companion object { const val FRESH_AGE = 5 * 60 * 1000L; const val MAX_AGE = 7 * 24 * 60 * 60 * 1000L }
}
