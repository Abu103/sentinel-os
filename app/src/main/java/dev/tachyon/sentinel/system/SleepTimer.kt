package dev.tachyon.sentinel.system

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Pauses whatever is playing at a set time; lives as long as the app does. */
object SleepTimer {
    val choices = listOf(0, 15, 30, 60, -1)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private val _end = MutableStateFlow<Long?>(null)
    /** Wall-clock time the music stops, or null when off. */
    val end: StateFlow<Long?> = _end
    var choice = 0; private set

    fun set(choice: Int, at: Long?) {
        job?.cancel(); this.choice = if (at == null) 0 else choice; _end.value = at
        job = at?.let { scope.launch { delay(it - System.currentTimeMillis()); SignalsListener.pause(); _end.value = null; this@SleepTimer.choice = 0 } }
    }
}
