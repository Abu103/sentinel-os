package dev.tachyon.sentinel.system

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.util.SparseIntArray
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.ceil

/** WIDGETS: Android's and apps' own widgets on CLASSIC's pages, hosted by Sentinel. */
object AppWidgets {
    private const val HOST_ID = 0x5E17
    private var host: AppWidgetHost? = null
    fun host(ctx: Context) = host ?: AppWidgetHost(ctx.applicationContext, HOST_ID).also { host = it }
    fun manager(ctx: Context): AppWidgetManager = AppWidgetManager.getInstance(ctx)

    /** Every widget the phone's apps offer, by app then name. */
    fun providers(ctx: Context): List<AppWidgetProviderInfo> = runCatching {
        manager(ctx).installedProviders.sortedWith(compareBy({ it.provider.packageName }, { it.loadLabel(ctx.packageManager) }))
    }.getOrDefault(emptyList())

    /** The cells a widget wants on CLASSIC's four-column grid, kept within 2 × 1 and 4 × 4. */
    fun cells(info: AppWidgetProviderInfo): Pair<Int, Int> =
        (info.targetCellWidth.takeIf { it > 0 } ?: ceil(info.minWidth / 80.0).toInt()).coerceIn(2, 4) to
            (info.targetCellHeight.takeIf { it > 0 } ?: ceil(info.minHeight / 100.0).toInt()).coerceIn(1, 4)

    /** A widget picked and waiting to be bound (and set up, if it asks), then placed on [page]. */
    data class Ask(val id: Int, val info: AppWidgetProviderInfo, val page: Int, val room: Int)
    val asks = MutableStateFlow<Ask?>(null)

    fun pick(ctx: Context, info: AppWidgetProviderInfo, page: Int, room: Int) { asks.value = Ask(host(ctx).allocateAppWidgetId(), info, page, room) }
    fun remove(ctx: Context, id: Int) = runCatching { host(ctx).deleteAppWidgetId(id) }

    /** The widget's view, with the palette handed to it so Material You widgets take Sentinel's colors. */
    fun view(ctx: Context, id: Int, accent: Int, ink: Int, ground: Int): AppWidgetHostView? = runCatching {
        val info = manager(ctx).getAppWidgetInfo(id) ?: return null
        host(ctx).createView(ctx, id, info).apply {
            setColorResources(SparseIntArray().apply {
                listOf(android.R.color.system_accent1_100, android.R.color.system_accent1_200, android.R.color.system_accent1_500, android.R.color.system_accent1_600).forEach { put(it, accent) }
                listOf(android.R.color.system_neutral1_900, android.R.color.system_neutral1_800).forEach { put(it, ground) }
                listOf(android.R.color.system_neutral1_10, android.R.color.system_neutral1_50).forEach { put(it, ink) }
            })
        }
    }.getOrNull()
}

/** Binds the picked widget (asking Android once if it must), opens its setup when it has one, then places it with [place]. */
@Composable
fun WidgetBinder(place: (page: Int, room: Int, code: String) -> Unit) {
    val ctx = LocalContext.current
    val placeNow by rememberUpdatedState(place)
    val ask by AppWidgets.asks.collectAsState()
    fun done(a: AppWidgets.Ask) { val (c, r) = AppWidgets.cells(a.info); placeNow(a.page, a.room, "aw:${a.id}@${c}x$r"); AppWidgets.asks.value = null }
    fun drop(a: AppWidgets.Ask) { AppWidgets.remove(ctx, a.id); AppWidgets.asks.value = null }
    val configure = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        AppWidgets.asks.value?.let { if (r.resultCode == Activity.RESULT_OK) done(it) else drop(it) }
    }
    fun setUp(a: AppWidgets.Ask) {
        val c = a.info.configure ?: return done(a)
        runCatching { configure.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(c).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, a.id)) }.onFailure { done(a) }
    }
    val bind = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        AppWidgets.asks.value?.let { if (r.resultCode == Activity.RESULT_OK) setUp(it) else drop(it) }
    }
    LaunchedEffect(ask) {
        val a = ask ?: return@LaunchedEffect
        if (AppWidgets.manager(ctx).bindAppWidgetIdIfAllowed(a.id, a.info.profile, a.info.provider, null)) setUp(a)
        else bind.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, a.id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, a.info.provider).putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, a.info.profile))
    }
}
