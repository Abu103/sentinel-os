package dev.tachyon.sentinel.system

import android.content.Context
import android.os.UserHandle
import android.os.UserManager

/** WORK PROFILE TAB: the work profile behind a userId, whether it's paused, and pausing it (Android lets only the default home do that). */
object WorkProfile {
    private fun handle(userId: Int): UserHandle = UserHandle.getUserHandleForUid(userId * 100_000)

    fun paused(ctx: Context, userId: Int): Boolean =
        runCatching { ctx.getSystemService(UserManager::class.java).isQuietModeEnabled(handle(userId)) }.getOrDefault(false)

    /** True when Android took the change; it asks for the work PIN itself when turning work apps back on. */
    fun pause(ctx: Context, userId: Int, on: Boolean): Boolean =
        runCatching { ctx.getSystemService(UserManager::class.java).requestQuietModeEnabled(on, handle(userId)) }.getOrDefault(false)
}
