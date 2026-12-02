package net.ganjoorak.app.data.local

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.SavedPoem
import net.ganjoorak.app.data.remote.GanjoorJson
import net.ganjoorak.app.platform.currentTimeMillis
import net.ganjoorak.app.data.account.MAX_FAVORITES
import net.ganjoorak.app.data.account.MAX_HISTORY

enum class ThemeMode { System, Light, Dark, Paper, Dynamic }

enum class PoemFont { Vazirmatn, Samim, Tanha, Shabnam, Gandom, Parastoo, Sahel, Nahid }

enum class CoupletLayout { Auto, Stacked, SideBySide }

/** Where the home feed draws its poems from. */
enum class FeedMode { All, Following, Followed }

/** Where the daily poem comes from: any poet, a followed poet, or one chosen poet. */
enum class DailyPoemMode { Random, Followed, Poet }

/** A poet whose poems appear in the home feed; [key] is a [net.ganjoorak.app.data.Poet.key]. */
@Serializable
data class FollowedPoet(val key: String, val name: String, val slug: String = "")

@Serializable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.Dark,
    // A saved font that no longer exists (IranNastaliq) decodes to this default (coerceInputValues).
    val poemFont: PoemFont = PoemFont.Parastoo,
    val fontScale: Float = 1f,
    val coupletLayout: CoupletLayout = CoupletLayout.Auto,
    val showVerseNumbers: Boolean = false,
    val autoScrollWithAudio: Boolean = true,
    /** Tint the poet page with a colour taken from the poet's portrait; off by default. */
    val poetSeedColor: Boolean = false,
    /** Empty means random poems from all of Ganjoor, like the website. */
    val followedPoets: List<FollowedPoet> = emptyList(),
    val feedMode: FeedMode = FeedMode.All,
    /** Daily-poem widget + notification: which poet the day's poem is drawn from. */
    val dailyPoemMode: DailyPoemMode = DailyPoemMode.Random,
    /** [net.ganjoorak.app.data.Poet.key] for [DailyPoemMode.Poet]; null otherwise. */
    val dailyPoetKey: String? = null,
    /** Display name for [dailyPoetKey], so the settings row needs no lookup. */
    val dailyPoetName: String? = null,
    /** Local daily notification (no server, no FCM). Off until the user opts in. */
    val dailyNotificationEnabled: Boolean = false,
    /** Local time of the daily notification, Asia/Tehran. */
    val dailyNotificationHour: Int = 9,
    val dailyNotificationMinute: Int = 0,
    /** Wall-clock millis of the last update check; automatic checks run at most once a day. */
    val lastUpdateCheckMillis: Long = 0,
    /** A version the user dismissed with «بعداً» (or cancelled installing); not offered again. */
    val skippedUpdateVersionCode: Long = 0,
)

/**
 * The poem of one day, picked once and shared by the widget and the notification
 * so both show the same poem all day. [lines] are the first verses (up to four).
 */
@Serializable
data class DailyPoem(
    /** Tehran date the poem was picked for, `yyyy-MM-dd`. */
    val date: String,
    val mode: DailyPoemMode,
    val poetKey: String?,
    val ref: PoemRef,
    val title: String,
    val poetName: String,
    val lines: List<String>,
)

/** A JSON value persisted in [Settings] and mirrored as a [StateFlow]. */
private class PersistedValue<T>(
    private val settings: Settings,
    private val key: String,
    private val serializer: KSerializer<T>,
    default: T,
) {
    private val state = MutableStateFlow(
        settings.getStringOrNull(key)
            ?.let { runCatching { GanjoorJson.decodeFromString(serializer, it) }.getOrNull() }
            ?: default,
    )
    val flow: StateFlow<T> = state.asStateFlow()

    fun update(transform: (T) -> T) {
        state.update(transform)
        settings.putString(key, GanjoorJson.encodeToString(serializer, state.value))
    }
}

class SettingsStore(settings: Settings) {
    private val value = PersistedValue(settings, "app_settings", AppSettings.serializer(), AppSettings())
    val settings: StateFlow<AppSettings> = value.flow

    fun update(transform: (AppSettings) -> AppSettings) = value.update(transform)

    fun follow(key: String, name: String, slug: String = "") = update {
        if (it.followedPoets.any { poet -> poet.key == key }) it
        else it.copy(followedPoets = it.followedPoets + FollowedPoet(key, name, slug))
    }

    fun unfollow(key: String) = update { it.copy(followedPoets = it.followedPoets.filterNot { poet -> poet.key == key }) }

    fun toggleFollow(key: String, name: String, slug: String = "") {
        if (settings.value.followedPoets.any { it.key == key }) unfollow(key) else follow(key, name, slug)
    }

    fun replaceFollowedPoets(poets: List<FollowedPoet>) = update { it.copy(followedPoets = poets) }

    fun setFeedMode(mode: FeedMode) = update { it.copy(feedMode = mode) }
}

/** The stored poem of the day; null until the first pick. */
class DailyPoemStore(private val settings: Settings) {
    private val key = "daily_poem"
    private val state = MutableStateFlow(
        settings.getStringOrNull(key)
            ?.let { runCatching { GanjoorJson.decodeFromString(DailyPoem.serializer(), it) }.getOrNull() },
    )
    val dailyPoem: StateFlow<DailyPoem?> = state.asStateFlow()

    fun set(poem: DailyPoem) {
        state.value = poem
        settings.putString(key, GanjoorJson.encodeToString(DailyPoem.serializer(), poem))
    }
}

class LibraryStore(settings: Settings) {
    private val saved = PersistedValue(settings, "saved_poems", ListSerializer(SavedPoem.serializer()), emptyList())
    private val recent = PersistedValue(settings, "recent_searches", ListSerializer(String.serializer()), emptyList())
    private val read = PersistedValue(settings, "read_history", ListSerializer(SavedPoem.serializer()), emptyList())

    val savedPoems: StateFlow<List<SavedPoem>> = saved.flow

    /** Poems opened lately, newest first, like the site's «اخیراً دیده‌شده». */
    val history: StateFlow<List<SavedPoem>> = read.flow
    val recentSearches: StateFlow<List<String>> = recent.flow

    fun toggleSaved(poem: Poem) {
        saved.update { list ->
            if (list.any { it.ref == poem.ref }) {
                list.filterNot { it.ref == poem.ref }
            } else {
                (listOf(poem.toSaved()) + list).take(MAX_FAVORITES)
            }
        }
    }

    fun remove(ref: PoemRef) = saved.update { list -> list.filterNot { it.ref == ref } }

    fun recordRead(poem: Poem) = read.update { list ->
        (listOf(poem.toSaved()) + list.filterNot { it.ref == poem.ref }).take(MAX_HISTORY)
    }

    /** Replace both lists with a server-sanitized snapshot, newest already first. */
    fun replace(favorites: List<SavedPoem>, history: List<SavedPoem>) {
        saved.update { favorites.take(MAX_FAVORITES) }
        read.update { history.take(MAX_HISTORY) }
    }

    fun clearHistory() = read.update { emptyList() }

    fun addRecentSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        recent.update { (listOf(clean) + it.filterNot { old -> old == clean }).take(MAX_RECENT) }
    }

    fun clearRecentSearches() = recent.update { emptyList() }

    private companion object {
        const val MAX_RECENT = 12
    }
}

private fun Poem.toSaved() = SavedPoem(id, title, poetName, excerpt, source, ref.poetSlug, currentTimeMillis())
