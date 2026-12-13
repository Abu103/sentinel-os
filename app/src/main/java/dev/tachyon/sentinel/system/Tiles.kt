package dev.tachyon.sentinel.system

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.tachyon.sentinel.data.Night
import dev.tachyon.sentinel.data.Settings
import dev.tachyon.sentinel.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** A quick settings tile that shows and flips one launcher setting. */
abstract class SettingTile(private val on: (Settings) -> Boolean, private val flip: (Settings) -> Settings) : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watching: Job? = null
    private val store by lazy { SettingsStore(applicationContext) }

    override fun onStartListening() {
        watching = scope.launch { store.settings.collect { s -> qsTile?.run { state = if (on(s)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; updateTile() } } }
    }
    override fun onStopListening() { watching?.cancel() }
    override fun onClick() { scope.launch { store.update(flip) } }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

class SilentTile : SettingTile({ it.silent }, { it.copy(silent = !it.silent) })

/** Night mode on or off by hand; a schedule counts as off here, so a tap turns it on. */
class NightTile : SettingTile({ it.night == Night.ON }, { it.copy(night = if (it.night == Night.ON) Night.OFF else Night.ON) })
