package net.ganjoorak.app.ui.poem

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.ganjoorak.app.AppGraph
import net.ganjoorak.app.data.Poem
import net.ganjoorak.app.data.account.AccountException
import net.ganjoorak.app.data.account.libraryKey
import net.ganjoorak.app.data.account.quoteLines
import net.ganjoorak.app.platform.copyText

/** The تکه action of the verse sheet: saves the beyt to the user's page, asking to log in when signed out. */
fun saveBeytQuote(
    scope: CoroutineScope,
    snackbar: SnackbarHostState,
    poem: Poem,
    beyt: BeytTarget,
    signedIn: Boolean,
    onOpenLogin: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    if (!signedIn) {
        scope.launch {
            val result = snackbar.showSnackbar("برای گذاشتن تکه در صفحهٔ خود وارد شوید", actionLabel = "ورود")
            if (result == SnackbarResult.ActionPerformed) onOpenLogin()
        }
        return
    }
    val lines = beyt.quoteLineIndices.sorted()
    if (lines.isEmpty()) return
    scope.launch {
        try {
            AppGraph.instance.accounts.api.createQuote(poem.libraryKey(), lines.first(), lines.last())
            val result = snackbar.showSnackbar("در صفحهٔ شما گذاشته شد", actionLabel = "دیدن در نمایه")
            if (result == SnackbarResult.ActionPerformed) onOpenProfile()
        } catch (error: AccountException) {
            if (error.status == 401) {
                val result = snackbar.showSnackbar("برای اشتراک وارد شوید", actionLabel = "ورود")
                if (result == SnackbarResult.ActionPerformed) onOpenLogin()
            } else {
                snackbar.showSnackbar(error.message?.takeIf { it.isNotBlank() } ?: "ذخیره نشد. دوباره امتحان کنید.")
            }
        } catch (_: Exception) {
            snackbar.showSnackbar("ذخیره نشد. دوباره امتحان کنید.")
        }
    }
}

/** The کپی action of the verse sheet: the beyt's lines, then the poet on its own line (as on the website). */
fun copyBeyt(scope: CoroutineScope, snackbar: SnackbarHostState, poem: Poem, beyt: BeytTarget) {
    val lines = poem.quoteLines().slice(beyt.quoteLineIndices.sorted())
    copyText(if (poem.poetName.isNotBlank()) lines.joinToString("\n") + "\n" + poem.poetName else lines.joinToString("\n"))
    scope.launch { snackbar.showSnackbar("کپی شد") }
}
