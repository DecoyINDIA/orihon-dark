package com.orihon.app.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.orihon.app.MainActivity
import com.orihon.app.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrihonSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun welcomeSetupSurvivesActivityRecreation() {
        fun text(id: Int) = compose.activity.getString(id)
        fun click(id: Int) = compose.onNode(hasText(text(id)) and hasClickAction()).performClick()
        if (compose.onAllNodesWithText(text(R.string.ui_get_started)).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText(text(R.string.ui_a_year_folded_686d24)).assertIsDisplayed()
            click(R.string.ui_get_started)
            click(R.string.ui_continue_31fbef)
            compose.onNodeWithText(text(R.string.ui_where_the_clock_lives_8723bf)).assertIsDisplayed()
            compose.onNode(hasText(text(R.string.ui_explore_orihon_first_cd4daf)) and hasClickAction())
                .performScrollTo().assertIsDisplayed().performClick()
        }
        click(R.string.ui_year_book_806c08)
        click(R.string.ui_clock_93ff92)
        click(R.string.ui_settings_74a883)
        compose.onNodeWithText("Restore purchases").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.ui_make_room_for_paper_56123f)).assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(text(R.string.ui_get_started)).assertDoesNotExist()
        click(R.string.ui_settings_74a883)
        click(R.string.ui_today_2b065c)
    }
}
