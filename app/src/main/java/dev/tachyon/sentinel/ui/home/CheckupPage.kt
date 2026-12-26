package dev.tachyon.sentinel.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tachyon.sentinel.data.Action
import dev.tachyon.sentinel.ui.CheckupCards
import dev.tachyon.sentinel.ui.rememberCheckup
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** CHECKUP side page: the same cards and reading as the full screen, with the side page header. */
@Composable
fun CheckupPage(onClose: () -> Unit, onPage: (Action) -> Unit) {
    val t = LocalTokens.current
    val state by rememberCheckup()
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(t.bg).testTag("checkupPage")) {
        SidePageHeader(Action.CHECKUP, "CHECKUP", onClose, onPage)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Gap.Page).padding(bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CheckupCards(state)
        }
    }
}
