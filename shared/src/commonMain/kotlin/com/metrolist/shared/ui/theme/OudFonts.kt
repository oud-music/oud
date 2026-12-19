/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.noto_sans_arabic_bold
import com.metrolist.shared.generated.resources.noto_sans_arabic_medium
import com.metrolist.shared.generated.resources.noto_sans_arabic_regular
import org.jetbrains.compose.resources.Font

/*
 * Oud fonts.
 *
 * Latin and digits ride on Roboto, which is the platform default on Android, so Latin text
 * needs no bundled file. Arabic rides on Noto Sans Arabic, bundled here because Android's
 * own Arabic face is Noto Naskh Arabic, a different and much more traditional letterform
 * than the design calls for.
 *
 * Compose has no per-glyph fallback across families, so a line takes one family: an Arabic
 * line uses Noto Sans Arabic (which carries Latin glyphs too), a Latin line uses Roboto.
 */

/** True when the app is drawing in Arabic. */
@Composable
fun oudUsesArabicFont(languageTag: String): Boolean = languageTag.startsWith("ar", ignoreCase = true)

@Composable
fun oudArabicFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.noto_sans_arabic_regular, FontWeight.Normal),
        Font(Res.font.noto_sans_arabic_medium, FontWeight.Medium),
        Font(Res.font.noto_sans_arabic_bold, FontWeight.Bold),
    )
