/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.theme

import com.metrolist.android.R
import android.content.Context
import androidx.core.content.res.ResourcesCompat
import android.os.Build
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.android.utils.AppFontManager
import com.metrolist.android.utils.QuickFontManager
import com.metrolist.shared.settings.FontOption
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.theme.MetrolistTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
/**
 * Oud ships KO Sans for Arabic. Latin letters and digits come from Figtree: the two are chained
 * explicitly through a platform fallback typeface, because a Compose FontFamily never falls back
 * per glyph on its own.
 */
private fun oudSansFamily(context: Context): FontFamily {
    val weights =
        listOf(
            R.font.ko_sans_thin to FontWeight.Thin,
            R.font.ko_sans_extralight to FontWeight.ExtraLight,
            R.font.ko_sans_light to FontWeight.Light,
            R.font.ko_sans_regular to FontWeight.Normal,
            R.font.ko_sans_medium to FontWeight.Medium,
            R.font.ko_sans_semibold to FontWeight.SemiBold,
            R.font.ko_sans_bold to FontWeight.Bold,
        )
    val fonts =
        weights.mapNotNull { (resId, weight) ->
            val typeface = oudTypeface(context, resId) ?: return@mapNotNull null
            Font(typeface, weight)
        }
    return if (fonts.isEmpty()) FontFamily.Default else FontFamily(fonts)
}

private fun oudTypeface(
    context: Context,
    koSansRes: Int,
): Typeface? =
    try {
        val arabic = ResourcesCompat.getFont(context, koSansRes)
        if (arabic == null) {
            null
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val descriptor = context.resources.openRawResourceFd(R.font.figtree)
            if (descriptor == null) {
                arabic
            } else {
                val latin =
                    android.graphics.fonts.FontFamily
                        .Builder(android.graphics.fonts.Font.Builder(descriptor.fileDescriptor).build())
                        .build()
                descriptor.close()
                Typeface.CustomFallbackBuilder(latin).addCustomFallback(arabic).build()
            }
        } else {
            arabic
        }
    } catch (_: Throwable) {
        ResourcesCompat.getFont(context, koSansRes)
    }

@Composable
fun getAppTypography(): Typography {
    val context = LocalContext.current
    val appFont = Settings.shared.appFont
    val customFontFile = Settings.shared.androidCustomFontFile
    val activeFontId = Settings.shared.androidActiveFontId
    val font by produceState<FontFamily>(FontFamily.Default, appFont, customFontFile, activeFontId) {
        value = withContext(Dispatchers.IO) { resolveFontFamily(context, appFont, customFontFile, activeFontId) }
    }
    val typography = MetrolistTypography()

    return Typography(
        fontFamily = font,
        displayLarge = typography.displayLarge.copy(fontFamily = font),
        displayMedium = typography.displayMedium.copy(fontFamily = font),
        displaySmall = typography.displaySmall.copy(fontFamily = font),
        headlineLarge = typography.headlineLarge.copy(fontFamily = font),
        headlineMedium = typography.headlineMedium.copy(fontFamily = font),
        headlineSmall = typography.headlineSmall.copy(fontFamily = font),
        titleLarge = typography.titleLarge.copy(fontFamily = font),
        titleMedium = typography.titleMedium.copy(fontFamily = font),
        titleSmall = typography.titleSmall.copy(fontFamily = font),
        bodyLarge = typography.bodyLarge.copy(fontFamily = font),
        bodyMedium = typography.bodyMedium.copy(fontFamily = font),
        bodySmall = typography.bodySmall.copy(fontFamily = font),
        labelLarge = typography.labelLarge.copy(fontFamily = font),
        labelMedium = typography.labelMedium.copy(fontFamily = font),
        labelSmall = typography.labelSmall.copy(fontFamily = font),
    )
}

private fun resolveFontFamily(
    context: Context,
    appFont: FontOption,
    customFontFile: String,
    activeFontId: String,
): FontFamily {
    // Oud: KO Sans is the app font unless the user picked another one.
    if (activeFontId.isEmpty() && customFontFile.isBlank() && appFont == FontOption.SYSTEM) {
        return oudSansFamily(context)
    }
    when (activeFontId) {
        QuickFontManager.SYSTEM_ID -> {
            return FontFamily.Default
        }

        QuickFontManager.CUSTOM_ID -> {
            return AppFontManager.loadFontFamily(context, customFontFile)
        }

        else -> {
            if (QuickFontManager.isSupportedId(activeFontId)) {
                return QuickFontManager.loadFontFamily(context, activeFontId)
            }
        }
    }

    if (activeFontId.isNotEmpty()) return FontFamily.Default

    if (appFont == FontOption.GOOGLE_SANS) {
        return QuickFontManager.loadFontFamily(context, QuickFontManager.GOOGLE_SANS_ID)
    }

    if (customFontFile.isNotBlank()) {
        val customFont = AppFontManager.loadFontFamily(context, customFontFile)
        if (customFont != FontFamily.Default) return customFont
    }

    return FontFamily.Default
}
