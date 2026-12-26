package com.gjw.ridetime

import android.content.Intent
import android.content.pm.ShortcutManager
import org.junit.Assert.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun shortcutsAreRegisteredAndSettingsBypassesDesktop() {
        val activity = ui.activity
        val manager = requireNotNull(activity.getSystemService(ShortcutManager::class.java))
        val shortcuts = manager.manifestShortcuts.associateBy { it.id }
        val settings = requireNotNull(shortcuts["open_settings"]?.intent)
        assertEquals(EntryActivity.SETTINGS, settings.action)
        assertEquals(EntryActivity.HOME, shortcuts["open_home"]?.intent?.action)
        assertEquals(activity.packageName, settings.component?.packageName)
        assertEquals(EntryActivity::class.java.name, settings.component?.className)
        // The shortcut action wins even if a caller supplies a forged desktop event.
        activity.startActivity(Intent(settings).setFlags(0).putExtra(EntryActivity.DESKTOP, true))
        ui.waitUntil(5000) { ui.onAllNodesWithText("启动模式").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }
        ui.onNodeWithText("添加设置到桌面").assertDoesNotExist()
        ui.onNodeWithText("开始骑行").assertDoesNotExist()
    }

    @Test fun safeHomeAndSettingsSurviveRecreation() {
        ui.waitUntil(5000) { ui.onAllNodesWithContentDescription("应用设置").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }
        ui.onNodeWithText("开始骑行").assertExists()
        ui.onNodeWithContentDescription("应用设置").performClick()
        ui.onNodeWithText("高级设置").performScrollTo().performClick()
        ui.onNodeWithText("提醒时间").assertExists()
        ui.activityRule.scenario.recreate()
        ui.waitUntil(5000) { ui.onAllNodesWithText("提醒时间").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }
        ui.onNodeWithContentDescription("返回").performClick()
        ui.onNodeWithContentDescription("返回").performClick()
        ui.onNodeWithText("开始骑行").assertIsEnabled()
    }
}
