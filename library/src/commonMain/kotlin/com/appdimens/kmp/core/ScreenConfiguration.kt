/**
 * KMP common screen snapshot — platform-neutral replacement for the Android
 * `android.content.res.Configuration` reads used by the library.
 *
 * A dimension must be a pure function of the window in which it is rendered.
 * Keeping these values together prevents a calculation from observing a mix of
 * old and new configuration fields while a window is being resized.
 */
package com.appdimens.kmp.core

/**
 * EN Immutable snapshot of the window fields that drive dimension resolution.
 * All platforms (Android / JVM desktop / iOS) produce this from their native
 * window state; the rest of the library never touches platform APIs.
 *
 * PT Snapshot imutável dos campos de janela que dirigem a resolução de dimensões.
 * Todas as plataformas (Android / JVM desktop / iOS) produzem isto a partir do
 * estado nativo da janela; o resto da biblioteca nunca toca em APIs de plataforma.
 *
 * EN The sizes are whole dp, as Android reports them. Where the window has a fraction (a desktop window of 411.43 dp),
 * the platform also passes `exact*Dp`, and every calculation reads it through [widthDp], [heightDp] and [smallestWidthDp].
 *
 * PT Os tamanhos são dp inteiros, como o Android informa. Onde a janela tem fração, a plataforma também passa `exact*Dp`,
 * e todos os cálculos a leem por [widthDp], [heightDp] e [smallestWidthDp].
 */
data class ScreenConfiguration(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val smallestScreenWidthDp: Int,
    val densityDpi: Int,
    val fontScale: Float,
    val orientation: Int,
    val uiMode: Int,
    val exactWidthDp: Float = screenWidthDp.toFloat(),
    val exactHeightDp: Float = screenHeightDp.toFloat(),
    val exactSmallestWidthDp: Float = smallestScreenWidthDp.toFloat(),
) {
    /** EN Window width in dp, with its fraction. PT Largura da janela em dp, com a fração. */
    val widthDp: Float get() = exactOr(exactWidthDp, screenWidthDp)

    /** EN Window height in dp, with its fraction. PT Altura da janela em dp, com a fração. */
    val heightDp: Float get() = exactOr(exactHeightDp, screenHeightDp)

    /** EN Smallest width in dp, with its fraction. PT Menor largura em dp, com a fração. */
    val smallestWidthDp: Float get() = exactOr(exactSmallestWidthDp, smallestScreenWidthDp)

    companion object {
        /** Matches `Configuration.ORIENTATION_UNDEFINED`. */
        const val ORIENTATION_UNDEFINED = 0

        /** Matches `Configuration.ORIENTATION_PORTRAIT`. */
        const val ORIENTATION_PORTRAIT = 1

        /** Matches `Configuration.ORIENTATION_LANDSCAPE`. */
        const val ORIENTATION_LANDSCAPE = 2

        /**
         * EN Snapshot of a live window: keeps the fraction of its size.
         * PT Snapshot de uma janela viva: mantém a fração do tamanho.
         */
        fun ofWindow(
            widthDp: Float,
            heightDp: Float,
            densityDpi: Int,
            fontScale: Float = 1f,
            uiMode: Int = 1,
        ): ScreenConfiguration {
            val smallest = minOf(widthDp, heightDp)
            return ScreenConfiguration(
                screenWidthDp = widthDp.toInt(),
                screenHeightDp = heightDp.toInt(),
                smallestScreenWidthDp = smallest.toInt(),
                densityDpi = densityDpi,
                fontScale = fontScale,
                orientation = if (widthDp >= heightDp) ORIENTATION_LANDSCAPE else ORIENTATION_PORTRAIT,
                uiMode = uiMode,
                exactWidthDp = widthDp,
                exactHeightDp = heightDp,
                exactSmallestWidthDp = smallest,
            )
        }

        /** EN Synthetic baseline window (300×533 @ 160 dpi) used by tests and defaults. */
        val DEFAULT: ScreenConfiguration = ScreenConfiguration(
            screenWidthDp = 300,
            screenHeightDp = 533,
            smallestScreenWidthDp = 300,
            densityDpi = 160,
            fontScale = 1f,
            orientation = ORIENTATION_UNDEFINED,
            uiMode = 0,
        )
    }
}

/** The exact size, unless it belongs to another whole size: `copy(screenWidthDp = 500)` alone must mean 500 dp. */
internal fun exactOr(exact: Float, whole: Int): Float = if (exact.toInt() == whole) exact else whole.toFloat()
