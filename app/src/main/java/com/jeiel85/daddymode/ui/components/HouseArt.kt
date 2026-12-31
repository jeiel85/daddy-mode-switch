package com.jeiel85.daddymode.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import com.jeiel85.daddymode.ui.theme.LocalInk

/** 불 켜진 집. 아빠모드가 켜지면 밤이 되고 창에 불이 들어온다. */
@Composable
fun HouseArt(on: Boolean, modifier: Modifier = Modifier) {
    val ink = LocalInk.current
    val light by animateFloatAsState(if (on) 1f else 0f, tween(700), label = "등불")
    val house = if (on) ink.nightHouse else ink.dayHouse
    val dark = if (on) ink.night else ink.day
    Canvas(modifier.aspectRatio(1.25f)) {
        val u = size.width / 100
        fun at(x: Float, y: Float) = Offset(x * u, y * u)
        // 창에서 땅으로 떨어지는 빛
        if (light > 0) drawPath(Path().apply { moveTo(30 * u, 72 * u); lineTo(52 * u, 72 * u); lineTo(58 * u, 80 * u); lineTo(10 * u, 80 * u); close() }, ink.lamp.copy(alpha = 0.22f * light))
        drawPath(Path().apply { moveTo(10 * u, 36 * u); lineTo(50 * u, 6 * u); lineTo(90 * u, 36 * u); lineTo(90 * u, 40 * u); lineTo(10 * u, 40 * u); close() }, house)
        drawRect(house, at(70f, 8f), Size(8 * u, 16 * u))
        drawRect(house, at(17f, 38f), Size(66 * u, 34 * u))
        // 창: 네 칸
        val glass = lerp(dark, ink.lamp, light)
        listOf(27f to 45f, 38.5f to 45f, 27f to 55.5f, 38.5f to 55.5f).forEach { (x, y) -> drawRect(glass, at(x, y), Size(10 * u, 9 * u)) }
        drawRoundRect(dark, at(60f, 48f), Size(13 * u, 24 * u), CornerRadius(1.5f * u))
        drawCircle(glass, 1.1f * u, at(70f, 60f))
        drawRect(house, at(4f, 72f), Size(92 * u, 1.6f * u))
    }
}
