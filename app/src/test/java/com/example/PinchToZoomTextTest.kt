package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.example.ui.components.PinchToZoomTextContainer
import com.example.ui.components.computePinchedFontScale
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PinchToZoomTextTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `computePinchedFontScale clamps bounds and guards invalid zoom factors`() {
        assertEquals(
            1.2f,
            computePinchedFontScale(currentScale = 1.0f, zoomChange = 1.2f, minScale = 0.85f, maxScale = 1.6f),
            0.0001f
        )
        assertEquals(
            1.6f,
            computePinchedFontScale(currentScale = 1.4f, zoomChange = 1.5f, minScale = 0.85f, maxScale = 1.6f),
            0.0001f
        )
        assertEquals(
            0.85f,
            computePinchedFontScale(currentScale = 0.95f, zoomChange = 0.5f, minScale = 0.85f, maxScale = 1.6f),
            0.0001f
        )
        assertEquals(
            1.1f,
            computePinchedFontScale(currentScale = 1.1f, zoomChange = Float.NaN, minScale = 0.85f, maxScale = 1.6f),
            0.0001f
        )
        assertEquals(
            1.1f,
            computePinchedFontScale(currentScale = 1.1f, zoomChange = 0f, minScale = 0.85f, maxScale = 1.6f),
            0.0001f
        )
    }

    @Test
    fun `two-finger pinch adjusts text scale shows indicator and resets to 100 percent`() {
        var latestScale = 1.0f
        var committedScale = 1.0f

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    var scale by remember { mutableFloatStateOf(1.0f) }
                    PinchToZoomTextContainer(
                        fontScale = scale,
                        minScale = 0.85f,
                        maxScale = 1.6f,
                        defaultScale = 1.0f,
                        onScaleChange = {
                            scale = it
                            latestScale = it
                        },
                        onScaleCommit = {
                            committedScale = it
                        },
                        indicatorTag = "test_pinch_indicator",
                        modifier = Modifier
                            .size(360.dp)
                            .testTag("test_pinch_container")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Text("Pinchable content")
                        }
                    }
                }
            }
        }

        // Badge is hidden initially
        composeRule.onNodeWithTag("test_pinch_indicator").assertDoesNotExist()

        // Pinch outward to enlarge text
        composeRule.onNodeWithTag("test_pinch_container").performTouchInput {
            pinch(
                start0 = Offset(centerX - 30f, centerY),
                end0 = Offset(centerX - 110f, centerY),
                start1 = Offset(centerX + 30f, centerY),
                end1 = Offset(centerX + 110f, centerY)
            )
        }
        composeRule.waitForIdle()

        assertTrue("Expected scale > 1.0 after pinch out, got $latestScale", latestScale > 1.1f)
        assertEquals(latestScale, committedScale, 0.001f)
        composeRule.onNodeWithTag("test_pinch_indicator").assertIsDisplayed()

        // Tap indicator pill to reset to 100%
        composeRule.onNodeWithTag("test_pinch_indicator").performClick()
        composeRule.waitForIdle()

        assertEquals(1.0f, latestScale, 0.001f)
        assertEquals(1.0f, committedScale, 0.001f)
        composeRule.onNodeWithText("100%").assertIsDisplayed()

        // Pinch inward to shrink text
        composeRule.onNodeWithTag("test_pinch_container").performTouchInput {
            pinch(
                start0 = Offset(centerX - 110f, centerY),
                end0 = Offset(centerX - 35f, centerY),
                start1 = Offset(centerX + 110f, centerY),
                end1 = Offset(centerX + 35f, centerY)
            )
        }
        composeRule.waitForIdle()

        assertTrue("Expected scale < 1.0 after pinch in, got $latestScale", latestScale < 0.95f)
        assertEquals(latestScale, committedScale, 0.001f)
    }

    @Test
    fun `single-finger scroll remains unobstructed inside PinchToZoomTextContainer`() {
        var scaleChanged = false
        val scrollState = androidx.compose.foundation.ScrollState(0)

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    PinchToZoomTextContainer(
                        fontScale = 1.0f,
                        minScale = 0.85f,
                        maxScale = 1.6f,
                        onScaleChange = { scaleChanged = true },
                        modifier = Modifier
                            .size(300.dp)
                            .testTag("scroll_pinch_container")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                        ) {
                            Box(modifier = Modifier.size(width = 300.dp, height = 1200.dp))
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("scroll_pinch_container").performTouchInput {
            swipeUp()
        }
        composeRule.waitForIdle()

        assertTrue("Expected vertical scroll to advance, got ${scrollState.value}", scrollState.value > 0)
        assertTrue("Expected scale not to change on single-finger swipe", !scaleChanged)
    }
}
