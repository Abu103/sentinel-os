package dev.tachyon.sentinel.ui.search

import kotlinx.coroutines.delay
import dev.tachyon.sentinel.data.AUTO_LAUNCH_DELAY_MS
import dev.tachyon.sentinel.data.autoLaunchTarget
import dev.tachyon.sentinel.ui.picked
import dev.tachyon.sentinel.ui.onPicked

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.tachyon.sentinel.data.AppEntry
import dev.tachyon.sentinel.data.AppShortcut
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.calc
import dev.tachyon.sentinel.data.calcText
import dev.tachyon.sentinel.data.label
import dev.tachyon.sentinel.data.visibleApps
import dev.tachyon.sentinel.ui.Caption
import dev.tachyon.sentinel.ui.HudButton
import dev.tachyon.sentinel.ui.HudText
import dev.tachyon.sentinel.ui.Icons
import dev.tachyon.sentinel.ui.LineIcon
import dev.tachyon.sentinel.ui.LitIcon
import dev.tachyon.sentinel.ui.Lucide
import dev.tachyon.sentinel.ui.home.AppIcon
import dev.tachyon.sentinel.ui.settings.sectionGroups
import dev.tachyon.sentinel.ui.settings.sectionIcons
import dev.tachyon.sentinel.ui.settings.tileLines
import dev.tachyon.sentinel.ui.softBorder
import dev.tachyon.sentinel.ui.softFill
import dev.tachyon.sentinel.ui.softPanel
import dev.tachyon.sentinel.ui.theme.Gap
import dev.tachyon.sentinel.ui.theme.LocalTextFont
import dev.tachyon.sentinel.ui.theme.LocalTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A person from the contacts, with a number to call or text if there is one. */
data class Person(val name: String, val number: String?, val uri: Uri)

/** What the search found for [q], in the order it shows: math, units, their actions, people, signals, settings. */
data class Found(
    val math: String?, val units: List<AppEntry>, val cuts: List<Pair<AppEntry, AppShortcut>>, val signals: List<Signal>, val sections: List<String>,
)

/** Searches everything Sentinel knows; private units never show up. */
fun find(q: String, apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, cuts: List<Pair<AppEntry, AppShortcut>>, signals: List<Signal>): Found {
    val t = q.trim()
    if (t.isEmpty()) return Found(null, emptyList(), emptyList(), emptyList(), emptyList())
    val shown = apps.filter { it.key !in s.privateApps }
    val privatePkgs = apps.filter { it.key in s.privateApps }.map { it.pkg }.toSet()
    return Found(
        calc(t)?.let(::calcText),
        // the best match first: names starting with the words, then the rest, most used first within each
        visibleApps(shown, s.copy(favFilter = false, catFilter = null, focus = false), t, unlocked = true, uses)
            .sortedWith(compareBy<AppEntry> { !it.label(s).startsWith(t, ignoreCase = true) }.thenByDescending { uses[it.key] ?: 0 }),
        cuts.filter { (a, c) -> a.key !in s.privateApps && (c.label.contains(t, true) || "${a.label(s)} ${c.label}".contains(t, true)) }.take(6),
        signals.filter { it.pkg !in privatePkgs && (it.title.contains(t, true) || (s.previews && it.text.contains(t, true))) }.take(4),
        sectionGroups.values.flatten().filter { it.contains(t, true) || (tileLines[it] ?: "").contains(t, true) },
    )
}

/** Up to five people whose name holds [q]; empty without the contacts access. */
private fun people(ctx: Context, q: String): List<Person> = runCatching {
    if (q.isBlank() || ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val cr = ctx.contentResolver
    cr.query(Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(q)),
        arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY, ContactsContract.Contacts.HAS_PHONE_NUMBER),
        null, null, ContactsContract.Contacts.TIMES_CONTACTED + " DESC")?.use { c ->
        buildList {
            while (c.moveToNext() && size < 5) {
                val id = c.getLong(0); val name = c.getString(2)
                val number = if (c.getInt(3) > 0) cr.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?", arrayOf("$id"), null)?.use { p -> if (p.moveToFirst()) p.getString(0) else null } else null
                if (name != null) add(Person(name.uppercase(), number, ContactsContract.Contacts.getLookupUri(id, c.getString(1))))
            }
        }
    }.orEmpty()
}.getOrDefault(emptyList())

/**
 * SEARCH: one field for units and their actions, people, signals, settings and math, plus the web and the Play Store.
 * Empty, it shows the recent searches and the most used units. Enter opens the top hit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalSearch(
    apps: List<AppEntry>, s: Settings, uses: Map<String, Int>, signals: List<Signal>, cuts: List<Pair<AppEntry, AppShortcut>>, icon: (String) -> ImageBitmap?,
    onLaunch: (String) -> Unit, onShortcut: (String, String) -> Unit, onSection: (String) -> Unit, onSettings: (String) -> Unit,
    onSignal: (Signal) -> Unit, onUpdate: ((Settings) -> Settings) -> Unit, onClose: () -> Unit, start: String = "",
) {
    val t = LocalTokens.current; val ctx = LocalContext.current
    BackHandler(onBack = onClose)
    var query by rememberSaveable { mutableStateOf(start) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val found = remember(query, apps, s, uses, cuts, signals) { find(query, apps, s, uses, cuts, signals) }
    val people by produceState(emptyList<Person>(), query, s.searchPeople) { value = if (s.searchPeople) withContext(Dispatchers.IO) { people(ctx, query.trim()) } else emptyList() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) onUpdate { it.copy(searchPeople = true) } }
    // a search is remembered once something it found is opened
    fun keep() { val q = query.trim(); if (q.isNotEmpty()) onUpdate { it.copy(recentSearches = (listOf(q) + it.recentSearches.filter { r -> !r.equals(q, true) }).take(6)) } }
    fun go(intent: Intent) { keep(); runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    fun launch(key: String) { keep(); onLaunch(key) }
    // AUTO LAUNCH, as in the INDEX: after a pause, open the one app the typed query names; only once you've typed here
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed, s.autoLaunch, query, apps) {
        if (!armed || !s.autoLaunch) return@LaunchedEffect
        val target = autoLaunchTarget(apps, s, query) ?: return@LaunchedEffect
        delay(AUTO_LAUNCH_DELAY_MS)
        armed = false
        launch(target.key)
    }

    Column(Modifier.fillMaxSize().background(t.bg.copy(alpha = .97f)).safeDrawingPadding().imePadding().padding(horizontal = Gap.Page, vertical = Gap.M)) {
        BasicTextField(query, { query = it; armed = true }, Modifier.fillMaxWidth().height(50.dp).focusRequester(focus).testTag("searchAll"), singleLine = true,
            textStyle = TextStyle(color = t.fg, fontSize = 14.sp, letterSpacing = 0.12.em, fontFamily = LocalTextFont.current), cursorBrush = SolidColor(t.fg),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { found.units.firstOrNull()?.let { launch(it.key) } }),
            decorationBox = { field ->
                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(17.dp)).background(softFill()).softBorder(RoundedCornerShape(17.dp)).padding(start = 14.dp, end = 6.dp),
                    Arrangement.spacedBy(Gap.S), Alignment.CenterVertically) {
                    LineIcon(Lucide.SEARCH, size = 16.dp, color = t.dim, stroke = 2f)
                    Box(Modifier.weight(1f), Alignment.CenterStart) { if (query.isEmpty()) HudText("SEARCH EVERYTHING", size = 13.sp, color = t.dim, spacing = 0.12.em); field() }
                    if (query.isNotEmpty()) HudButton({ query = "" }, Modifier.size(36.dp), label = "Clear") { LineIcon(Icons.CLOSE, size = 13.dp, color = t.dim) }
                }
            })
        Row(Modifier.fillMaxWidth().padding(top = Gap.S), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Chip("PEOPLE", s.searchPeople, "searchPeople") {
                if (s.searchPeople) onUpdate { it.copy(searchPeople = false) }
                else if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) onUpdate { it.copy(searchPeople = true) }
                else ask.launch(Manifest.permission.READ_CONTACTS)
            }
            Chip("WEB", s.searchWeb, "searchWeb") { onUpdate { it.copy(searchWeb = !it.searchWeb) } }
            Box(Modifier.weight(1f))
            Chip("CLOSE", false, "searchClose", Icons.CLOSE, onClose)
        }
        val q = query.trim()
        LazyColumn(Modifier.weight(1f).padding(top = Gap.S), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (q.isEmpty()) {
                if (s.recentSearches.isNotEmpty()) {
                    item { Label("RECENT") }
                    item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.recentSearches.forEach { r -> Chip(r.uppercase(), false, "recent_$r", Lucide.HISTORY) { query = r } }
                    } }
                }
                val top = apps.filter { it.key !in s.privateApps && it.key !in s.hidden }.sortedByDescending { uses[it.key] ?: 0 }.take(5)
                if (top.isNotEmpty()) {
                    item { Label("MOST USED") }
                    item { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { top.forEach { a -> UnitTile(a, s, icon) { launch(a.key) } } } }
                }
                item { Caption("UNITS · SETTINGS · PEOPLE · SIGNALS · MATH LIKE 12*8+4", Modifier.padding(top = Gap.M)) }
                return@LazyColumn
            }
            found.math?.let { answer ->
                item {
                    HudButton({ copy(ctx, answer.replace(",", "")); keep() }, Modifier.fillMaxWidth().softPanel(22.dp).testTag("mathAnswer"), label = "Copy $answer") {
                        Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            LitIcon(Lucide.EQUAL)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                HudText(q.replace("*", "×"), size = 8.sp, color = t.dim, spacing = 0.14.em)
                                HudText(answer, size = 24.sp, display = true, spacing = 0.em)
                            }
                            Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(t.fg), Alignment.Center) { LineIcon(Lucide.COPY, size = 14.dp, color = t.bg, stroke = 2f) }
                        }
                    }
                }
            }
            found.units.firstOrNull()?.let { a ->
                item {
                    Row(Modifier.fillMaxWidth().softPanel(22.dp).padding(14.dp).testTag("topHit"), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                        AppIcon(a.key, s, icon, 50.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            HudText(a.label(s), size = 15.sp, display = true, spacing = 0.04.em, raw = true)
                            HudText("TOP HIT · ENTER OPENS IT", size = 7.sp, color = t.dim, spacing = 0.16.em)
                        }
                        HudButton({ launch(a.key) }, Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(t.fg).testTag("openTop"), label = "Open ${a.label(s)}") {
                            HudText("OPEN", Modifier.padding(horizontal = 14.dp), size = 8.sp, color = t.bg, spacing = 0.2.em)
                        }
                    }
                }
            }
            if (found.units.size > 1) {
                item { Label("UNITS", found.units.size) }
                item { FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    found.units.drop(1).take(10).forEach { a -> UnitTile(a, s, icon) { launch(a.key) } }
                } }
            }
            if (found.cuts.isNotEmpty()) {
                item { Label("ACTIONS") }
                found.cuts.forEach { (a, c) -> item { Row1(c.label, a.label(s), { AppIcon(a.key, s, icon, 30.dp) }, Lucide.ARROW_UP_RIGHT) { keep(); onShortcut(a.key, c.id) } } }
            }
            if (people.isNotEmpty()) {
                item { Label("PEOPLE") }
                people.forEach { p ->
                    item {
                        Row(Modifier.fillMaxWidth().softPanel().padding(10.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                            HudButton({ go(Intent(Intent.ACTION_VIEW, p.uri)) }, Modifier.weight(1f), label = "Open ${p.name}") {
                                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
                                    Box(Modifier.size(34.dp)) { LitIcon(Lucide.USER, 34.dp) }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        HudText(p.name, size = 10.sp, spacing = 0.14.em)
                                        p.number?.let { HudText(it, size = 8.sp, color = t.dim, spacing = 0.06.em) }
                                    }
                                }
                            }
                            p.number?.let { n ->
                                Square(Lucide.PHONE, "Call ${p.name}") { go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n"))) }
                                Square(Lucide.MESSAGE, "Text ${p.name}") { go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$n"))) }
                            }
                        }
                    }
                }
            }
            if (found.signals.isNotEmpty()) {
                item { Label("SIGNALS") }
                found.signals.forEach { sig ->
                    val app = apps.firstOrNull { it.pkg == sig.pkg && it.userId == sig.userId }
                    item { Row1(sig.title.uppercase().ifBlank { sig.app.uppercase() }, if (s.previews) sig.text else "CONTENT HIDDEN", { if (app != null) AppIcon(app.key, s, icon, 30.dp) else LitIcon(Lucide.BELL) }) { keep(); onSignal(sig) } }
                }
            }
            if (found.sections.isNotEmpty()) {
                item { Label("SETTINGS") }
                found.sections.forEach { title -> item { Row1(title, "SYSTEM CONFIG · ${tileLines[title] ?: ""}", { LitIcon(sectionIcons[title] ?: Lucide.SYSTEM) }, Lucide.CHEVRON_RIGHT) { keep(); onSection(title) } } }
            }
            item { Label("ELSEWHERE") }
            item { Row1("IN SETTINGS", "EVERY SETTING THAT SAYS “${q.uppercase()}”", { LitIcon(Lucide.SYSTEM) }, Lucide.CHEVRON_RIGHT) { keep(); onSettings(q) } }
            if (s.searchWeb) {
                item { Row1("SEARCH THE WEB", "“${q.uppercase()}” · YOUR BROWSER", { LitIcon(Lucide.GLOBE) }, Lucide.ARROW_UP_RIGHT) {
                    go(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q).takeIf { it.resolveActivity(ctx.packageManager) != null }
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(q))))
                } }
                item { Row1("FIND AN APP", "“${q.uppercase()}” · PLAY STORE", { LitIcon(Lucide.STORE) }, Lucide.ARROW_UP_RIGHT) {
                    go(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(q))))
                } }
            }
            item { Box(Modifier.height(Gap.L)) }
        }
    }
}

private fun copy(ctx: Context, text: String) = runCatching {
    ctx.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Sentinel math", text))
}

@Composable
private fun Label(text: String, count: Int? = null) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().padding(top = Gap.M, bottom = 2.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(11.dp).clip(RoundedCornerShape(2.dp)).background(dev.tachyon.sentinel.ui.theme.LocalAccent.current))
        HudText(text, size = 9.sp, color = t.dim, spacing = 0.28.em)
        Box(Modifier.weight(1f).height(1.dp).background(t.line(.09f)))
        count?.let { HudText("$it", size = 8.sp, color = t.dim, spacing = 0.14.em) }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, tag: String, icon: String? = null, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(11.dp)
    HudButton(onClick, Modifier.height(30.dp).clip(shape).background(if (on) picked() else softFill()).then(if (on) Modifier else Modifier.softBorder(shape)).testTag(tag), label = text) {
        Row(Modifier.padding(horizontal = 11.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            icon?.let { LineIcon(it, size = 11.dp, color = if (on) onPicked() else t.fg, stroke = 2f) }
            HudText(text, size = 8.sp, color = if (on) onPicked() else t.fg, spacing = 0.14.em)
        }
    }
}

@Composable
private fun Square(path: String, label: String, onClick: () -> Unit) {
    val t = LocalTokens.current; val shape = RoundedCornerShape(11.dp)
    HudButton(onClick, Modifier.size(36.dp).clip(shape).background(t.line(.07f)), label = label) { LineIcon(path, size = 14.dp, stroke = 2f) }
}

@Composable
private fun UnitTile(a: AppEntry, s: Settings, icon: (String) -> ImageBitmap?, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.width(56.dp).testTag("searchUnit_${a.key}"), label = a.label(s)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppIcon(a.key, s, icon, 46.dp)
            HudText(a.label(s), size = 6.5.sp, color = t.dim, spacing = 0.1.em, raw = true)
        }
    }
}

/** A result row: its picture, its name, a line under it, and where it goes. */
@Composable
private fun Row1(title: String, line: String, lead: @Composable () -> Unit, end: String? = null, onClick: () -> Unit) {
    val t = LocalTokens.current
    HudButton(onClick, Modifier.fillMaxWidth().softPanel(), label = title) {
        Row(Modifier.fillMaxWidth().padding(10.dp, 10.dp), Arrangement.spacedBy(Gap.M), Alignment.CenterVertically) {
            Box(Modifier.size(30.dp), Alignment.Center) { lead() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HudText(title, size = 9.5.sp, spacing = 0.14.em)
                HudText(line, size = 8.sp, color = t.dim, spacing = 0.06.em)
            }
            end?.let { LineIcon(it, size = 14.dp, color = t.dim, stroke = 2f) }
        }
    }
}
