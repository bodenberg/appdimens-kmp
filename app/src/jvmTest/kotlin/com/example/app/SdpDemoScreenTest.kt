package com.example.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.appdimens.kmp.code.units.DimenPhysicalUnits
import com.appdimens.kmp.core.AppDimensProvider
import com.example.app.compose.DemoCalcStrategy
import com.example.app.compose.SdpDemoScreen
import kotlin.test.Test
import kotlin.test.assertEquals

/** Opens the demo in windows of several sizes and checks what it shows. */
@OptIn(ExperimentalTestApi::class)
class SdpDemoScreenTest {

    private fun demo(width: Float, height: Float, check: SkikoComposeUiTest.() -> Unit) =
        runSkikoComposeUiTest(size = Size(width, height), density = Density(1f)) {
            setContent { AppDimensProvider { SdpDemoScreen() } }
            check()
        }

    private fun SkikoComposeUiTest.shows(text: String) {
        onNodeWithText(text, substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun everySectionOpens() = demo(360f, 740f) {
        shows("360 × 740 dp, smallest side 360 dp, portrait")
        listOf(
            "1. Core Extensions", "2. Inverter Shortcuts", "3. Facilitator Extensions", "4. DimenScaled Builder",
            "5. Auto-resize (DimenResize)", "6. Custom Strategies", "7. Text and Font Size", "8. Physical Units",
        ).forEach { shows(it) }
    }

    @Test
    fun jsonStrategiesAreShown() = demo(360f, 740f) {
        shows("jsonBrand")
        shows("jsonDense")
    }

    @Test
    fun physicalUnitsUseTheDensity() = demo(360f, 740f) {
        shows("1.inch = 160.0 dp")
        shows("25.mm = 157.5 dp")
        // The same conversions outside Compose.
        assertEquals(160f, DimenPhysicalUnits.toDpFromInch(1f, null), 0.01f)
        assertEquals(160f, DimenPhysicalUnits.toDpFromMm(25.4f, null), 0.01f)
    }

    @Test
    fun landscapeChangesTheOverrides() = demo(740f, 360f) {
        shows("740 × 360 dp, smallest side 360 dp, landscape")
        // 120 in landscape, on a smallest side of 360 dp.
        shows("Current: 144dp")
    }

    @Test
    fun everyStrategyCanBeChosen() = demo(600f, 960f) {
        var current = DemoCalcStrategy.Scaled
        for (next in DemoCalcStrategy.entries.drop(1)) {
            onNodeWithText("${current.labelEn} — ${current.labelPt}").performScrollTo().performClick()
            onNodeWithText("${next.labelEn} · ${next.labelPt}").performScrollTo().performClick()
            waitForIdle()
            shows("${next.labelEn} — ${next.labelPt}")
            current = next
        }
    }
}
