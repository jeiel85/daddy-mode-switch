package com.jeiel85.daddymode.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** 굵기가 같은 선으로만 그린 아이콘. */
object AppIcons {
    private fun icon(name: String, data: String, filled: Boolean = false, mirror: Boolean = false, width: Float = 1.8f) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).addPath(
            pathData = addPathNodes(data),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()

    val More by lazy { icon("more", "M4.5 7h15M4.5 12h15M4.5 17h15") }
    val Plus by lazy { icon("plus", "M12 5v14M5 12h14") }
    val Back by lazy { icon("back", "M15 5l-7 7 7 7", mirror = true) }
    val Forward by lazy { icon("forward", "M9 5l7 7-7 7", mirror = true) }
    val Close by lazy { icon("close", "M6 6l12 12M18 6L6 18") }
    val Check by lazy { icon("check", "M5 12.500l4.500 4.500L19 7") }
    val Trash by lazy { icon("trash", "M4.500 7h15M9.500 7V4h5v3M6.500 7l.8 13h9.400l.8-13M10.300 11v5.500M13.700 11v5.500") }
    val House by lazy { icon("house", "M4 11.500L12 4.500l8 7M6 10v9.500h12V10M10 19.500v-5h4v5") }
    val Tray by lazy { icon("tray", "M4 13.500l2.500-8h11l2.500 8v5.500H4zM4 13.500h5l1 2.500h4l1-2.500h5") }
    val Moon by lazy { icon("moon", "M19 14.500A7.500 7.500 0 0 1 9.500 5a7.500 7.500 0 1 0 9.500 9.500z") }
}
