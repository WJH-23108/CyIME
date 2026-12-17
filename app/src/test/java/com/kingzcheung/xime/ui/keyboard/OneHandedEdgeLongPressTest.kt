package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * 单手贴边时最外列字母的长按换边：长按触发换边、不再打字；点按照旧。
 * 原来的字母气泡（大小写）也在这三个键上让位给换边，但只在单手停靠时。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-xhdpi")
class OneHandedEdgeLongPressTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        longPressItems: List<String>?,
        onSwitch: () -> Unit,
        onTap: () -> Unit,
    ) {
        AppFonts.initialize(ApplicationProvider.getApplicationContext<Application>())
        rule.setContent {
            CompositionLocalProvider(
                LocalKeyboardInputPreferences provides KeyboardInputPreferences(
                    letterLongPressMenu = longPressItems != null,
                ),
            ) {
                SwipeableKeyButton(
                    text = "l",
                    onClick = onTap,
                    backgroundColor = Color.Black,
                    textColor = Color.White,
                    modifier = Modifier.size(96.dp, 56.dp).testTag("edge-key"),
                    longPressItems = longPressItems,
                    longPressCenterItems = longPressItems?.take(2).orEmpty(),
                    longPressOverride = onSwitch,
                )
            }
        }
        rule.waitForIdle()
    }

    private fun hold() {
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(100)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test fun `edge long press switches side instead of typing`() {
        var switches = 0
        var taps = 0
        show(longPressItems = null, onSwitch = { switches++ }, onTap = { taps++ })
        hold()
        assertEquals(1, switches)
        assertEquals("长按换边不应当成点按再打一个 l", 0, taps)

        // 点按照旧出字母，不被长按换边抢走。
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(1, switches)
        assertEquals(1, taps)
    }

    @Test fun `edge long press wins over the existing letter bubble only when routed`() {
        var switches = 0
        var taps = 0
        show(longPressItems = listOf("L", "l"), onSwitch = { switches++ }, onTap = { taps++ })
        hold()
        assertEquals(1, switches)
        assertEquals("不该再从字母气泡里选一个 l/L 上屏", 0, taps)
    }
}
