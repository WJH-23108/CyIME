package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import android.graphics.Typeface
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 单手箭头上方独立小胶囊的几何：在原有长按气泡上面，不改变原菜单的宽度。 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OneHandedUpBubbleGeometryTest {
    private fun measure(up: String?): BubbleDrawData = measureSwipeBubble(
        SwipeState(
            isPressed = true, isLongPress = true,
            longPressItems = listOf("L", "l"), selectedLongPressIndex = 0,
            longPressUpItem = up,
        ),
        Rect(300f, 300f, 380f, 360f), Color.Black, Color.White, Color.White,
        80f, 800f, Density(2f), 56f, keyLabelTypeface = Typeface.DEFAULT,
    )!!

    @Test fun `up bubble is an independent capsule above the letter bubble`() {
        val plain = measure(up = null)
        val withUp = measure(up = "→")
        assertEquals(0f, plain.topInsetPx, 0f)
        assertTrue(withUp.topInsetPx > 0f)
        assertEquals("原有字母气泡宽度不变", plain.bodyWidth, withUp.bodyWidth, 0.01f)
        assertEquals("画布整体抬高 topInset", plain.boxTop - withUp.topInsetPx, withUp.boxTop, 0.01f)
        assertTrue("小胶囊在自己的画布顶边", withUp.longPressUpWidth > 0f)
        assertTrue(withUp.longPressUpLeft >= 0f)
        assertTrue(withUp.longPressUpLeft + withUp.longPressUpWidth <= withUp.bodyWidth + 0.01f)
        assertTrue("上方胶囊在主气泡上方", withUp.longPressUpHeight + withUp.topInsetPx > withUp.longPressUpHeight)
    }
}
