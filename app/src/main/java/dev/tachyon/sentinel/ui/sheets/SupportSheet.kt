package dev.tachyon.sentinel.ui.sheets

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.R
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.Hatch
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.settings.COFFEE
import dev.tachyon.sentinel.ui.settings.KOFI
import dev.tachyon.sentinel.ui.settings.SOURCE
import dev.tachyon.sentinel.ui.settings.Support
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens

/** SUPPORT SENTINEL: every three weeks on home, a quiet ask for a star or a coffee. NOT NOW waits; DON'T ASK AGAIN stops it. */
@Composable
fun SupportSheet(onLater: () -> Unit, onNever: () -> Unit) = Sheet(onLater) {
    val t = LocalTokens.current; val links = LocalUriHandler.current; val small = RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        Hatch(Modifier.size(64.dp, 5.dp))
        Caption("SENTINEL OS · ENJOYING IT?")
        HudText("SUPPORT SENTINEL", size = 18.sp, display = true, spacing = 0.04.em)
    }
    HudText("SENTINEL IS FREE AND OPEN SOURCE, AND ALWAYS WILL BE. IF IT EARNED A SPOT ON YOUR PHONE, A STAR ON GITHUB HELPS OTHERS FIND IT, AND A COFFEE KEEPS THE UPDATES COMING.",
        size = 11.sp, color = t.soft, spacing = 0.04.em, maxLines = 6)
    Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        HudButton({ links.openUri(SOURCE) }, Modifier.fillMaxWidth().height(48.dp).clip(small).border(1.dp, t.fg, small).testTag("supportStar"), label = "Star Sentinel on GitHub") {
            Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
                LineIcon(Lucide.STAR, size = 15.dp); HudText("STAR THE REPO", size = 11.sp, spacing = 0.22.em)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            Support(KOFI, "KO-FI", R.drawable.logo_kofi, Color(0xFFFF6433), Color.White, "Support Sentinel on Ko-fi", Modifier.weight(1f))
            Support(COFFEE, "COFFEE", R.drawable.logo_bmc, Color(0xFFFFDD00), Color(0xFF0D0C22), "Buy Tachyon a coffee", Modifier.weight(1f))
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        HudButton(onLater, Modifier.height(44.dp).testTag("supportLater")) { HudText("NOT NOW", Modifier.padding(horizontal = Gap.Xs), size = 10.sp, color = t.dim, spacing = 0.22.em) }
        HudButton(onNever, Modifier.height(44.dp).testTag("supportNever")) { HudText("DON'T ASK AGAIN", Modifier.padding(horizontal = Gap.Xs), size = 10.sp, color = t.dim, spacing = 0.22.em) }
    }
}
