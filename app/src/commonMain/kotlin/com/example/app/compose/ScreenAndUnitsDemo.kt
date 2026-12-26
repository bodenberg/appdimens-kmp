/**
 * EN The screen, the text and the physical units: what the app sees now, text that follows or
 *    ignores the font size, and lengths in millimetres, centimetres and inches.
 * PT A tela, o texto e as unidades físicas: o que o app vê agora, texto que segue ou ignora o
 *    tamanho da fonte, e comprimentos em milímetros, centímetros e polegadas.
 */
package com.example.app.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.appdimens.kmp.compose.DimenPhysicalUnits.cm
import com.appdimens.kmp.compose.DimenPhysicalUnits.inch
import com.appdimens.kmp.compose.DimenPhysicalUnits.mm
import com.appdimens.kmp.compose.sem
import com.appdimens.kmp.compose.ssp
import com.appdimens.kmp.core.ScreenConfiguration
import com.appdimens.kmp.core.currentScreenConfiguration
import com.appdimens.kmp.core.getCurrentUiModeType
import kotlin.math.roundToInt

@Composable
private fun DemoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.demoSwDp),
            verticalArrangement = Arrangement.spacedBy(8.demoSwDp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

/**
 * EN The snapshot behind every value on this page. Resize the window or rotate the device and it follows.
 * PT O retrato por trás de cada valor desta página. Redimensione a janela ou gire o aparelho e ele acompanha.
 */
@Composable
fun ScreenCard() {
    val screen = currentScreenConfiguration()
    val landscape = screen.orientation == ScreenConfiguration.ORIENTATION_LANDSCAPE
    DemoCard("This screen") {
        Text(
            "${screen.screenWidthDp} × ${screen.screenHeightDp} dp, " +
                "smallest side ${screen.smallestScreenWidthDp} dp, " +
                (if (landscape) "landscape" else "portrait") +
                ", ${screen.densityDpi} dpi, ${getCurrentUiModeType().name.lowercase()}"
        )
    }
}

/**
 * EN `.ssp` follows the user's font size and `.sem` ignores it. The slider stands in for the system setting.
 * PT `.ssp` segue o tamanho de fonte do usuário e `.sem` o ignora. O controle faz o papel da configuração do sistema.
 */
@Composable
fun FontScaleCard() {
    var fontScale by remember { mutableFloatStateOf(1f) }
    DemoCard("Text and font size") {
        Text("Font size: ${(fontScale * 100).roundToInt()} %")
        Slider(value = fontScale, onValueChange = { fontScale = it }, valueRange = 0.85f..2f)
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Text("16.ssp follows the font size", fontSize = 16.ssp)
            Text("16.sem ignores the font size", fontSize = 16.sem)
        }
    }
}

/**
 * EN Lengths to check with a ruler. The values are in dp.
 * PT Comprimentos para conferir com uma régua. Os valores são em dp.
 */
@Composable
fun PhysicalUnitsCard() {
    DemoCard("Physical units") {
        LengthBar("25.mm", 25.mm)
        LengthBar("2.cm", 2.cm)
        LengthBar("1.inch", 1.inch)
        Text(
            "Browsers and some desktops do not report the real pixel density, so there the lengths are approximate.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun LengthBar(label: String, lengthDp: Float) {
    Text("$label = ${(lengthDp * 10).roundToInt() / 10f} dp")
    Box(Modifier.width(lengthDp.dp).height(12.dp).background(MaterialTheme.colorScheme.primary))
}
