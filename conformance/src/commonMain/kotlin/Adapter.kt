// The custom engine's package, so its internal JSON parser is visible.
package com.appdimens.kmp.custom

import com.appdimens.kmp.code.auto.*
import com.appdimens.kmp.code.density.*
import com.appdimens.kmp.code.diagonal.*
import com.appdimens.kmp.code.fill.*
import com.appdimens.kmp.code.fit.*
import com.appdimens.kmp.code.fluid.*
import com.appdimens.kmp.code.interpolated.*
import com.appdimens.kmp.code.logarithmic.*
import com.appdimens.kmp.code.percent.*
import com.appdimens.kmp.code.perimeter.*
import com.appdimens.kmp.code.power.*
import com.appdimens.kmp.code.resize.DimenResize
import com.appdimens.kmp.code.*
import com.appdimens.kmp.code.units.DimenPhysicalUnits
import com.appdimens.kmp.common.DpQualifier
import com.appdimens.kmp.common.Inverter
import com.appdimens.kmp.common.UiModeType
import com.appdimens.kmp.common.UnitType
import com.appdimens.kmp.core.AppDimensContext
import com.appdimens.kmp.core.ResizeRangePx
import com.appdimens.kmp.core.ScreenConfiguration
import kotlin.math.roundToInt

private typealias Obj = Map<*, *>

private typealias DpFunction = Number.(AppDimensContext, DpQualifier, Inverter, Boolean, Boolean, Float?) -> Float
private typealias SpFunction = Number.(AppDimensContext, DpQualifier, Boolean, Inverter, Boolean, Boolean, Float?) -> Float

/** The public functions of one strategy. */
private class Strategy(val dp: DpFunction, val px: DpFunction, val textPx: SpFunction)

private val strategies: Map<String, Strategy> = mapOf(
    "scaled" to Strategy(Number::toDynamicScaledDp, Number::toDynamicScaledPx, Number::toDynamicScaledSpPx),
    "auto" to Strategy(Number::toDynamicAutoDp, Number::toDynamicAutoPx, Number::toDynamicAutoSpPx),
    "percent" to Strategy(Number::toDynamicPercentDp, Number::toDynamicPercentPx, Number::toDynamicPercentSpPx),
    "power" to Strategy(Number::toDynamicPowerDp, Number::toDynamicPowerPx, Number::toDynamicPowerSpPx),
    "fluid" to Strategy(Number::toDynamicFluidDp, Number::toDynamicFluidPx, Number::toDynamicFluidSpPx),
    "interpolated" to Strategy(Number::toDynamicInterpolatedDp, Number::toDynamicInterpolatedPx, Number::toDynamicInterpolatedSpPx),
    "logarithmic" to Strategy(Number::toDynamicLogarithmicDp, Number::toDynamicLogarithmicPx, Number::toDynamicLogarithmicSpPx),
    "diagonal" to Strategy(Number::toDynamicDiagonalDp, Number::toDynamicDiagonalPx, Number::toDynamicDiagonalSpPx),
    "perimeter" to Strategy(Number::toDynamicPerimeterDp, Number::toDynamicPerimeterPx, Number::toDynamicPerimeterSpPx),
    "fit" to Strategy(Number::toDynamicFitDp, Number::toDynamicFitPx, Number::toDynamicFitSpPx),
    "fill" to Strategy(Number::toDynamicFillDp, Number::toDynamicFillPx, Number::toDynamicFillSpPx),
    "density" to Strategy(Number::toDynamicDensityDp, Number::toDynamicDensityPx, Number::toDynamicDensitySpPx),
)

private fun Obj.f(k: String) = (this[k] as Number).toFloat()
private fun Obj.b(k: String) = this[k] as Boolean
private fun Obj.s(k: String) = this[k] as String
private fun Obj.o(k: String) = this[k] as Obj

/** A window with the values of a case. */
private class CaseContext(
    override val configuration: ScreenConfiguration,
    override val density: Float,
    override val xdpi: Float = density * 160f,
    override val isInMultiWindowMode: Boolean = false,
) : AppDimensContext {
    override val uiModeType get() = UiModeType.NORMAL
}

private fun context(s: Obj) = CaseContext(
    ScreenConfiguration(
        screenWidthDp = s.f("width").toInt(),
        screenHeightDp = s.f("height").toInt(),
        smallestScreenWidthDp = s.f("smallestWidth").toInt(),
        densityDpi = (s.f("density") * 160).roundToInt(),
        fontScale = s.f("fontScale"),
        orientation = if (s.b("landscape")) ScreenConfiguration.ORIENTATION_LANDSCAPE else ScreenConfiguration.ORIENTATION_PORTRAIT,
        uiMode = 1,
        exactWidthDp = s.f("width"),
        exactHeightDp = s.f("height"),
        exactSmallestWidthDp = s.f("smallestWidth"),
    ),
    s.f("density"),
    isInMultiWindowMode = s.b("multiWindow"),
)

private fun physicalContext(c: Obj) = CaseContext(
    ScreenConfiguration.DEFAULT.copy(densityDpi = (c.f("density") * 160).roundToInt(), fontScale = c.f("fontScale")),
    c.f("density"),
    xdpi = c.f("ppi"),
)

private fun snapshot(s: Obj) = ScreenSnapshot(
    s.f("width"), s.f("height"), s.f("smallestWidth"), s.f("density"), s.f("fontScale"),
    s.b("landscape"), s.b("multiWindow"), DeviceClass.fromJson(s.s("device")),
)

private val documents = HashMap<String, Map<String, ScalingStrategy>>()

private fun num(v: Float) = if (v.isFinite()) v.toString() else "\"$v\""
private fun value(v: Float) = "\"value\":${num(v)}"
private fun unsupported(why: String) = "\"unsupported\":\"$why\""

private fun answer(op: String, c: Obj): String = when (op) {
    "factor" -> value(strategies.getValue(c.s("strategy")).dp(1f, context(c.o("screen")), DpQualifier.valueOf(c.s("qualifier")),
        Inverter.valueOf(c.s("inverter")), c.b("ignoreMultiWindow"), c.b("aspectRatio"), (c["sensitivity"] as Number?)?.toFloat()))
    "name" -> shortNames.getValue(c.s("strategy"))[c.s("name")]?.let { value(it(c.f("base"), context(c.o("screen"))) / c.o("screen").f("density")) }
        ?: unsupported("name ${c.s("name")}")
    "size" -> {
        val strategy = strategies.getValue(c.s("strategy"))
        val window = context(c.o("screen"))
        val px = if (c.s("kind") == "dp") strategy.px(c.f("base"), window, DpQualifier.SMALL_WIDTH, Inverter.DEFAULT, false, false, null)
        else strategy.textPx(c.f("base"), window, DpQualifier.SMALL_WIDTH, c.s("kind") == "sp", Inverter.DEFAULT, false, false, null)
        value(if (c.b("px")) px else px / window.density)
    }
    "space" -> {
        val window = context(c.o("screen"))
        val percent = c.f("percent")
        value(when (DpQualifier.valueOf(c.s("axis"))) {
            DpQualifier.SMALL_WIDTH -> percent.spaceSw(window)
            DpQualifier.WIDTH -> percent.spaceW(window)
            DpQualifier.HEIGHT -> percent.spaceH(window)
        } / window.density)
    }
    "unit" -> {
        val window = physicalContext(c)
        val v = c.f("value")
        value(when (c.s("unit") + ">" + c.s("to")) {
            "mm>dp" -> DimenPhysicalUnits.toDpFromMm(v, window)
            "cm>dp" -> DimenPhysicalUnits.toDpFromCm(v, window)
            "inch>dp" -> DimenPhysicalUnits.toDpFromInch(v, window)
            "mm>px" -> DimenPhysicalUnits.toPxFromMm(v, window)
            "cm>px" -> DimenPhysicalUnits.toPxFromCm(v, window)
            "inch>px" -> DimenPhysicalUnits.toPxFromInch(v, window)
            "mm>sp" -> DimenPhysicalUnits.toSpFromMm(v, window)
            "cm>sp" -> DimenPhysicalUnits.toSpFromCm(v, window)
            "inch>sp" -> DimenPhysicalUnits.toSpFromInch(v, window)
            else -> error("unit ${c.s("unit")} to ${c.s("to")}")
        })
    }
    "radius" -> {
        val unit = when (c.s("unit")) { "mm" -> UnitType.MM; "cm" -> UnitType.CM; "inch" -> UnitType.INCH; "dp" -> UnitType.DP; else -> error(c.s("unit")) }
        val window = physicalContext(c)
        value(if (c.s("from") == "circumference") DimenPhysicalUnits.radiusFromCircumference(c.f("value"), unit, window)
        else DimenPhysicalUnits.radiusFromDiameter(c.f("value"), unit, window))
    }
    "resize" -> {
        val limit = c.f("limit")
        value(DimenResize.fittingPx(ResizeRangePx(c.f("min"), c.f("max"), c.f("step"))) { it <= limit })
    }
    "resizeSteps" -> {
        val steps = ResizeRangePx(c.f("min"), c.f("max"), c.f("step")).steps
        "\"count\":${steps.size},\"first\":${num(steps.first())},\"last\":${num(steps.last())}"
    }
    "expression" -> try {
        val v = scalingFormula(c.s("formula")).resolve(snapshot(c.o("screen"))).scale(c.f("base"))
        if (v.isFinite()) value(v) else "\"nonFinite\":true"
    } catch (e: IllegalArgumentException) {
        "\"error\":true"
    }
    "document" -> try {
        ScalingStrategies.ids.forEach { ScalingStrategies.unregister(it) }
        ScalingStrategies.loadJson(c.s("document"))
        "\"accepted\":true"
    } catch (e: IllegalArgumentException) {
        "\"accepted\":false"
    }
    "custom" -> {
        val text = c.s("document")
        val strategy = documents.getOrPut(text) { ScalingStrategyJson.decode(text).strategies }.getValue(c.s("strategy"))
        val r = strategy.resolve(snapshot(c.o("screen")))
        val rules = r.appliedRules.joinToString(",") { "\"$it\"" }
        "\"factor\":${num(r.factor)},\"dp\":${num(r.scale(c.f("base")))},\"spDp\":${num(r.scaleSpDp(c.f("base")))},\"rules\":[$rules]"
    }
    else -> unsupported("operation $op")
}

/** One request per line in, one answer per line out. */
internal fun answerAll(requests: String): String = buildString {
    for (line in requests.lineSequence()) {
        if (line.isBlank()) continue
        val r = MiniJson(line).parse() as Obj
        append("{\"id\":\"").append(r.s("id")).append("\",").append(answer(r.s("op"), r.o("in"))).append("}\n")
    }
}
