/**
 * Web platform window handle (shared by js(IR) and wasmJs): reads the browser
 * viewport.
 */
package com.appdimens.kmp.core

import com.appdimens.kmp.common.UiModeType
import kotlinx.browser.window
import kotlin.math.roundToInt

/**
 * EN Web implementation of [AppDimensContext], backed by the browser viewport
 * (`window.innerWidth` / `innerHeight` / `devicePixelRatio`).
 *
 * PT Implementação web de [AppDimensContext], baseada no viewport do navegador.
 */
internal class WebAppDimensContext(
    override val configuration: ScreenConfiguration,
    override val density: Float,
    override val xdpi: Float,
) : AppDimensContext {

    override val isInMultiWindowMode: Boolean get() = false

    override val uiModeType: UiModeType get() = UiModeType.NORMAL
}

/**
 * EN Builds the web default window handle from the current viewport.
 * PT Constrói o handle padrão da web a partir do viewport atual.
 */
actual fun defaultPlatformContext(): AppDimensContext? {
    // EN innerWidth/innerHeight are CSS px, which already are dp: devicePixelRatio is only the density.
    // PT innerWidth/innerHeight são px CSS, que já são dp: devicePixelRatio é só a densidade.
    val widthDp = window.innerWidth
    val heightDp = window.innerHeight
    if (widthDp <= 0 || heightDp <= 0) return null
    val rawRatio = window.devicePixelRatio.toDouble()
    val ratio = if (rawRatio.isFinite() && rawRatio > 0.0) rawRatio else 1.0
    val screen = ScreenConfiguration(
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
        smallestScreenWidthDp = minOf(widthDp, heightDp),
        densityDpi = (ratio * 160.0).roundToInt(),
        fontScale = 1f,
        orientation = if (widthDp >= heightDp) ScreenConfiguration.ORIENTATION_LANDSCAPE else ScreenConfiguration.ORIENTATION_PORTRAIT,
        uiMode = 1,
    )
    return WebAppDimensContext(screen, ratio.toFloat(), (ratio * 160.0).toFloat())
}