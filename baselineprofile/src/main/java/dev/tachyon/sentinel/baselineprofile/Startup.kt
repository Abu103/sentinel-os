package dev.tachyon.sentinel.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Cold starts with no ahead-of-time code against starts with the profile, so the gain shows as numbers. */
@RunWith(AndroidJUnit4::class)
class Startup {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun none() = start(CompilationMode.None())
    @Test fun profiled() = start(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun start(mode: CompilationMode) = rule.measureRepeated(SENTINEL, listOf(StartupTimingMetric()), mode, StartupMode.COLD, iterations = 10,
        setupBlock = { pressHome() }) { startActivityAndWait() }
}
