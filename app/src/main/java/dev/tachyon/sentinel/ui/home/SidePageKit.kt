package dev.tachyon.sentinel.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.SoftSquare
import dev.tachyon.sentinel.ui.SoftTitle
import dev.tachyon.sentinel.ui.theme.Gap

/** The side pages swiped in from home, in the order the page switch walks them. */
val SidePages = listOf(Action.WEATHER, Action.MONTH, Action.AGENDA, Action.SYSTEM, Action.CHECKUP)

/** A side page's title with the left/right page switch and a close back to home. */
@Composable
fun SidePageHeader(page: Action, title: String, onClose: () -> Unit, onPage: (Action) -> Unit, modifier: Modifier = Modifier) {
    val i = SidePages.indexOf(page)
    SoftTitle(title, modifier.padding(horizontal = Gap.Page, vertical = Gap.M)) {
        if (i > 0) SoftSquare(Icons.LEFT, "Previous page", { onPage(SidePages[i - 1]) }, Modifier.testTag("sidePrev"))
        if (i in 0 until SidePages.lastIndex) SoftSquare(Icons.RIGHT, "Next page", { onPage(SidePages[i + 1]) }, Modifier.testTag("sideNext"))
        SoftSquare(Icons.CLOSE, "Back to home", onClose, Modifier.testTag("sideClose"))
    }
}
