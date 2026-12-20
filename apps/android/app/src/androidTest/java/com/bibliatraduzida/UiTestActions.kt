package com.bibliatraduzida

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule

// A atividade lê a posição ao nascer e a salva ao sair. Isolar todo esse intervalo.
internal fun isolatedReader(activity: TestRule, firstLaunch: Boolean = false): RuleChain {
    val preferences = object : ExternalResource() {
        private val reader by lazy {
            InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("reader", Context.MODE_PRIVATE)
        }
        private lateinit var previous: Map<String, *>

        override fun before() {
            previous = reader.all
            val setup = reader.edit().clear()
            if (!firstLaunch) setup.putBoolean("booksHintSeen", true)
            check(setup.commit())
        }

        override fun after() {
            val restore = reader.edit().clear()
            for ((key, value) in previous) {
                when (value) {
                    is Boolean -> restore.putBoolean(key, value)
                    is Int -> restore.putInt(key, value)
                    is Long -> restore.putLong(key, value)
                    is Float -> restore.putFloat(key, value)
                    is String -> restore.putString(key, value)
                    is Set<*> -> restore.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
            check(restore.commit())
        }
    }
    return RuleChain.outerRule(preferences).around(activity)
}

internal fun ComposeTestRule.waitForTag(tag: String) {
    waitUntil(timeoutMillis = 15_000) {
        onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }
    onNodeWithTag(tag).assertIsDisplayed()
}

internal fun ComposeTestRule.choose(list: String, tag: String) {
    onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
    onNodeWithTag(tag).performClick()
}

internal fun ComposeTestRule.capture(name: String) {
    if (InstrumentationRegistry.getArguments().getString("evidence") != "true") return
    waitForIdle()
    // A captura usa a janela do sistema, inclusive a animação de entrada da folha.
    android.os.SystemClock.sleep(300)
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val image = instrumentation.uiAutomation.takeScreenshot()
    File(instrumentation.targetContext.cacheDir, "$name.png").outputStream().use {
        image.compress(Bitmap.CompressFormat.PNG, 100, it)
    }
    image.recycle()
}
