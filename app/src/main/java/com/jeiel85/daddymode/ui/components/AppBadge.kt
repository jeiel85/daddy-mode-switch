package com.jeiel85.daddymode.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.jeiel85.daddymode.AppNames
import com.jeiel85.daddymode.ui.theme.LocalInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 앱 아이콘. 지워진 앱처럼 아이콘을 얻지 못하면 이름의 첫 글자를 보인다. */
@Composable
fun AppBadge(id: String, name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, id) { value = withContext(Dispatchers.IO) { runCatching { AppNames.icon(context, id)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull() } }
    val ink = LocalInk.current
    Box(modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(if (icon == null) ink.fill else Color.Transparent), contentAlignment = Alignment.Center) {
        icon?.let { Image(it, null, Modifier.fillMaxSize()) } ?: Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleSmall, color = ink.soft)
    }
}
