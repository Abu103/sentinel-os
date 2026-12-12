package dev.tachyon.sentinel.system

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dev.tachyon.sentinel.R

/** Sentinel's own tap sound. Android's click is muted whenever the phone's "Touch sounds" setting is off. */
object Sounds {
    private var pool: SoundPool? = null
    private var tick = 0

    fun load(ctx: Context) {
        if (pool != null) return
        pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
        ).build().also { tick = it.load(ctx.applicationContext, R.raw.tick, 1) }
    }

    /** A soft, short tock at a third of the volume; a hold plays it lower. */
    fun tap(long: Boolean) { pool?.play(tick, .3f, .3f, 1, 0, if (long) .8f else 1f) }
}
