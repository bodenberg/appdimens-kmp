package com.appdimens.kmp.core

import com.appdimens.kmp.common.DpQualifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The size of a window is used with its fraction, never cut or rounded (conformance specification, section 1). */
class FractionalWindowTest {
    private val window = ScreenConfiguration.ofWindow(411.43f, 867.43f, densityDpi = 420)

    @Test
    fun everyReadKeepsTheFraction() {
        assertEquals(411.43f, DimenCalculationPlumbing.readScreenDp(window, DpQualifier.WIDTH))
        assertEquals(867.43f, DimenCalculationPlumbing.readScreenDp(window, DpQualifier.HEIGHT))
        assertEquals(411.43f, DimenCalculationPlumbing.readScreenDp(window, DpQualifier.SMALL_WIDTH))
        val metrics = DimenMetrics.from(window)
        assertEquals(411.43f * DimenCache.INV_BASE_RATIO, metrics.scale)
        assertEquals(867.43f, metrics.maxDimensionDp)
    }

    @Test
    fun wholeFieldsStayAsOnAndroid() {
        assertEquals(listOf(411, 867, 411), listOf(window.screenWidthDp, window.screenHeightDp, window.smallestScreenWidthDp))
    }

    @Test
    fun aResizeSmallerThanOneDpIsAnotherWindow() {
        val other = ScreenConfiguration.ofWindow(411.93f, 867.43f, densityDpi = 420)
        assertNotEquals(window, other)
        assertNotEquals(DimenMetrics.from(window), DimenMetrics.from(other))
    }

    @Test
    fun changingTheWholeSizeDropsTheOldFraction() {
        assertEquals(500f, window.copy(screenWidthDp = 500).widthDp)
        assertEquals(867.43f, window.copy(screenWidthDp = 500).heightDp)
    }
}
