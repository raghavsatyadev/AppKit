@file:OptIn(ExperimentalTextApi::class)

package io.github.raghavsatyadev.appkit.theme.ui

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.raghavsatyadev.appkit.theme.resources.Res
import io.github.raghavsatyadev.appkit.theme.resources.gflex_variable
import org.jetbrains.compose.resources.Font

/** Optical grade for [darkTheme]: light text on dark blooms, so dark mode thins it a step. */
fun flexGrade(darkTheme: Boolean): Float = if (darkTheme) -25f else 0f

/**
 * Bundled Google Sans Flex (`gflex_variable.ttf`) at fixed axes: optical size [opsz], width
 * [wdth], roundness [rond] and grade [grad]. Holds Normal through ExtraBold, each with its own
 * `wght` axis value, so `FontWeight` picks a real instance instead of a synthesized bold.
 */
@Composable
fun flexFontFamily(
  opsz: Float = 16f,
  wdth: Float = 100f,
  rond: Float = 15f,
  grad: Float = 0f,
): FontFamily {
  val regular = flexFont(FontWeight.Normal, opsz, wdth, rond, grad)
  val medium = flexFont(FontWeight.Medium, opsz, wdth, rond, grad)
  val semiBold = flexFont(FontWeight.SemiBold, opsz, wdth, rond, grad)
  val bold = flexFont(FontWeight.Bold, opsz, wdth, rond, grad)
  val extraBold = flexFont(FontWeight.ExtraBold, opsz, wdth, rond, grad)
  return remember(regular, medium, semiBold, bold, extraBold) {
    FontFamily(regular, medium, semiBold, bold, extraBold)
  }
}

/**
 * Material 3 Expressive typography on Google Sans Flex. Display styles are dense and rounded
 * (`opsz 96`, `wdth 95`, `ROND 55`), headlines a step calmer, body text neutral; [darkTheme] steps
 * the grade to -25 against halation, and [tabularNumbers] sets `"tnum"` everywhere so counts,
 * prices and timers never jitter as digits change.
 */
@Composable
fun expressiveTypography(
  darkTheme: Boolean,
  tabularNumbers: Boolean = true,
  displayRond: Float = 55f,
  headlineRond: Float = 45f,
  bodyRond: Float = 15f,
): Typography {
  val grad = flexGrade(darkTheme)
  val display = flexFontFamily(opsz = 96f, wdth = 95f, rond = displayRond, grad = grad)
  val headline = flexFontFamily(opsz = 32f, wdth = 98f, rond = headlineRond, grad = grad)
  val body = flexFontFamily(opsz = 16f, wdth = 100f, rond = bodyRond, grad = grad)
  return remember(display, headline, body, tabularNumbers) {
    val base = Typography()
    fun TextStyle.role(family: FontFamily, weight: FontWeight): TextStyle =
      copy(
        fontFamily = family,
        fontWeight = weight,
        fontFeatureSettings = if (tabularNumbers) "tnum" else fontFeatureSettings,
      )
    base.copy(
      displayLarge = base.displayLarge.role(display, FontWeight.Bold).copy(letterSpacing = (-0.6).sp),
      displayMedium =
        base.displayMedium.role(display, FontWeight.Bold).copy(letterSpacing = (-0.5).sp),
      displaySmall =
        base.displaySmall.role(display, FontWeight.Bold).copy(letterSpacing = (-0.35).sp),
      headlineLarge =
        base.headlineLarge.role(headline, FontWeight.Bold).copy(letterSpacing = (-0.25).sp),
      headlineMedium =
        base.headlineMedium.role(headline, FontWeight.SemiBold).copy(letterSpacing = (-0.15).sp),
      headlineSmall = base.headlineSmall.role(headline, FontWeight.SemiBold),
      titleLarge = base.titleLarge.role(headline, FontWeight.SemiBold),
      titleMedium = base.titleMedium.role(body, FontWeight.SemiBold),
      titleSmall = base.titleSmall.role(body, FontWeight.Medium),
      bodyLarge = base.bodyLarge.role(body, FontWeight.Normal),
      bodyMedium = base.bodyMedium.role(body, FontWeight.Normal),
      bodySmall = base.bodySmall.role(body, FontWeight.Normal),
      labelLarge = base.labelLarge.role(body, FontWeight.Medium),
      labelMedium = base.labelMedium.role(body, FontWeight.Medium),
      labelSmall = base.labelSmall.role(body, FontWeight.Medium),
    )
  }
}

@Composable
private fun flexFont(weight: FontWeight, opsz: Float, wdth: Float, rond: Float, grad: Float) =
  Font(
    resource = Res.font.gflex_variable,
    weight = weight,
    style = FontStyle.Normal,
    variationSettings =
      FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.width(wdth),
        FontVariation.Setting("GRAD", grad),
        FontVariation.Setting("opsz", opsz),
        FontVariation.Setting("ROND", rond),
      ),
  )
