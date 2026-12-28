package com.bibliatraduzida.macrobenchmark

import android.content.Intent
import android.net.Uri
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test

class ReadingBenchmark {
    @get:Rule val benchmark = MacrobenchmarkRule()

    private val target = "com.bibliatraduzida.benchmark"

    private fun MacrobenchmarkScope.open(path: String, title: String) {
        val link = Uri.parse("https://bibliatraduzida.com/figueiredo/$path")
        startActivityAndWait(Intent(Intent.ACTION_VIEW, link).setPackage(target))
        check(device.wait(Until.hasObject(By.text(title)), 20_000)) { "Passagem ausente: $title" }
    }

    @Test
    fun coldGenesis() = benchmark.measureRepeated(
        packageName = target,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.None(),
        startupMode = StartupMode.COLD,
        iterations = 5,
        setupBlock = { pressHome() },
    ) {
        open("genesis/1/", "Capítulo 1")
    }

    @Test
    fun scrollFourEditions() = benchmark.measureRepeated(
        packageName = target,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.None(),
        iterations = 3,
        setupBlock = {
            open("salmos/118/?compare=all", "Salmo 118")
            check(device.wait(Until.hasObject(By.desc("Comparar edições, mais 3 edições")), 10_000))
            device.waitForIdle()
        },
    ) {
        val x = device.displayWidth / 2
        val y = device.displayHeight
        repeat(3) {
            check(device.swipe(x, y * 4 / 5, x, y / 4, 30))
            device.waitForIdle()
        }
    }
}
