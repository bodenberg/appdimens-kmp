package com.appdimens.kmp.code.units

import com.appdimens.kmp.common.UiModeType
import com.appdimens.kmp.common.UnitType
import com.appdimens.kmp.core.AppDimensContext
import com.appdimens.kmp.core.ScreenConfiguration
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

private class Window(override val density: Float, override val xdpi: Float, fontScale: Float) : AppDimensContext {
    override val configuration = ScreenConfiguration.DEFAULT.copy(densityDpi = (density * 160f).toInt(), fontScale = fontScale)
    override val isInMultiWindowMode = false
    override val uiModeType = UiModeType.NORMAL
}

class DimenPhysicalUnitsTest {
    private val window = Window(density = 2.75f, xdpi = 440f, fontScale = 1.25f)

    @Test
    fun oneInchIsTheSameLengthInEveryUnit() {
        assertEquals(440f, DimenPhysicalUnits.toPxFromInch(1f, window), 1e-3f)
        assertEquals(440f, DimenPhysicalUnits.toPxFromMm(25.4f, window), 1e-3f)
        assertEquals(440f, DimenPhysicalUnits.toPxFromCm(2.54f, window), 1e-3f)
        assertEquals(160f, DimenPhysicalUnits.toDpFromInch(1f, window), 1e-3f)
        assertEquals(128f, DimenPhysicalUnits.toSpFromInch(1f, window), 1e-3f)
    }

    @Test
    fun radiusInInches() {
        assertEquals(80f, DimenPhysicalUnits.radiusFromDiameter(1f, UnitType.INCH, window), 1e-3f)
        assertEquals((80 / PI).toFloat(), DimenPhysicalUnits.radiusFromCircumference(1f, UnitType.INCH, window), 1e-3f)
    }
}
