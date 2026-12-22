package com.marcvales.noscreen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensToHomeScreen() {
        assertEquals("com.marcvales.noscreen", compose.activity.packageName)
        compose.onNodeWithText("noscreen").assertIsDisplayed()
        compose.onNodeWithText("Your rules will appear here.").assertIsDisplayed()
    }
}
