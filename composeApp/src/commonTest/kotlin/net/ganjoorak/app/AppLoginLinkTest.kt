package net.ganjoorak.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppLoginLinkTest {
    @Test
    fun readsTheCodeFromALoginLink() {
        assertEquals("K7Q2M9", appLoginCode("ganjoorak://login?code=K7Q2M9"))
        assertEquals("K7Q2M9", appLoginCode("ganjoorak://login/?from=site&code=K7Q2M9"))
        assertEquals("a b", appLoginCode("ganjoorak://login?code=a%20b"))
    }

    @Test
    fun ignoresOtherLinks() {
        assertNull(appLoginCode("ganjoorak://poem/12"))
        assertNull(appLoginCode("https://ganjoorak.ir/login?code=K7Q2M9"))
        assertNull(appLoginCode("ganjoorak://login"))
        assertNull(appLoginCode("ganjoorak://login?code="))
    }
}
