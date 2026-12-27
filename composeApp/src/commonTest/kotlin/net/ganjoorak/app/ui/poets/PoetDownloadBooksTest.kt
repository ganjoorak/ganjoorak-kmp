package net.ganjoorak.app.ui.poets

import net.ganjoorak.app.data.Category
import net.ganjoorak.app.data.CategoryRef
import net.ganjoorak.app.data.PoemRef
import net.ganjoorak.app.data.PoemSummary
import net.ganjoorak.app.data.Poet
import net.ganjoorak.app.data.PoetDetail
import net.ganjoorak.app.data.PoetSource
import kotlin.test.Test
import kotlin.test.assertEquals

class PoetDownloadBooksTest {
    @Test
    fun booksFollowChildrenThenLoosePoems() {
        val detail = poetDetail(
            children = listOf(CategoryRef(24, "غزلیات"), CategoryRef(25, "رباعیات")),
            poems = listOf(summary(1, "شعر")),
        )
        assertEquals(
            listOf(
                PoetBookDownload(24, "غزلیات"),
                PoetBookDownload(25, "رباعیات"),
                PoetBookDownload(LOOSE_POEMS_BOOK_ID, LOOSE_POEMS_TITLE),
            ),
            poetDownloadBooks(detail),
        )
    }

    @Test
    fun noLooseChipWhenRootHasNoPoems() {
        val detail = poetDetail(children = listOf(CategoryRef(24, "دیوان")), poems = emptyList())
        assertEquals(listOf(PoetBookDownload(24, "دیوان")), poetDownloadBooks(detail))
    }

    private fun poetDetail(children: List<CategoryRef>, poems: List<PoemSummary>): PoetDetail {
        val poet = Poet(
            id = 2,
            name = "حافظ",
            slug = "hafez",
            nickname = "حافظ",
            description = null,
            imageUrl = "",
            rootCatId = 1,
            birthYear = null,
            deathYear = null,
            birthPlace = null,
            deathPlace = null,
            source = PoetSource.Ganjoor,
        )
        return PoetDetail(
            poet = poet,
            root = Category(
                id = 1,
                title = "آثار",
                description = null,
                poet = poet,
                ancestors = emptyList(),
                children = children,
                poems = poems,
            ),
        )
    }

    private fun summary(id: Int, title: String) = PoemSummary(
        ref = PoemRef(PoetSource.Ganjoor, id),
        title = title,
        excerpt = null,
    )
}
