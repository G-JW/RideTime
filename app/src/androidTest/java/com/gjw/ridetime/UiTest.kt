package com.gjw.ridetime

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.gjw.ridetime.data.*
import com.gjw.ridetime.bike.Platform
import com.gjw.ridetime.ride.*
import com.gjw.ridetime.ui.home.Home
import com.gjw.ridetime.ui.settings.*
import com.gjw.ridetime.ui.theme.RideTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun defaultsValidationConfirmationAndTheme() {
        var settings by mutableStateOf(UserSettings())
        var advanced by mutableStateOf(false)
        ui.setContent {
            RideTheme(settings.themeMode == ThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (advanced) AdvancedSettings(settings) { settings = it }
                    else Settings(settings, Platform.entries.associate { it.id to it.label }, { settings = it }, { advanced = true }, {}) {}
                }
            }
        }
        fun click(text: String) = ui.onNodeWithText(text).performScrollTo().performClick()
        ui.onNodeWithText("手动开始").assertExists()
        click("高级设置")
        click("再次启动间隔")
        click("30 秒")
        ui.onNodeWithText("确认").performClick()
        ui.runOnIdle { assertEquals(30, settings.returnSeconds) }
        click("提醒时间")
        ui.onNode(hasSetTextAction()).assertDoesNotExist()
        click("30 分钟")
        ui.onNodeWithContentDescription("增加 1 分钟").performClick()
        ui.onNodeWithText("确认").performClick()
        ui.runOnIdle { assertEquals(31, settings.reminderMinutes) }
        click("提醒时间")
        click("手动输入")
        ui.onNode(hasSetTextAction()).performTextReplacement("181")
        ui.onNodeWithText("确认").assertIsNotEnabled()
        ui.onNodeWithText("取消").performClick()
        ui.runOnIdle { advanced = false }
        click("平台")
        ui.onNodeWithText("哈啰单车").performClick()
        ui.runOnIdle {
            assertEquals("hellobike", settings.providerId)
            assertEquals(31, settings.reminderMinutes)
        }
        click("高级设置")
        click("扫码延迟")
        click("1.5 秒")
        ui.onNodeWithText("取消").performClick()
        ui.runOnIdle { assertEquals(1000, settings.scanDelayMs) }
        click("扫码延迟")
        click("2.0 秒")
        ui.onNodeWithText("确认").performClick()
        ui.runOnIdle { assertEquals(2000, settings.scanDelayMs) }
        ui.runOnIdle { advanced = false }
        click("启动模式")
        ui.onNodeWithText("打开应用自动开始").performClick()
        ui.runOnIdle { assertEquals(LaunchMode.MANUAL, settings.launchMode) }
        ui.onNodeWithText("确认").performClick()
        ui.runOnIdle { assertEquals(LaunchMode.AUTO, settings.launchMode) }
        click("自动打开单车平台")
        ui.onNodeWithText("扫码延迟").assertDoesNotExist()
        ui.runOnIdle {
            assertFalse(settings.autoOpenPlatform)
            assertEquals(LaunchMode.AUTO, settings.launchMode)
            assertEquals(2000, settings.scanDelayMs)
        }
        click("自动打开单车平台")
        click("高级设置")
        ui.onNodeWithText("扫码延迟").assertExists()
        ui.runOnIdle { assertTrue(settings.autoOpenPlatform) }
        ui.runOnIdle { advanced = false }
        click("外观")
        ui.onNodeWithText("深色").performClick()
        ui.runOnIdle { assertEquals(ThemeMode.DARK, settings.themeMode) }
    }

    @Test fun independentTimerShowsFinishedDuration() {
        ui.setContent {
            RideTheme(false) {
                com.gjw.ridetime.ui.home.StopwatchHome(Stopwatch(result = 3661000), false, {}, {})
            }
        }
        ui.onNodeWithText("01:01:01").assertExists()
        ui.onNodeWithText("开始下一次骑行").assertIsEnabled()
        ui.onNodeWithText("切换单车平台").assertExists()
    }

    @Test fun successfulHandoffOnlyShowsActionsAndAllowsAnotherRide() {
        var starts = 0
        var scans = 0
        ui.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Home(50, R.string.meituan, LaunchState(Stage.Attempted, sent = true),
                    { starts++ }, {}, { scans++ }, LaunchMode.MANUAL, {}, {})
            }
        }
        ui.onNodeWithText("查看系统倒计时").assertExists()
        ui.onNodeWithText("继续打开美团单车").performScrollTo().performClick()
        ui.onNodeWithText("开始骑行").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(1, starts); assertEquals(1, scans) }
    }

    @Test fun manualOpenButtonOnlyScans() {
        var scans = 0
        ui.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Home(50, R.string.meituan, LaunchState(Stage.AwaitingManualOpen, sent = true),
                    { error("second timer") }, {}, { scans++ }, LaunchMode.AUTO, {}, {})
            }
        }
        ui.onNodeWithText("打开美团单车").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(1, scans) }
    }

    @Test fun missingClock() {
        ui.setContent {
            Home(50, R.string.meituan, LaunchState(Stage.ClockUnavailable), {}, {}, {}, LaunchMode.MANUAL, {}, {})
        }
        ui.onNodeWithText("系统时钟无法自动设置", substring = true).assertExists()
        ui.onNodeWithText("继续打开美团单车").assertExists()
    }
}
