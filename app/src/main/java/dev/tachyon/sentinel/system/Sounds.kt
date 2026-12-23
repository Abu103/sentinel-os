package dev.tachyon.sentinel.system

import kotlinx.coroutines.delay
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dev.tachyon.sentinel.R
import dev.tachyon.sentinel.View

/** The moments that have a sound of their own, besides the tap. */
enum class Cue(val res: Int) { OPEN(R.raw.ui_open), CLOSE(R.raw.ui_close), LAUNCH(R.raw.ui_launch), ON(R.raw.ui_on), OFF(R.raw.ui_off) }

/** The sound for moving between screens: opening the INDEX or settings, coming back home, launching an app. */
fun cueFor(from: View, to: View): Cue? = when {
    from == to -> null
    to == View.HOME -> Cue.CLOSE
    else -> Cue.OPEN
}

/** Sentinel's own UI sounds. Android's click is muted whenever the phone's "Touch sounds" setting is off. */
object Sounds {
    private var pool: SoundPool? = null
    private var tick = 0
    private val cues = IntArray(Cue.entries.size)
    private var boot = 0
    /** Whether the start-up sound has loaded; the start-up waits a moment for it so the two begin together. */
    @Volatile var bootReady = false; private set

    fun load(ctx: Context) {
        if (pool != null) return
        pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
        ).build().also { p ->
            tick = p.load(ctx.applicationContext, R.raw.tick, 1)
            Cue.entries.forEach { cues[it.ordinal] = p.load(ctx.applicationContext, it.res, 1) }
            p.setOnLoadCompleteListener { _, id, status -> if (id == boot && status == 0) bootReady = true }
            boot = p.load(ctx.applicationContext, R.raw.boot, 1)
        }
    }

    /** A soft, short tock at a third of the volume; a hold plays it lower. */
    fun tap(long: Boolean) { pool?.play(tick, .3f, .3f, 1, 0, if (long) .8f else 1f) }

    fun play(cue: Cue) { pool?.play(cues[cue.ordinal], .3f, .3f, 1, 0, 1f) }

    /** The start-up's own sound, timed to its 2.9 s: a low rise, a thock as the star lands, a knock per letter, a "ready", a settle into home. */
    fun startUp(): Int = pool?.play(boot, .4f, .4f, 2, 0, 1f) ?: 0

    /** Fades [stream] out over a quarter of a second, for a skipped start-up. */
    suspend fun fadeOut(stream: Int) {
        val p = pool ?: return
        for (i in 9 downTo 0) { p.setVolume(stream, .04f * i, .04f * i); delay(25) }
        p.stop(stream)
    }
}
