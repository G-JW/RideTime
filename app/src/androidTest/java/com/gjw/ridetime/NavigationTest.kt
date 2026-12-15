package com.gjw.ridetime

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun safeHomeAndSettingsSurviveRecreation() {
        ui.waitUntil(5000) { ui.onAllNodesWithText("应用设置").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("开始骑行").assertExists()
        ui.onNodeWithText("应用设置").performClick()
        ui.onNodeWithText("提醒时间").assertExists()
        ui.activityRule.scenario.recreate()
        ui.waitUntil(5000) { ui.onAllNodesWithText("提醒时间").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("返回").performClick()
        ui.onNodeWithText("开始骑行").assertIsEnabled()
    }
}
