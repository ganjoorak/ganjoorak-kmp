package net.ganjoorak.app.data.offline

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DataSizesTest {
    @Test
    fun parseObjectMapsCategoryIdsToGzipBytes() {
        val sizes = parseDataSizes("""{"9":35495,"24":1409787,"25":52228}""")
        assertEquals(3, sizes.size)
        assertEquals(35_495L, sizes[9])
        assertEquals(1_409_787L, sizes[24])
    }

    @Test
    fun parseIgnoresHtmlAndNonObjects() {
        assertTrue(parseDataSizes("<!DOCTYPE html><html>").isEmpty())
        assertTrue(parseDataSizes("[]").isEmpty())
        assertTrue(parseDataSizes("").isEmpty())
    }

    @Test
    fun parseSkipsBadKeysAndNegativeValues() {
        val sizes = parseDataSizes("""{"24":10,"nope":3,"25":-1,"26":0}""")
        assertEquals(mapOf(24 to 10L, 26 to 0L), sizes)
    }

    @Test
    fun sizeOfSumsKnownIdsOrOmitsWhenEmpty() {
        val sizes = mapOf(1 to 10L, 2 to 5L)
        assertEquals(15L, sizeOf(sizes, listOf(1, 2, 3)))
        assertEquals(null, sizeOf(emptyMap(), listOf(1)))
        assertEquals(null, sizeOf(sizes, emptyList()))
        assertEquals(null, sizeOf(sizes, listOf(99)))
    }
}
