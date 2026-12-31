package com.jeiel85.daddymode.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jeiel85.daddymode.R

/**
 * 남색 밤과 등불 색은 '아빠모드가 켜져 있다'는 뜻으로만 쓴다. 꺼져 있을 때는 색이 빠진 낮이 된다.
 * 그 밖의 글과 막대는 먹색 하나로 그리고, 빨강은 정한 시간을 넘겼을 때만 쓴다. 색 옆에는 늘 글을 둔다.
 */
@Immutable
data class Ink(
    val paper: Color,
    val sheet: Color,
    val ink: Color,
    val soft: Color,
    val line: Color,
    val fill: Color,
    val onInk: Color,
    val over: Color,
    /** 꺼져 있을 때의 집 그림 바탕. */
    val day: Color,
    val dayHouse: Color,
    val night: Color,
    val nightHouse: Color,
    val lamp: Color = Color(0xFFFFC766),
    val onNight: Color = Color(0xFFFFFFFF),
    val onNightSoft: Color = Color(0xFFC9D2EA),
)

private val Light = Ink(
    paper = Color(0xFFF2F4F6), sheet = Color(0xFFFFFFFF), ink = Color(0xFF172033), soft = Color(0xFF566075), line = Color(0xFFD8DDE5), fill = Color(0xFFE4E8EE),
    onInk = Color(0xFFFFFFFF), over = Color(0xFFB3261E), day = Color(0xFFDCE4EC), dayHouse = Color(0xFFC3CEDA), night = Color(0xFF1E2A4A), nightHouse = Color(0xFF131C35),
)

private val Dark = Ink(
    paper = Color(0xFF0F131B), sheet = Color(0xFF181D28), ink = Color(0xFFECEFF5), soft = Color(0xFFA6AEBF), line = Color(0xFF2B3240), fill = Color(0xFF262D3B),
    onInk = Color(0xFF0F131B), over = Color(0xFFF59087), day = Color(0xFF262D3B), dayHouse = Color(0xFF363F50), night = Color(0xFF26345C), nightHouse = Color(0xFF172143),
)

val LocalInk = staticCompositionLocalOf { Light }

private val Sans = FontFamily(Font(R.font.sans_regular, FontWeight.Normal), Font(R.font.sans_bold, FontWeight.Bold))

/** 숫자 폭을 같게 해 금액의 자릿수가 줄마다 맞는다. */
private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Sans, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFeatureSettings = "tnum")

private val Type = Typography(
    displaySmall = style(34, 42, FontWeight.Bold),
    headlineMedium = style(28, 36, FontWeight.Bold),
    headlineSmall = style(23, 31, FontWeight.Bold),
    titleLarge = style(20, 28, FontWeight.Bold),
    titleMedium = style(17, 24, FontWeight.Bold),
    titleSmall = style(15, 21, FontWeight.Bold),
    bodyLarge = style(17, 25),
    bodyMedium = style(15, 22),
    bodySmall = style(13, 19),
    labelLarge = style(16, 22, FontWeight.Bold),
    labelMedium = style(13, 18, FontWeight.Bold),
    labelSmall = style(12, 16, FontWeight.Bold),
)

@Composable
fun ModeTheme(dark: Boolean, content: @Composable () -> Unit) {
    val ink = if (dark) Dark else Light
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = ink.ink, onPrimary = ink.onInk, primaryContainer = ink.fill, onPrimaryContainer = ink.ink,
        secondary = ink.ink, onSecondary = ink.onInk, secondaryContainer = ink.fill, onSecondaryContainer = ink.ink,
        tertiary = ink.ink, onTertiary = ink.onInk,
        background = ink.paper, onBackground = ink.ink, surface = ink.sheet, onSurface = ink.ink,
        surfaceVariant = ink.fill, onSurfaceVariant = ink.soft, surfaceTint = ink.sheet,
        surfaceContainerLowest = ink.sheet, surfaceContainerLow = ink.sheet, surfaceContainer = ink.sheet,
        surfaceContainerHigh = ink.sheet, surfaceContainerHighest = ink.fill,
        inverseSurface = ink.ink, inverseOnSurface = ink.onInk, inversePrimary = ink.onInk,
        outline = ink.soft, outlineVariant = ink.line, error = ink.over, onError = ink.onInk,
    )
    CompositionLocalProvider(LocalInk provides ink) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}
