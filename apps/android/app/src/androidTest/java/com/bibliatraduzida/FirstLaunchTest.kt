package com.bibliatraduzida

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FirstLaunchTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = isolatedReader(compose, firstLaunch = true)

    @Test
    fun dismissingBooksHintPersistsAcrossRecreation() {
        compose.waitForTag("books-hint")
        compose.onNodeWithText("GÊNESIS").assertIsDisplayed()
        compose.onNodeWithText("Capítulo 1").assertIsDisplayed()
        compose.capture("22-tutorial")
        compose.onNodeWithTag("dismiss-hint").performClick()
        compose.onNodeWithTag("books-hint").assertDoesNotExist()
        val preferences = compose.activity.getSharedPreferences("reader", Context.MODE_PRIVATE)
        assertTrue(preferences.getBoolean("booksHintSeen", false))
        compose.activityRule.scenario.recreate()
        compose.waitForTag("chapter")
        compose.onNodeWithTag("books-hint").assertDoesNotExist()
    }
}
