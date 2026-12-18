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

/** Who made Sentinel: always the last thing in settings, not a numbered section. */
@Composable
fun CreatorCard() {
    val t = LocalTokens.current; val links = LocalUriHandler.current; val dir = LocalContext.current.filesDir
    val photo by produceState<ImageBitmap?>(null) { value = githubPhoto(dir) }
    Column(Modifier.fillMaxWidth().padding(top = Gap.Xl, bottom = Gap.Xl).border(1.dp, t.line(.14f)).padding(Gap.L).testTag("creator"), verticalArrangement = Arrangement.spacedBy(Gap.L)) {
        Caption("MADE BY")
        Row(horizontalArrangement = Arrangement.spacedBy(Gap.L), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(96.dp).brackets(t.fg).padding(6.dp).background(t.panel), Alignment.Center) {
                photo?.let { Image(it, "Tachyon on GitHub", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    ?: HudText("T", size = 28.sp, color = t.dim, display = true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
                HudText("TACHYON", size = 18.sp, display = true, spacing = 0.06.em)
                HudText("@Tachyon-os", size = 12.sp, color = t.dim, spacing = 0.08.em)
                HudText("BUILDS AND KEEPS SENTINEL OS", size = 11.sp, color = t.soft, spacing = 0.06.em, maxLines = 2)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
            HudButton({ links.openUri(PROFILE) }, Modifier.weight(1f).height(44.dp).background(t.fg)) { HudText("GITHUB PROFILE ›", size = 10.sp, color = t.bg, spacing = 0.2.em) }
            HudButton({ links.openUri(SOURCE) }, Modifier.weight(1f).height(44.dp).border(1.dp, t.line(.3f))) { HudText("SOURCE CODE ›", size = 10.sp, spacing = 0.2.em) }
        }
        HudButton({ links.openUri(feedbackUrl(BuildConfig.VERSION_NAME, Build.MODEL, Build.VERSION.RELEASE)) }, Modifier.fillMaxWidth().height(44.dp).border(1.dp, t.line(.3f)).testTag("feedback"),
            label = "Send feedback as a GitHub issue") { HudText("SEND FEEDBACK · OPENS A GITHUB ISSUE ›", size = 10.sp, spacing = 0.2.em) }
        // the two places to chip in, each in its brand's own color and logo
        Column(verticalArrangement = Arrangement.spacedBy(Gap.S)) {
            Row { Caption("SUPPORT SENTINEL", Modifier.weight(1f)); Caption("FREE, ALWAYS") }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.S)) {
                Support(KOFI, "KO-FI", R.drawable.logo_kofi, Color(0xFFFF6433), Color.White, "Support Sentinel on Ko-fi", Modifier.weight(1f))
                Support(COFFEE, "COFFEE", R.drawable.logo_bmc, Color(0xFFFFDD00), Color(0xFF0D0C22), "Buy Tachyon a coffee", Modifier.weight(1f))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line(.12f)))
        HudText("SENTINEL OS v${BuildConfig.VERSION_NAME} · OPEN SOURCE ON GITHUB", size = 10.sp, color = t.mute, spacing = 0.15.em, maxLines = 2)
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
