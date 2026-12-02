package net.ganjoorak.app

import net.ganjoorak.app.data.local.AppSettings
import net.ganjoorak.app.data.local.PoemFont
import net.ganjoorak.app.data.remote.GanjoorJson
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsFontTest {
    @Test
    fun newInstallsUseParastoo() {
        assertEquals(PoemFont.Parastoo, AppSettings().poemFont)
    }

    @Test
    fun savedRemovedFontFallsBackToParastoo() {
        val saved = GanjoorJson.decodeFromString(AppSettings.serializer(), """{"poemFont":"IranNastaliq"}""")
        assertEquals(PoemFont.Parastoo, saved.poemFont)
    }

    @Test
    fun otherSavedFontsAreKept() {
        val saved = GanjoorJson.decodeFromString(AppSettings.serializer(), """{"poemFont":"Samim"}""")
        assertEquals(PoemFont.Samim, saved.poemFont)
    }
}
