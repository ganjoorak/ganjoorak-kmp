package net.ganjoorak.app.ui.menu

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Padding the shell reserves under content for the floating bottom pill
 * (pill height + bottom margin + navigation-bars inset, see
 * floatingNavBottomReserve) on phone, zero where the side rail is used
 * instead. Provided by the shell in App.kt; list screens and the poem screens
 * read it from here so no screen has to branch on the platform. It already
 * includes the navigation-bars inset.
 */
val LocalPersistentNavPadding = compositionLocalOf { PaddingValues(0.dp) }
