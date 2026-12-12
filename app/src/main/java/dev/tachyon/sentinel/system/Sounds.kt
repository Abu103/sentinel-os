package dev.tachyon.sentinel.system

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
    to == View.LAUNCH -> Cue.LAUNCH
    to == View.HOME -> if (from == View.LAUNCH) null else Cue.CLOSE
    else -> Cue.OPEN
}

/** Sentinel's own UI sounds. Android's click is muted whenever the phone's "Touch sounds" setting is off. */
object Sounds {
    private var pool: SoundPool? = null
    private var tick = 0
    private val cues = IntArray(Cue.entries.size)

    fun load(ctx: Context) {
        if (pool != null) return
        pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
        ).build().also { p ->
            tick = p.load(ctx.applicationContext, R.raw.tick, 1)
            Cue.entries.forEach { cues[it.ordinal] = p.load(ctx.applicationContext, it.res, 1) }
        }
    }

    /** A soft, short tock at a third of the volume; a hold plays it lower. */
    fun tap(long: Boolean) { pool?.play(tick, .3f, .3f, 1, 0, if (long) .8f else 1f) }

    fun play(cue: Cue) { pool?.play(cues[cue.ordinal], .3f, .3f, 1, 0, 1f) }
}
