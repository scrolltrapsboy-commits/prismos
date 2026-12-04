@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.prism.glass.ui

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Colour tokens copied from the PRISM CONNECT design (Tailwind config). */
object P {
    val Accent = Color(0xFFD9F33D)
    val OnAccent = Color(0xFF121826)
    val Navy = Color(0xFF121826)
    val SlateTop = Color(0xFF557196)
    val LightPrimary = Color(0xFF435E7F)
    val White = Color(0xFFFFFFFF)
    val Container = Color(0xFFE3EAF2)
    val ContainerLow = Color(0xFFEEF2F7)
    val OnSurfaceVariant = Color(0xFF43474E)
    val OutlineVariant = Color(0xFFC3C6CE)
    val Error = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnErrorContainer = Color(0xFF93000A)
    val Success = Color(0xFF15803D)
    val Warning = Color(0xFFA16207)
    val Bg = Brush.verticalGradient(listOf(LightPrimary, SlateTop, Navy))
}

class Fonts(val body: FontFamily, val head: FontFamily, val mono: FontFamily, val symbols: FontFamily)

fun loadFonts(ctx: Context): Fonts {
    val am = ctx.assets
    fun family(vararg w: Int, file: String): FontFamily = try {
        FontFamily(w.map { Font("fonts/$file", am, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) })
    } catch (_: Throwable) { FontFamily.Default }
    val body = try { FontFamily(Font("fonts/Alata.ttf", am)) } catch (_: Throwable) { FontFamily.Default }
    val head = family(400, 500, 600, 700, file = "RadioCanadaBig.ttf")
    val mono = family(400, 500, 600, file = "SplineSansMono.ttf")
    val sym = try {
        FontFamily(Font("fonts/MaterialSymbols.ttf", am, FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.Setting("FILL", 0f), FontVariation.Setting("GRAD", 0f), FontVariation.Setting("opsz", 24f), FontVariation.weight(400))))
    } catch (_: Throwable) { FontFamily.Default }
    return Fonts(body, head, mono, sym)
}

val LocalFonts = compositionLocalOf<Fonts> { error("fonts not provided") }
