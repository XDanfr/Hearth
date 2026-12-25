package cc.xdan.materialtv.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import cc.xdan.materialtv.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Google Sans Flex variable axes. Ranges (from the font's fvar table):
 * wght 1–1000, wdth 25–151, ROND 0–100, opsz 1–144, slnt −10–0.
 */
data class Axes(
    val wght: Float = 400f,
    val wdth: Float = 100f,
    val rond: Float = 0f,
    val opsz: Float? = null,
    val slnt: Float = 0f,
) {
    fun quantized(fallbackOpsz: Float = 18f) = Axes(
        wght = ((wght / 10f).roundToInt() * 10f).coerceIn(1f, 1000f),
        wdth = ((wdth / 2f).roundToInt() * 2f).coerceIn(25f, 151f),
        rond = ((rond / 5f).roundToInt() * 5f).coerceIn(0f, 100f),
        opsz = (opsz ?: fallbackOpsz).roundToInt().toFloat().coerceIn(6f, 144f),
        slnt = slnt.roundToInt().toFloat().coerceIn(-10f, 0f),
    )
}

/**
 * One Google Sans Flex variable font resource, cached per quantized axis tuple.
 * Ported directly from Material-Frontend's Flex.kt for Android Compose.
 */
object Flex {
    private val families = ConcurrentHashMap<Axes, FontFamily>()
    private val axesOf = ConcurrentHashMap<FontFamily, Axes>()

    @OptIn(ExperimentalTextApi::class)
    fun family(axes: Axes, fallbackOpsz: Float = 18f): FontFamily {
        val q = axes.quantized(fallbackOpsz)
        return families.getOrPut(q) {
            val weight = FontWeight(q.wght.roundToInt().coerceIn(1, 1000))
            val ff = FontFamily(
                Font(
                    resId = R.font.google_sans_flex,
                    weight = weight,
                    variationSettings = FontVariation.Settings(
                        weight = weight,
                        style = androidx.compose.ui.text.font.FontStyle.Normal,
                        FontVariation.Setting("wdth", q.wdth),
                        FontVariation.Setting("ROND", q.rond),
                        FontVariation.Setting("opsz", q.opsz ?: fallbackOpsz),
                        FontVariation.Setting("slnt", q.slnt),
                    ),
                ),
            )
            axesOf[ff] = q
            ff
        }
    }

    fun axesOf(style: TextStyle): Axes =
        style.fontFamily?.let { axesOf[it] } ?: Axes(wght = (style.fontWeight?.weight ?: 400).toFloat())
}

/** Apply exact axes to a style using the variable font. */
fun TextStyle.flex(axes: Axes): TextStyle {
    val opsz = if (fontSize.isSp) fontSize.value else 18f
    return copy(
        fontFamily = Flex.family(axes, opsz),
        fontWeight = FontWeight(axes.wght.roundToInt().coerceIn(1, 1000)),
        fontSynthesis = FontSynthesis.None,
    )
}

/** Modify axes relative to this style's current axes. */
fun TextStyle.flex(transform: Axes.() -> Axes): TextStyle = flex(Flex.axesOf(this).transform())

/**
 * Switches cleanly between two pre-cached variable font styles without allocating
 * new Font/FontVariation objects on every animation frame (major win on Google TV SoCs).
 */
@Composable
fun TextStyle.reactive(active: Boolean, activeAxes: Axes.() -> Axes): TextStyle {
    return remember(this, active) {
        if (active) flex(activeAxes) else this
    }
}

/** Emphasized helper matching Material-Frontend's heavier, fully rounded headline style. */
fun TextStyle.emphasized(boostWeight: Float = 200f): TextStyle = flex {
    copy(
        wght = (wght + boostWeight).coerceIn(600f, 900f),
        wdth = 102f,
        rond = 100f,
    )
}

object FlexRecipes {
    val emphasize: Axes.() -> Axes = { copy(wght = (wght + 220f).coerceAtMost(900f), rond = 100f, wdth = 106f) }
    val hover: Axes.() -> Axes = { copy(wght = wght + 120f, rond = (rond + 60f).coerceAtMost(100f)) }
    val press: Axes.() -> Axes = { copy(wght = (wght + 300f).coerceAtMost(950f), wdth = 88f) }
}

/**
 * M3 type scale set in Google Sans Flex. Baseline roundness grows with size.
 */
fun flexTypography(): Typography {
    val d = Typography()
    fun s(t: TextStyle, rond: Float, wdth: Float = 100f) =
        t.flex(Axes(wght = (t.fontWeight?.weight ?: 400).toFloat(), wdth = wdth, rond = rond))
    return Typography(
        displayLarge = s(d.displayLarge, 50f),
        displayMedium = s(d.displayMedium, 50f),
        displaySmall = s(d.displaySmall, 45f),
        headlineLarge = s(d.headlineLarge, 40f),
        headlineMedium = s(d.headlineMedium, 35f),
        headlineSmall = s(d.headlineSmall, 30f),
        titleLarge = s(d.titleLarge, 25f),
        titleMedium = s(d.titleMedium, 20f),
        titleSmall = s(d.titleSmall, 20f),
        bodyLarge = s(d.bodyLarge, 0f),
        bodyMedium = s(d.bodyMedium, 0f),
        bodySmall = s(d.bodySmall, 0f),
        labelLarge = s(d.labelLarge, 30f),
        labelMedium = s(d.labelMedium, 30f),
        labelSmall = s(d.labelSmall, 30f),
    )
}
