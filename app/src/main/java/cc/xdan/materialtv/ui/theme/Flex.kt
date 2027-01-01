package cc.xdan.materialtv.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
                        style = FontStyle.Normal,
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

/** Applies tabular numerals (`tnum`) so clocks, percentages, and counters never jitter. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Switches cleanly between two pre-cached variable font styles without allocating
 * new Font/FontVariation objects on every animation frame (major win on TV SoCs).
 */
@Composable
fun TextStyle.reactive(active: Boolean, activeAxes: Axes.() -> Axes): TextStyle {
    return remember(this, active) {
        if (active) flex(activeAxes) else this
    }
}

/** Emphasized helper for heavier, rounded M3 Expressive display & shelf headlines. */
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
 * Editorial M3 Expressive type scale set in Google Sans Flex:
 * bold tight-tracked display & headline styles with tabular numerals on displays,
 * paired with crisp readable body and active label styles for 10-foot TV viewing.
 */
fun flexTypography(): Typography {
    val d = Typography()
    fun s(
        t: TextStyle,
        rond: Float,
        wdth: Float = 100f,
        wght: Float = (t.fontWeight?.weight ?: 400).toFloat(),
    ) = t.flex(Axes(wght = wght, wdth = wdth, rond = rond))
    return Typography(
        displayLarge = s(d.displayLarge, rond = 65f, wght = 720f).copy(
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        displayMedium = s(d.displayMedium, rond = 65f, wght = 720f).copy(
            letterSpacing = (-1.0).sp,
            fontFeatureSettings = "tnum",
        ),
        displaySmall = s(d.displaySmall, rond = 60f, wght = 700f).copy(
            letterSpacing = (-0.6).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = s(d.headlineLarge, rond = 55f, wght = 700f).copy(letterSpacing = (-0.4).sp),
        headlineMedium = s(d.headlineMedium, rond = 50f, wght = 680f).copy(letterSpacing = (-0.25).sp),
        headlineSmall = s(d.headlineSmall, rond = 45f, wght = 640f),
        titleLarge = s(d.titleLarge, rond = 35f, wght = 620f),
        titleMedium = s(d.titleMedium, rond = 30f, wght = 600f),
        titleSmall = s(d.titleSmall, rond = 30f, wght = 600f),
        bodyLarge = s(d.bodyLarge, rond = 10f, wght = 440f),
        bodyMedium = s(d.bodyMedium, rond = 10f, wght = 480f),
        bodySmall = s(d.bodySmall, rond = 10f, wght = 500f),
        labelLarge = s(d.labelLarge, rond = 45f, wght = 640f),
        labelMedium = s(d.labelMedium, rond = 40f, wght = 620f),
        labelSmall = s(d.labelSmall, rond = 40f, wght = 620f),
    )
}

/**
 * Editorial emphasized helpers for TV clocks, section eyebrows, and tabular stats.
 */
object HearthEmphasizedType {
    val clockPill: TextStyle by lazy {
        TextStyle(
            fontSize = 20.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum",
        ).flex(Axes(wght = 740f, wdth = 96f, rond = 95f, opsz = 22f))
    }

    val clockHero: TextStyle by lazy {
        TextStyle(
            fontSize = 38.sp,
            lineHeight = 42.sp,
            letterSpacing = (-1.1).sp,
            fontFeatureSettings = "tnum",
        ).flex(Axes(wght = 760f, wdth = 96f, rond = 95f, opsz = 38f))
    }

    val eyebrow: TextStyle by lazy {
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.9.sp,
        ).flex(Axes(wght = 760f, wdth = 104f, rond = 90f, opsz = 12f))
    }

    val tabularChip: TextStyle by lazy {
        TextStyle(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = "tnum",
        ).flex(Axes(wght = 680f, wdth = 98f, rond = 90f, opsz = 14f))
    }
}
