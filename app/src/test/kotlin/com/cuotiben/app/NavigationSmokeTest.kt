package com.cuotiben.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * L3 冒烟：4 个 Tab 可点击并切换到对应页面。不替代真机 L4。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = SnapErrBookApplication::class)
class NavigationSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsOnScanAndSwitchesTabs() {
        rule.onNodeWithText("拍照录题").assertIsDisplayed()

        rule.onNodeWithText("错题").performClick()
        rule.onNodeWithText("搜索题干 / 答案 / 解析").assertIsDisplayed()

        rule.onNodeWithText("复习").performClick()
        rule.onNodeWithText("今日没有待复习").assertIsDisplayed()

        rule.onNodeWithText("设置").performClick()
        rule.onNodeWithText("科目管理").assertIsDisplayed()

        rule.onNodeWithText("拍照").performClick()
        rule.onNodeWithText("拍照录题").assertIsDisplayed()
    }
}
