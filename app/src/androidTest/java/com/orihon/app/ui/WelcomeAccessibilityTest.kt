package com.orihon.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.orihon.app.data.OrihonRepository
import java.time.ZonedDateTime
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WelcomeAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun setupActionsStayVisibleOnSmallScreenWithLargeText() {
        var dismissed = false
        compose.setContent {
            val context = LocalContext.current
            val repository = remember { OrihonRepository(context) }
            val config = Configuration(LocalConfiguration.current).apply { screenHeightDp = 480; screenWidthDp = 320 }
            CompositionLocalProvider(LocalConfiguration provides config,
                LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                OrihonTheme() {
                    Welcome(repository, ZonedDateTime.now(), onStart = {}, onSkip = { dismissed = true; true })
                }
            }
        }
        compose.onNodeWithText("Get started").assertIsDisplayed()
        compose.onNodeWithText("Skip setup").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(dismissed) }
    }
}
