package com.gjw.ridetime

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.gjw.ridetime.data.*
import com.gjw.ridetime.ride.*
import com.gjw.ridetime.ui.home.Home
import com.gjw.ridetime.ui.settings.Settings
import com.gjw.ridetime.ui.theme.RideTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun defaultsValidationConfirmationAndTheme() {
        var settings by mutableStateOf(UserSettings())
        ui.setContent {
            RideTheme(settings.themeMode == ThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Settings(settings, mapOf("meituan" to R.string.meituan), { settings = it }, {}) {}
                }
            }
        }
        fun click(text: String) = ui.onNodeWithText(text).performScrollTo().performClick()
        ui.onNodeWithText("手动开始").assertExists()
        click("提醒时间")
        ui.onNode(hasSetTextAction()).performTextReplacement("181")
        ui.onNodeWithText("确认").assertIsNotEnabled()
        ui.onNodeWithText("取消").performClick()
        click("启动模式")
        ui.onNodeWithText("打开应用自动开始").performClick()
        ui.runOnIdle { assertEquals(LaunchMode.MANUAL, settings.launchMode) }
        ui.onNodeWithText("确认").performClick()
        ui.runOnIdle { assertEquals(LaunchMode.AUTO, settings.launchMode) }
        click("外观")
        ui.onNodeWithText("深色").performClick()
        ui.runOnIdle { assertEquals(ThemeMode.DARK, settings.themeMode) }
    }

    @Test fun missingClock() {
        ui.setContent {
            Home(50, R.string.meituan, LaunchState(Stage.ClockUnavailable), {}, {}, {}, LaunchMode.MANUAL, {})
        }
        ui.onNodeWithText("系统时钟无法自动设置", substring = true).assertExists()
        ui.onNodeWithText("继续打开美团").assertExists()
    }
}
