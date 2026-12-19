package dev.tachyon.sentinel.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val SENTINEL = "dev.tachyon.sentinel"

/** What most people do after unlocking: the home, the app index and back, the signals and back. */
fun MacrobenchmarkScope.walk() {
    // a fresh install shows the welcome tour once; skipping it saves that, so the next rounds start at home
    device.wait(Until.findObject(By.text("SKIP TOUR")), 4_000)?.click()
    device.waitForIdle()
    // after 05:00 the day's briefing rises over home first; reading it and putting it away is part of the morning
    device.wait(Until.findObject(By.text("PUT AWAY")), 3_000)?.click()
    device.waitForIdle()
    val x = device.displayWidth / 2; val h = device.displayHeight
    device.swipe(x, h * 3 / 5, x, h / 5, 20) // up from above the dock: the index
    device.waitForIdle()
    device.swipe(x, h * 3 / 4, x, h / 4, 10) // a fling through the list
    device.waitForIdle()
    device.pressBack()
    device.waitForIdle()
    device.swipe(x, h / 6, x, h * 3 / 4, 20) // down: the signals
    device.waitForIdle()
    device.pressBack()
    device.waitForIdle()
}
