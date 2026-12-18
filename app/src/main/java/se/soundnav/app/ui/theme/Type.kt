package se.soundnav.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import se.soundnav.app.R
import se.soundnav.app.data.local.AppFont

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

/** One variable font file, instanced at the four weights the app uses. */
@OptIn(ExperimentalTextApi::class)
private fun variableFontFamily(resId: Int): FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            resId = resId,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)

val Inter = variableFontFamily(R.font.inter_variable)
val Manrope = variableFontFamily(R.font.manrope_variable)

fun AppFont.fontFamily(): FontFamily = when (this) {
    AppFont.PLUS_JAKARTA_SANS -> PlusJakartaSans
    AppFont.INTER -> Inter
    AppFont.MANROPE -> Manrope
}

private val DefaultTypography = Typography()

/** The app's type scale set in [family]. */
fun soundnavTypography(family: FontFamily): Typography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(fontFamily = family),
    displayMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
    ),
    displaySmall = DefaultTypography.displaySmall.copy(fontFamily = family),
    headlineLarge = DefaultTypography.headlineLarge.copy(fontFamily = family),
    headlineMedium = DefaultTypography.headlineMedium.copy(fontFamily = family),
    headlineSmall = DefaultTypography.headlineSmall.copy(fontFamily = family),
    titleLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = DefaultTypography.titleMedium.copy(fontFamily = family),
    titleSmall = DefaultTypography.titleSmall.copy(fontFamily = family),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = DefaultTypography.bodyMedium.copy(fontFamily = family),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = family),
    labelLarge = DefaultTypography.labelLarge.copy(fontFamily = family),
    labelMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = DefaultTypography.labelSmall.copy(fontFamily = family),
)

private val typographies = AppFont.entries.associateWith { soundnavTypography(it.fontFamily()) }

fun AppFont.typography(): Typography = typographies.getValue(this)

val Typography = AppFont.PLUS_JAKARTA_SANS.typography()
