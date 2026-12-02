package net.ganjoorak.app.data.offline

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import net.ganjoorak.app.data.Category
import net.ganjoorak.app.data.PoemRepository
import net.ganjoorak.app.data.remote.GanjoorJson

/** gzip byte sizes per Ganjoor category, from the site's public/data-sizes.json. */
const val DATA_SIZES_URL = "https://ganjoorak.ir/data-sizes.json"

/**
 * Loads [DATA_SIZES_URL] once. The live site may not serve the file yet (HTML fallback);
 * in that case, and on any network error, [load] returns an empty map so the UI omits sizes
 * instead of inventing them.
 */
class DataSizes(
    private val http: HttpClient,
    private val url: String = DATA_SIZES_URL,
) {
    private val mutex = Mutex()
    private var cached: Map<Int, Long>? = null

    suspend fun load(): Map<Int, Long> = mutex.withLock {
        cached ?: fetch().also { if (it.isNotEmpty()) cached = it }
    }

    private suspend fun fetch(): Map<Int, Long> = try {
        parseDataSizes(http.get(url).bodyAsText())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyMap()
    }
}

/** Parses `{ "24": 1409787, ... }`. HTML or any non-object body yields an empty map. */
fun parseDataSizes(text: String): Map<Int, Long> {
    val trimmed = text.trimStart()
    if (!trimmed.startsWith("{")) return emptyMap()
    val obj = runCatching { GanjoorJson.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
        ?: return emptyMap()
    return obj.mapNotNull { (key, value) ->
        val id = key.toIntOrNull() ?: return@mapNotNull null
        val bytes = (value as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
            ?: return@mapNotNull null
        if (bytes < 0) return@mapNotNull null
        id to bytes
    }.toMap()
}

/** Sum of known gzip sizes for [categoryIds], or null when nothing would be honest to show. */
fun sizeOf(sizes: Map<Int, Long>, categoryIds: Collection<Int>): Long? {
    if (sizes.isEmpty() || categoryIds.isEmpty()) return null
    val sum = categoryIds.sumOf { sizes[it] ?: 0L }
    return sum.takeIf { it > 0L }
}

/** This category and every descendant, in tree order, for a [sizeOf] sum. */
suspend fun collectCategoryIds(repository: PoemRepository, root: Category): List<Int> {
    val ids = ArrayList<Int>()
    val visited = HashSet<Int>()
    suspend fun walk(category: Category) {
        if (!visited.add(category.id)) return
        ids += category.id
        category.children.forEach { child ->
            runCatching { repository.category(child.id) }.getOrNull()?.let { walk(it) }
        }
    }
    walk(root)
    return ids
}
