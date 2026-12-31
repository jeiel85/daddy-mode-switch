package com.jeiel85.daddymode.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.AppNames
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.ModeRepository
import com.jeiel85.daddymode.data.Reason
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.domain.Shelf
import com.jeiel85.daddymode.ui.components.AppBadge
import com.jeiel85.daddymode.ui.components.AppIcons
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.Confirm
import com.jeiel85.daddymode.ui.components.Empty
import com.jeiel85.daddymode.ui.components.Group
import com.jeiel85.daddymode.ui.components.PrimaryButton
import com.jeiel85.daddymode.ui.components.SectionTitle
import com.jeiel85.daddymode.ui.components.TopBar
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeActions
import com.jeiel85.daddymode.viewmodel.Now

@Composable
fun HeldScreen(now: Now, listening: Boolean, actions: ModeActions, go: Navigator) {
    var clearing by rememberSaveable { mutableStateOf(false) }
    val held = now.house.held
    Column(Modifier.fillMaxSize()) {
        TopBar("맡은 알림") { if (held.isNotEmpty()) IconButton({ clearing = true }) { Icon(AppIcons.Trash, "모두 지우기") } }
        if (held.isEmpty()) Empty(
            "맡아 둔 알림이 없어요",
            if (listening) "아빠모드가 켜져 있는 동안 온 회사 알림이 여기 모여요. ${ModeRepository.KEEP_HELD_DAYS}일이 지나면 저절로 지워요." else "알림 접근을 켜면 회사 알림을 맡기 시작해요.",
        ) { if (!listening) PrimaryButton("알림 접근 켜기", go::access, Modifier.padding(top = 12.dp)) }
        else Centered(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (now.waiting.isNotEmpty()) item {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("아직 안 본 알림 ${now.waiting.size}건", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TextButton(actions::seeAll) { Text("다 봤어요", style = MaterialTheme.typography.titleSmall) }
                    }
                }
                Shelf.byDay(held).forEach { (date, apps) ->
                    item(date) { SectionTitle(Say.day(date, now.today), trailing = "${apps.sumOf { it.second.size }}건") }
                    apps.forEach { (app, list) -> item("$date $app") { AppGroup(app, list, actions) } }
                }
                item {
                    Text(
                        "누르면 그 앱을 열어요. ${ModeRepository.KEEP_HELD_DAYS}일이 지난 알림은 저절로 지워요.",
                        Modifier.padding(20.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft,
                    )
                }
            }
        }
    }
    if (clearing) Confirm("맡아 둔 알림을 모두 지울까요?", "${held.size}건이 이 앱에서 사라져요. 보낸 앱에 있는 메시지는 그대로예요.", "모두 지우기", actions::clearHeld, { clearing = false })
}

@Composable
private fun AppGroup(app: String, list: List<Held>, actions: ModeActions) {
    val name = AppNames.of(LocalContext.current, app)
    var all by rememberSaveable { mutableStateOf(false) }
    Group(Modifier.padding(bottom = 10.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AppBadge(app, name)
            Text(name, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${list.size}건", style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
        }
        (if (all) list else list.take(FEW)).forEach { HeldRow(it, actions) }
        if (!all && list.size > FEW) TextButton({ all = true }, Modifier.fillMaxWidth()) { Text("${list.size - FEW}건 더 보기", style = MaterialTheme.typography.titleSmall) }
    }
}

private const val FEW = 4

@Composable
private fun HeldRow(held: Held, actions: ModeActions) {
    val ink = LocalInk.current
    val color = if (held.seen) ink.soft else ink.ink
    Row(Modifier.fillMaxWidth().clickable { actions.open(held) }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row {
                Text(held.title.ifEmpty { "제목 없음" }, Modifier.weight(1f, fill = false), style = if (held.seen) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("  " + Say.clock(Days.minuteOf(held.at)), style = MaterialTheme.typography.bodySmall, color = ink.soft)
            }
            if (held.text.isNotEmpty()) Text(held.text, style = MaterialTheme.typography.bodyMedium, color = color, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (held.reason != Reason.WORK) Text(if (held.reason == Reason.REST) "내려놓은 동안 왔어요" else "맡길 말이 들어 있어요", style = MaterialTheme.typography.bodySmall, color = ink.soft)
        }
        IconButton({ actions.delete(held) }) { Icon(AppIcons.Close, "${held.title} 알림 지우기", tint = ink.soft) }
    }
}
