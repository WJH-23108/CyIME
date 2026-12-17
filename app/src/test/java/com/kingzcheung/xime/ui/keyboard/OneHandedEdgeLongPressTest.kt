package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * 正常全宽时最外列字母的长按：原长按气泡完整保留，上方独立小胶囊放单手箭头（这里右手 →）。
 * 原地松手仍是原来的默认项；滑进上方小胶囊松手才进单手；滑回下面的字母区恢复选字母。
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
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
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
        }
        rule.waitForIdle()
    }

    private fun beginLongPress() {
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(500)
    }

    /** 往上滑到主气泡上方的独立小胶囊里（本地坐标 y 约为 -164px，命中线约 -132px）。 */
    private fun slideIntoUpBubble() {
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput {
            moveTo(center + Offset(0f, -220f))
        }
        rule.mainClock.advanceTimeBy(20)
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
        assertTrue(state.isLongPress)
        assertEquals("主气泡里不再挤进箭头", listOf("L", "l"), state.longPressItems)
        assertEquals("上方独立小胶囊的箭头", "→", state.longPressUpItem)
        assertFalse(state.longPressUpSelected)
        assertEquals("原地松手还是原来的默认项", 0, state.selectedLongPressIndex)
        release()
        assertEquals(listOf("L"), typed)
        assertEquals("没滑进上方小胶囊不应变单手", 0, extras)
    }

    @Test fun `sliding into the up bubble and releasing enters one hand`() {
        var extras = 0
        val typed = mutableListOf<String>()
        show(
            longPressItems = listOf("L", "l"),
            onExtra = { extras++ },
            onTap = {},
            onSelect = { typed += it },
        )
        beginLongPress()
        slideIntoUpBubble()
        val upState = checkNotNull(latestState)
        assertTrue("手指在上方小胶囊里", upState.longPressUpSelected)
        assertEquals("上方选中时主菜单不再高亮", -1, upState.selectedLongPressIndex)
        release()
        assertEquals("在上方小胶囊松手才进入同侧单手", 1, extras)
        assertEquals("选上方箭头不应再打一个字母", emptyList<String>(), typed)
    }

    @Test fun `sliding back down restores the letter choice`() {
        var extras = 0
        val typed = mutableListOf<String>()
        show(
            longPressItems = listOf("L", "l"),
            onExtra = { extras++ },
            onTap = {},
            onSelect = { typed += it },
        )
        beginLongPress()
        slideIntoUpBubble()
        assertTrue(checkNotNull(latestState).longPressUpSelected)
        rule.onNodeWithTag("edge-key", useUnmergedTree = true).performTouchInput { moveTo(center) }
        rule.mainClock.advanceTimeBy(20)
        val back = checkNotNull(latestState)
        assertFalse("滑回字母区取消上方选中", back.longPressUpSelected)
        assertEquals(0, back.selectedLongPressIndex)
        release()
        assertEquals("滑回去照旧打默认字母", listOf("L"), typed)
        assertEquals(0, extras)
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
