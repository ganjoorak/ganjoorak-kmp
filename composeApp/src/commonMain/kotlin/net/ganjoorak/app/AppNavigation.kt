package net.ganjoorak.app

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import io.ktor.http.decodeURLQueryComponent
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.PoetSource
import net.ganjoorak.app.ui.menu.MenuTarget

/** A poem the app was opened for (widget / notification tap), consumed once by the shell. */
object PendingDeepLink {
    private val _poemRef = MutableStateFlow<PoemRef?>(null)
    val poemRef: StateFlow<PoemRef?> = _poemRef.asStateFlow()

    fun open(ref: PoemRef) {
        _poemRef.value = ref
    }

    fun consume(): PoemRef? = _poemRef.getAndUpdate { null }
}

/**
 * A one-time login code from `ganjoorak://login?code=…`, which the website's
 * /app-login page opens; the login screen exchanges it for an app session.
 */
object PendingAppLogin {
    private val _code = MutableStateFlow<String?>(null)
    val code: StateFlow<String?> = _code.asStateFlow()

    /** Takes the code from a `ganjoorak://login?code=…` link; returns false for any other link. */
    fun openLink(link: String): Boolean {
        val code = appLoginCode(link) ?: return false
        _code.value = code
        return true
    }

    fun consume(): String? = _code.getAndUpdate { null }
}

internal fun appLoginCode(link: String): String? {
    val rest = link.trim().removePrefix("ganjoorak://").takeIf { it != link.trim() } ?: return null
    if (!rest.startsWith("login")) return null
    val query = rest.substringAfter('?', "")
    return query.split('&')
        .map { it.substringBefore('=') to it.substringAfter('=', "") }
        .firstOrNull { it.first == "code" }
        ?.second
        ?.decodeURLQueryComponent()
        ?.trim()
        ?.takeIf { it.isNotBlank() }
}

@Serializable sealed interface AppRoute : NavKey

@Serializable data object FeedRoute : AppRoute
@Serializable data object PoetsRoute : AppRoute
@Serializable data object ExploreRoute : AppRoute
@Serializable data object SearchRoute : AppRoute
@Serializable data object SavedRoute : AppRoute
@Serializable data object FollowingRoute : AppRoute
@Serializable data object ProfileRoute : AppRoute
@Serializable data object SettingsRoute : AppRoute
@Serializable data object OfflineDownloadsRoute : AppRoute
@Serializable data class LoginRoute(val signup: Boolean = false) : AppRoute
@Serializable data class PoemRoute(
    val id: Int,
    val source: PoetSource = PoetSource.Ganjoor,
    val poet: String = "",
) : AppRoute {
    val ref: PoemRef get() = PoemRef(source, id, poet)
}
@Serializable data class PoetRoute(val key: String) : AppRoute
@Serializable data class CategoryRoute(val id: Int) : AppRoute

internal fun PoemRef.route() = PoemRoute(id, source, poetSlug)

internal fun AppRoute.menuTarget(): MenuTarget? = when (this) {
    FeedRoute -> MenuTarget.Home
    SearchRoute -> MenuTarget.Search
    ExploreRoute -> MenuTarget.Explore
    PoetsRoute, OfflineDownloadsRoute -> MenuTarget.Poets
    SavedRoute, FollowingRoute -> MenuTarget.Favorites
    ProfileRoute, is LoginRoute -> MenuTarget.Profile
    SettingsRoute -> MenuTarget.Settings
    else -> null
}

/** Root tabs on the destination bar; their back affordance is hidden when they sit on the stack alone. */
internal fun AppRoute.isPrimaryDestination(): Boolean = when (this) {
    FeedRoute, ExploreRoute, PoetsRoute, SavedRoute, FollowingRoute, ProfileRoute -> true
    else -> false
}

/**
 * Polymorphic serializers for every [AppRoute], including [PoemRoute.source]
 * ([PoetSource] is a @Serializable enum). Navigation 3 restores the back stack
 * with this module instead of Navigation 2's NavType map, which could not
 * resolve `PoetSource` on desktop and showed:
 * "Route net.ganjoorak.app.PoemRoute could not find any NavType for argument source".
 */
val appNavSerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(FeedRoute::class, FeedRoute.serializer())
        subclass(PoetsRoute::class, PoetsRoute.serializer())
        subclass(ExploreRoute::class, ExploreRoute.serializer())
        subclass(SearchRoute::class, SearchRoute.serializer())
        subclass(SavedRoute::class, SavedRoute.serializer())
        subclass(FollowingRoute::class, FollowingRoute.serializer())
        subclass(ProfileRoute::class, ProfileRoute.serializer())
        subclass(SettingsRoute::class, SettingsRoute.serializer())
        subclass(LoginRoute::class, LoginRoute.serializer())
        subclass(PoemRoute::class, PoemRoute.serializer())
        subclass(PoetRoute::class, PoetRoute.serializer())
        subclass(CategoryRoute::class, CategoryRoute.serializer())
        subclass(OfflineDownloadsRoute::class, OfflineDownloadsRoute.serializer())
    }
}

val appNavConfiguration = SavedStateConfiguration {
    serializersModule = appNavSerializersModule
}

/** Push [route], optionally skipping a duplicate at the top of the stack. */
internal fun MutableList<NavKey>.open(route: AppRoute, singleTop: Boolean = false) {
    if (singleTop && lastOrNull() == route) return
    add(route)
}

/** Pop back to the feed, then show [route] (or just the feed). */
internal fun MutableList<NavKey>.switchTo(route: AppRoute) {
    while (size > 1) removeAt(size - 1)
    if (route != FeedRoute) add(route)
}

/** Replace the current top entry, used when stepping between poems. */
internal fun MutableList<NavKey>.replaceTop(route: AppRoute) {
    if (isNotEmpty()) removeAt(size - 1)
    add(route)
}

/** @return false if the feed is already the only entry. */
internal fun MutableList<NavKey>.pop(): Boolean {
    if (size <= 1) return false
    removeAt(size - 1)
    return true
}
