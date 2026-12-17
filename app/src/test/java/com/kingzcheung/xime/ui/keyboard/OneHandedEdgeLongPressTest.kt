package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * 正常全宽时最外列字母的长按：在原长按气泡末尾并排加一格箭头（左手 ← / 右手 →，这里用 →）。
 * 原地松手仍是原来的字母选项；只有手指滑到箭头那一格松手，才进入同侧单手。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-xhdpi")
class OneHandedEdgeLongPressTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var latestState: SwipeState? = null

    private fun show(
        longPressItems: List<String>?,
        onExtra: () -> Unit,
        onTap: () -> Unit,
        onSelect: (String) -> Unit = {},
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
                    onLongPressSelect = { chosen -> onSelect(chosen) },
                    longPressExtraItem = "→",
                    onLongPressExtra = onExtra,
                    onSwipeStateChange = { state, _ -> latestState = state },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun beginLongPress() {
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(500)
    }

    private fun release() {
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(100)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test fun `original letter bubble stays and its default still types on release`() {
        var extras = 0
        val typed = mutableListOf<String>()
        show(
            longPressItems = listOf("L", "l"),
            onExtra = { extras++ },
            onTap = {},
            onSelect = { typed += it },
        )
        beginLongPress()
        val state = checkNotNull(latestState)
        assertTrue("长按到点应弹出并排气泡", state.isLongPress)
        assertEquals(listOf("L", "l", "→"), state.longPressItems)
        assertEquals("原地松手还是原来的默认项，不是箭头", 0, state.selectedLongPressIndex)
        release()
        assertEquals("原地松手照旧打原字母", listOf("L"), typed)
        assertEquals("没滑到箭头不应变单手", 0, extras)
    }

    @Test fun `sliding to the arrow item and releasing enters one hand`() {
        var extras = 0
        val typed = mutableListOf<String>()
        show(
            longPressItems = listOf("L", "l"),
            onExtra = { extras++ },
            onTap = {},
            onSelect = { typed += it },
        )
        beginLongPress()
        val state = checkNotNull(latestState)
        val arrow = state.longPressItems.indexOf("→")
        assertTrue("气泡里应有箭头项", arrow >= 0)
        assertNotEquals("箭头不能抢掉原来的默认项", state.selectedLongPressIndex, arrow)
        val cellWidth = KeyboardKeyMetrics.longPressTextCellWidthPx(state.longPressItems, rule.density.density)
        val dx = (arrow - state.selectedLongPressIndex) * cellWidth
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput {
            moveTo(center + Offset(dx, 0f))
        }
        rule.mainClock.advanceTimeBy(20)
        assertEquals("滑到箭头所在格应选中箭头", arrow, checkNotNull(latestState).selectedLongPressIndex)
        release()
        assertEquals("滑到箭头松手才进入同侧单手", 1, extras)
        assertEquals("选箭头不应再打一个字母", emptyList<String>(), typed)
    }

    @Test fun `without other long press options the arrow is the only bubble item`() {
        var extras = 0
        val typed = mutableListOf<String>()
        show(longPressItems = null, onExtra = { extras++ }, onTap = {}, onSelect = { typed += it })
        beginLongPress()
        val state = checkNotNull(latestState)
        assertEquals(listOf("→"), state.longPressItems)
        release()
        assertEquals(1, extras)
        assertEquals(emptyList<String>(), typed)
    }

    @Test fun `tap still types as before`() {
        var extras = 0
        var taps = 0
        show(longPressItems = listOf("L", "l"), onExtra = { extras++ }, onTap = { taps++ })
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(0, extras)
        assertEquals(1, taps)
    }
}
