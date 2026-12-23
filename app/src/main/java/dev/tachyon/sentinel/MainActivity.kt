package dev.tachyon.sentinel

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import android.content.pm.ActivityInfo
import android.app.role.RoleManager
import dev.tachyon.sentinel.system.AccessCard
import dev.tachyon.sentinel.system.readAccess
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.tachyon.sentinel.ui.HudApp

class MainActivity : ComponentActivity() {
    private val vm: HudViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        dev.tachyon.sentinel.system.CrashLog.install(this)
        super.onCreate(savedInstanceState)
        dev.tachyon.sentinel.system.Sounds.load(this)
        dev.tachyon.sentinel.system.Battery.start(this)
        dev.tachyon.sentinel.system.Steps.start(this)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this) {} // home never closes on Back; Compose handlers sit on top
        // icons load from the app list everywhere, so the DOCK page can draw the real dock
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                dev.tachyon.sentinel.ui.home.LocalAppIcon provides { k, st -> vm.repo.icon(k, st.iconPack, st.customIcons[k]) },
                dev.tachyon.sentinel.ui.home.LocalMonoIcon provides vm.repo::monoIcon,
            ) {
                HudApp(vm, ::isHome, ::requestHome)
            }
        }
        // upright unless ROTATE is on, or STANDBY is on and the phone is charging, so it can turn sideways into the bedside clock
        lifecycleScope.launch {
            // STANDBY only turns plain home sideways: the INDEX, settings or a sheet stay upright
            kotlinx.coroutines.flow.combine(vm.ui.map { Triple(it.settings.rotate, it.settings.standby, it.nav == Nav()) }, dev.tachyon.sentinel.system.Battery.state.map { it?.charging == true }) { (rotate, standby, home), charging ->
                rotate || (standby && charging && home)
            }.distinctUntilChanged().collect {
                requestedOrientation = if (it) ActivityInfo.SCREEN_ORIENTATION_FULL_USER else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
        // first run: ask to be the home app, then explain notification access once
        val prefs = getPreferences(MODE_PRIVATE)
        if (!isHome() && !prefs.getBoolean("askedHome", false)) {
            prefs.edit().putBoolean("askedHome", true).apply()
            requestHome()
        }
        if (!readAccess(this).notifications && !prefs.getBoolean("askedSignals", false)) {
            prefs.edit().putBoolean("askedSignals", true).apply()
            vm.showCard(AccessCard.SIGNALS)
        }
    }

    private val askHome = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    private val roles get() = getSystemService(RoleManager::class.java)

    private fun isHome() = roles.isRoleHeld(RoleManager.ROLE_HOME)

    /** System "default home app" prompt; falls back to the home settings screen if the prompt is unavailable. */
    private fun requestHome() {
        if (roles.isRoleAvailable(RoleManager.ROLE_HOME) && !isHome()) askHome.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
        else startActivity(android.content.Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
    }

    override fun onResume() {
        super.onResume()
        vm.refreshAccess()
        vm.wxResume()
    }


    // pressing Home while already home returns to the clean home screen
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        vm.open(View.HOME)
    }
}
