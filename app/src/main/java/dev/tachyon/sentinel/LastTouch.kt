package dev.tachyon.sentinel

import android.app.ActivityOptions
import android.graphics.Rect
import android.os.Bundle
import java.lang.ref.WeakReference

/** OPEN FROM THE ICON: where the last finger came down, so an app can grow out of the icon that was tapped. */
object LastTouch {
    @Volatile var x = -1f
    @Volatile var y = -1f
    var view: WeakReference<android.view.View>? = null
    private const val HALF = 56

    /** Where the touch was on the screen, for Android's record of what launched the app. */
    fun bounds(): Rect? {
        val v = view?.get() ?: return null
        if (x < 0) return null
        val at = IntArray(2).also(v::getLocationOnScreen)
        return Rect(at[0] + x.toInt() - HALF, at[1] + y.toInt() - HALF, at[0] + x.toInt() + HALF, at[1] + y.toInt() + HALF)
    }

    /** The grow-out-of-the-icon animation, from the touch point. */
    fun options(): Bundle? {
        val v = view?.get() ?: return null
        if (x < 0) return null
        return ActivityOptions.makeScaleUpAnimation(v, x.toInt() - HALF, y.toInt() - HALF, HALF * 2, HALF * 2).toBundle()
    }
}
