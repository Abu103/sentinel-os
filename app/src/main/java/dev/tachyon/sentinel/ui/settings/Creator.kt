package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.data.feedbackUrl
import android.os.Build
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import dev.tachyon.sentinel.R
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.BuildConfig
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.theme.LocalAccent
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.LineIcon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import dev.tachyon.sentinel.ui.brackets
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

private const val PROFILE = "https://github.com/Tachyon-os"
internal const val SOURCE = "https://github.com/Tachyon-os/sentinel-os"
internal const val KOFI = "https://ko-fi.com/tachyonos"
internal const val COFFEE = "https://buymeacoffee.com/Tachyonos"

/** Who made Sentinel: always the last thing in settings, not a numbered section. One soft card: who, three links, then support. */
@Composable
fun CreatorCard() {
    val t = LocalTokens.current; val accent = LocalAccent.current; val links = LocalUriHandler.current; val dir = LocalContext.current.filesDir
    val photo by produceState<ImageBitmap?>(null) { value = githubPhoto(dir) }
    Column(Modifier.fillMaxWidth().padding(top = Gap.L, bottom = Gap.Xl), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
        GroupLabel("MADE BY")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(t.panel).border(1.dp, t.line(.12f), RoundedCornerShape(22.dp)).padding(16.dp).testTag("creator"),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(t.line(.08f)), Alignment.Center) {
                    photo?.let { Image(it, "Tachyon on GitHub", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        ?: HudText("T", size = 26.sp, color = t.dim, display = true)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudText("TACHYON", size = 18.sp, display = true, spacing = 0.05.em)
                    HudText("@Tachyon-os", size = 10.sp, color = t.dim, spacing = 0.06.em)
                    HudText("BUILDS AND KEEPS SENTINEL OS", Modifier.padding(top = 2.dp), size = 8.sp, color = t.soft, spacing = 0.16.em, maxLines = 2)
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                LinkTile(Lucide.USER, "GITHUB", "Open Tachyon's GitHub profile", Modifier.weight(1f)) { links.openUri(PROFILE) }
                LinkTile(Lucide.CODE, "SOURCE", "Open the source code", Modifier.weight(1f)) { links.openUri(SOURCE) }
                LinkTile(Lucide.FEEDBACK, "FEEDBACK", "Send feedback as a GitHub issue", Modifier.weight(1f).testTag("feedback")) {
                    links.openUri(feedbackUrl(BuildConfig.VERSION_NAME, Build.MODEL, Build.VERSION.RELEASE))
                }
            }
            // the two places to chip in, each in its brand's own color and logo
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(accent.copy(alpha = .09f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    HudText("SUPPORT SENTINEL", Modifier.weight(1f), size = 13.sp, display = true, spacing = 0.05.em)
                    HudText("FREE, ALWAYS", size = 8.sp, color = t.dim, spacing = 0.18.em)
                }
                HudText("NO ADS, NO TRACKING, NO PAID TIER · A COFFEE KEEPS IT GOING", size = 8.sp, color = t.dim, spacing = 0.12.em, maxLines = 2)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(Gap.S)) {
                    Support(KOFI, "KO-FI", R.drawable.logo_kofi, Color(0xFFFF6433), Color.White, "Support Sentinel on Ko-fi", Modifier.weight(1f).clip(RoundedCornerShape(14.dp)))
                    Support(COFFEE, "COFFEE", R.drawable.logo_bmc, Color(0xFFFFDD00), Color(0xFF0D0C22), "Buy Tachyon a coffee", Modifier.weight(1f).clip(RoundedCornerShape(14.dp)))
                }
            }
        }
        HudText("SENTINEL OS v${BuildConfig.VERSION_NAME} · OPEN SOURCE ON GITHUB", Modifier.align(Alignment.CenterHorizontally).padding(top = Gap.S), size = 8.sp, color = t.mute, spacing = 0.16.em, maxLines = 2)
    }
}

/** One of the card's three links: an icon in the accent over its name. */
@Composable
private fun LinkTile(icon: String, text: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, modifier.height(66.dp).clip(RoundedCornerShape(16.dp)).background(t.line(.06f)), label = label) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            LineIcon(icon, size = 18.dp, color = LocalAccent.current, stroke = 2f)
            HudText(text, size = 7.sp, spacing = 0.16.em)
        }
    }
}

/** A support button: the brand's color, its logo (from SuperTinyIcons and svgl, both MIT) and where it goes. */
@Composable
internal fun Support(url: String, text: String, logo: Int, fill: Color, ink: Color, label: String, modifier: Modifier) {
    val links = LocalUriHandler.current
    HudButton({ links.openUri(url) }, modifier.height(44.dp).background(fill).testTag("support_$text"), label = label) {
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.S), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(logo), null)
            HudText("$text ›", size = 10.sp, color = ink, spacing = 0.2.em)
        }
    }
}

/** The GitHub profile photo: the copy on the phone, fetched again once a week; null offline with no copy yet. */
private suspend fun githubPhoto(dir: File): ImageBitmap? = withContext(Dispatchers.IO) {
    val file = File(dir, "creator.png")
    if (!file.exists() || System.currentTimeMillis() - file.lastModified() > 7 * 86_400_000L) runCatching {
        val part = File(dir, "creator.part")
        (URL("$PROFILE.png?size=192").openConnection().apply { connectTimeout = 5000; readTimeout = 5000 }).getInputStream().use { input -> part.outputStream().use { input.copyTo(it) } }
        part.renameTo(file)
    }
    runCatching { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull()
}
