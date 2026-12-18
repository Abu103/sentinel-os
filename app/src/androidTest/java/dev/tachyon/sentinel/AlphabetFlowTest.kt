package dev.tachyon.sentinel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import dev.tachyon.sentinel.data.AlphaMode
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.index.AlphabetBar
import dev.tachyon.sentinel.ui.theme.HudTheme
import org.junit.Rule
import org.junit.Test

/** The A–Z strip's big letter, on its ringed disc while the finger is down. */
class AlphabetFlowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun theBigLetterSitsOnADiscWhileTheFingerIsDown() {
        val names = ('A'..'Z').map { "$it app" }
        rule.setContent {
            HudTheme(Settings(), 12, null) {
                Box(Modifier.fillMaxSize()) {
                    val list = rememberLazyListState()
                    LazyColumn(Modifier.fillMaxSize(), list) { items(names) { HudText(it) } }
                    AlphabetBar(names.withIndex().associate { (i, n) -> n[0] to i }, list, AlphaMode.ALWAYS)
                }
            }
        }
        rule.onNodeWithTag("alphabetBig").assertDoesNotExist()
        rule.onNodeWithTag("alphabet").performTouchInput { down(center) }
        rule.onNodeWithTag("alphabetBig").assertIsDisplayed()
        rule.onNodeWithTag("alphabet").performTouchInput { up() }
        rule.onNodeWithTag("alphabetBig").assertDoesNotExist()
    }

    @Test fun theRingMarksTheLetterOfTheFirstAppShowing() {
        val names = ('A'..'Z').map { "$it app" }
        lateinit var list: androidx.compose.foundation.lazy.LazyListState
        rule.setContent {
            HudTheme(Settings(), 12, null) {
                Box(Modifier.fillMaxSize()) {
                    list = rememberLazyListState()
                    // rows tall enough that the list really scrolls
                    LazyColumn(Modifier.fillMaxSize(), list) { items(names) { HudText(it, Modifier.height(120.dp)) } }
                    AlphabetBar(names.withIndex().associate { (i, n) -> n[0] to i }, list, AlphaMode.ALWAYS)
                }
            }
        }
        rule.onNodeWithTag("alphabetMark_A").assertExists()
        rule.runOnIdle { kotlinx.coroutines.runBlocking { list.scrollToItem(5) } }
        rule.onNodeWithTag("alphabetMark_F").assertExists()
        rule.onNodeWithTag("alphabetMark_A").assertDoesNotExist()
    }
}
