/**
 * KMP common `DimenMetrics` — the immutable resolution snapshot.
 *
 * Kept bit-identical to the Android original: the primary constructor contains
 * only the inputs that affect a result, so Kotlin's generated equality can be
 * used as an exact cache partition key; derived values are calculated once.
 */
package com.appdimens.kmp.core

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * A value snapshot, not a process-wide mutable "current screen".
 *
 * The primary constructor intentionally contains only the inputs that affect a result.
 * Kotlin's generated equality can therefore be used as an exact cache partition key;
 * derived values are calculated once when the snapshot is created.
 */
data class DimenMetrics(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val smallestScreenWidthDp: Int,
    val densityDpi: Int,
    internal val fontScaleBits: Int,
    val orientation: Int,
    val uiMode: Int,
    val isInMultiWindowMode: Boolean,
    val exactWidthDp: Float = screenWidthDp.toFloat(),
    val exactHeightDp: Float = screenHeightDp.toFloat(),
    val exactSmallestWidthDp: Float = smallestScreenWidthDp.toFloat(),
) {
    /** Current window size in dp, with its fraction. */
    val widthDp: Float = exactOr(exactWidthDp, screenWidthDp)
    val heightDp: Float = exactOr(exactHeightDp, screenHeightDp)

    /** The configured font scale, normalized to a safe value for malformed configurations. */
    val fontScale: Float = Float.fromBits(fontScaleBits).takeIf { it.isFinite() && it > 0f } ?: 1f

    /** Current window bounds in dp, not physical-display bounds. */
    val minDimensionDp: Float = minOf(widthDp, heightDp).coerceAtLeast(0f)
    val maxDimensionDp: Float = maxOf(widthDp, heightDp).coerceAtLeast(0f)

    /**
     * Keeps the historical `sw` contract when the platform provides it, while remaining
     * well-defined for synthetic/test configurations where it is undefined.
     */
    val smallestWidthDp: Float = exactOr(exactSmallestWidthDp, smallestScreenWidthDp)
        .takeIf { it > 0f }
        ?: minDimensionDp.takeIf { it > 0f }
        ?: DesignScaleConstants.BASE_WIDTH_DP

    val density: Float = (densityDpi.toFloat() / 160f).takeIf { it.isFinite() && it > 0f } ?: 1f
    val scale: Float = smallestWidthDp * DimenCache.INV_BASE_RATIO

    /**
     * EN Precomputed WIDTH/HEIGHT factors: the hot lane pays one `iget` instead of an
     *    int → float conversion plus a multiply on every resolution. Values are
     *    bit-identical to `widthDp * INV_BASE_RATIO` / `heightDp * INV_BASE_RATIO`.
     */
    @PublishedApi
    internal val screenWidthFactor: Float = widthDp * DimenCache.INV_BASE_RATIO

    @PublishedApi
    internal val screenHeightFactor: Float = heightDp * DimenCache.INV_BASE_RATIO

    /**
     * EN Plain `val` (not `lazy`): every real snapshot reads [defaultAspectRatioMultiplier]
     *    / [defaultScaledAspectRatioMultiplier] at construction, so the lazy
     *    double-checked-read would be paid anyway — eagerly computing removes the
     *    hidden `synchronized` probe from the SDPA fast lane.
     */
    val normalizedAspectRatio: Float = run {
        val raw = if (minDimensionDp > 0f) maxDimensionDp / minDimensionDp else 1f
        (raw / DesignScaleConstants.REFERENCE_ASPECT_RATIO)
            .takeIf { it.isFinite() && it > 0f }
            ?: 1f
    }

    /** Exact natural logarithm — computed once when the snapshot is created. */
    val logNormalizedAspectRatio: Float = ln(normalizedAspectRatio.toDouble()).toFloat()

    /**
     * EN Plain `val` (not `lazy`) so the hot SDPA fast path never pays the lazy
     *    double-checked `synchronized` read on every resolution.
     */
    val defaultAspectRatioMultiplier: Float =
        1f + DimenCache.SENSITIVITY_DEFAULT * logNormalizedAspectRatio

    val defaultScaledAspectRatioMultiplier: Float =
        1f + (smallestWidthDp - DesignScaleConstants.BASE_WIDTH_DP) *
            (DimenCache.ADJUSTMENT_SCALE + DimenCache.SENSITIVITY_DEFAULT * logNormalizedAspectRatio)

    // ─────────────────────────────────────────────────────────────────────────
    // SATELLITE FACTORS — computed at most once per snapshot, only when read.
    // ─────────────────────────────────────────────────────────────────────────

    /** `(sw / 300)^0.75` — power satellite default-path scale. */
    val powerScale: Float by lazy {
        (smallestWidthDp / DesignScaleConstants.BASE_WIDTH_DP).toDouble().pow(0.75).toFloat()
    }

    /** `1 + (sw * INV_BASE_RATIO - 1) * 0.5` — interpolated satellite default-path scale. */
    val interpolatedScale: Float by lazy {
        1f + (smallestWidthDp * DimenCache.INV_BASE_RATIO - 1f) * 0.5f
    }

    /** `√(min² + max²) / BASE_DIAGONAL` — diagonal satellite default-path scale. */
    val diagonalScale: Float by lazy {
        sqrt(minDimensionDp * minDimensionDp + maxDimensionDp * maxDimensionDp) /
            DesignScaleConstants.BASE_DIAGONAL_DP
    }

    /** `(min + max) / BASE_PERIMETER` — perimeter satellite default-path scale. */
    val perimeterScale: Float by lazy {
        (minDimensionDp + maxDimensionDp) / DesignScaleConstants.BASE_PERIMETER_DP
    }

    /** Logarithmic satellite default-path scale (matches its historical when-chain). */
    val logarithmicScale: Float by lazy {
        when {
            smallestWidthDp > DesignScaleConstants.BASE_WIDTH_DP ->
                1f + 0.4f * ln(smallestWidthDp * DimenCache.INV_BASE_RATIO)
            smallestWidthDp > 0f ->
                1f - 0.4f * ln(DesignScaleConstants.BASE_WIDTH_DP / smallestWidthDp)
            else -> 1f
        }
    }

    /**
     * Multiplier used by the scaled SDP/SSP path.  Invalid sensitivities are rejected
     * instead of leaking NaN or infinity into a layout.
     */
    fun scaledMultiplier(applyAspectRatio: Boolean, customSensitivityK: Float?): Float {
        if (!applyAspectRatio) return scale
        if (customSensitivityK == null) return defaultScaledAspectRatioMultiplier
        require(customSensitivityK.isFinite()) { "customSensitivityK must be finite" }
        val result = 1f + (smallestWidthDp - DesignScaleConstants.BASE_WIDTH_DP) *
            (DimenCache.ADJUSTMENT_SCALE + customSensitivityK * logNormalizedAspectRatio)
        require(result.isFinite()) { "customSensitivityK produces a non-finite dimension multiplier" }
        return result
    }

    /** Multiplier shared by satellite strategies that apply AR after their base formula. */
    fun aspectRatioMultiplier(customSensitivityK: Float?): Float {
        if (customSensitivityK == null) return defaultAspectRatioMultiplier
        require(customSensitivityK.isFinite()) { "customSensitivityK must be finite" }
        val result = 1f + customSensitivityK * logNormalizedAspectRatio
        require(result.isFinite()) { "customSensitivityK produces a non-finite aspect-ratio multiplier" }
        return result
    }

    companion object {
        val DEFAULT: DimenMetrics = DimenMetrics(
            screenWidthDp = 300,
            screenHeightDp = 533,
            smallestScreenWidthDp = 300,
            densityDpi = 160,
            fontScaleBits = 1f.toRawBits(),
            orientation = ScreenConfiguration.ORIENTATION_UNDEFINED,
            uiMode = 0,
            isInMultiWindowMode = false,
        )
    }
}