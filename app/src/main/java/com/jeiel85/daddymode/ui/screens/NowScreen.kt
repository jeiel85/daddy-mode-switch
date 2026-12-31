package com.jeiel85.daddymode.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import com.jeiel85.daddymode.domain.Override
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.domain.Schedule
import com.jeiel85.daddymode.ui.components.AppIcons
import com.jeiel85.daddymode.ui.components.Card
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.Choice
import com.jeiel85.daddymode.ui.components.Group
import com.jeiel85.daddymode.ui.components.HouseArt
import com.jeiel85.daddymode.ui.components.Item
import com.jeiel85.daddymode.ui.components.Line
import com.jeiel85.daddymode.ui.components.LineField
import com.jeiel85.daddymode.ui.components.SecondaryButton
import com.jeiel85.daddymode.ui.components.SectionTitle
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeActions
import com.jeiel85.daddymode.viewmodel.Now

@Composable
fun NowScreen(now: Now, listening: Boolean, actions: ModeActions, go: Navigator) = Centered {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 32.dp)) {
        Hero(now, listening, actions, go)
        if (!listening) Card(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            Item("알림 접근이 꺼져 있어요", "켜야 회사 알림을 맡고, 휴대폰 본 시간을 셀 수 있어요", "켜기") { go.access() }
        }
        else if (now.settings.rules.run { workApps.isEmpty() && holdWords.isEmpty() }) Card(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            Item("아직 맡을 앱이 없어요", "회사 앱을 고르면 그 앱의 알림을 맡아요", "고르기") { go.apps() }
        }
        RestCard(now, actions)
        ErrandCard(now, actions, go)
        if (listening) {
            SectionTitle("오늘 저녁")
            Group {
                Item(
                    if (Days.minuteOf(now.at) < now.settings.family.from) "아직 가족 시간 전이에요" else if (now.evening.times == 0) "아직 센 시간이 없어요" else "휴대폰을 ${now.evening.times}번, ${Say.length(now.evening.minutes)} 봤어요",
                    "${Say.clock(now.settings.family.from)}부터 ${Say.clock(now.settings.family.to)}까지 세요",
                ) { go.tab(Tab.EVENING) }
            }
        }
    }
}

/** 집 그림과 지금 상태. 이 화면에서 색이 있는 곳은 여기뿐이다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(now: Now, listening: Boolean, actions: ModeActions, go: Navigator) {
    val ink = LocalInk.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    var leave by rememberSaveable { mutableStateOf(false) }
    val back by animateColorAsState(if (now.on) ink.night else ink.day, label = "바탕")
    val main = if (now.on) ink.onNight else ink.ink
    val soft = if (now.on) ink.onNightSoft else ink.soft
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(back)) {
        Row(Modifier.padding(start = 20.dp, top = 20.dp, end = 12.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                Text(if (now.on) "아빠모드 켜짐" else if (now.atWork) "회사 시간" else "잠시 꺼 둠", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, color = main)
                Text(statusLine(now), style = MaterialTheme.typography.bodyMedium, color = soft)
            }
            HouseArt(now.on, Modifier.width(118.dp))
        }
        if (now.on && listening) Row(
            Modifier.fillMaxWidth().clickable { go.tab(Tab.HELD) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("맡아 둔 알림", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = main)
            Text("${now.waiting.size}건", style = MaterialTheme.typography.titleLarge, color = if (now.waiting.isEmpty()) soft else ink.lamp)
            Icon(AppIcons.Forward, null, Modifier.padding(start = 4.dp), tint = soft)
        }
        FlowRow(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                now.overridden -> HeroButton("회사 시간대로 돌아가기", now.on) { actions.setOverride(null) }
                now.on -> HeroButton("일하는 중이에요", now.on) { choosing = true }
                else -> HeroButton("지금 퇴근", now.on, strong = true) { actions.setOverride(Override(true, Schedule(now.settings.hours).shiftEnd(now.at) ?: (now.at + 3_600_000))) }
            }
            if (!(now.overridden && now.on)) HeroButton("휴가예요", now.on) { leave = true }
        }
    }
    if (choosing) OffSheet(now, { choosing = false }) { until -> choosing = false; actions.setOverride(Override(false, until)) }
    if (leave) LeaveDialog(now, { leave = false }) { last -> leave = false; actions.setOverride(Override(true, Days.at(Days.plus(last, 1), 0))) }
}

/** 켜짐이 언제까지인지, 꺼짐이면 언제 켜지는지. */
fun statusLine(now: Now): String {
    val change = now.changesAt?.let(now::coming)
    return when {
        now.on && change == null -> "회사 가는 날을 정하지 않아 늘 켜져 있어요"
        now.on -> "${change}까지"
        change == null -> "아빠모드를 꺼 두었어요"
        else -> "${change}에 켜져요"
    }
}

@Composable
private fun HeroButton(text: String, on: Boolean, strong: Boolean = false, onClick: () -> Unit) {
    val ink = LocalInk.current
    val color = if (on) ink.onNight else ink.ink
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).background(if (strong) ink.ink else color.copy(alpha = 0.10f)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleSmall, color = if (strong) ink.onInk else color) }
}

/** 집에서도 일해야 할 때 얼마나 꺼 둘지. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OffSheet(now: Now, onDismiss: () -> Unit, onPick: (Long) -> Unit) = ModalBottomSheet(onDismiss, containerColor = LocalInk.current.sheet) { OffChoices(now, onPick) }

@Composable
fun OffChoices(now: Now, onPick: (Long) -> Unit) = Column(Modifier.padding(bottom = 24.dp)) {
    Text("언제까지 꺼 둘까요?", Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    val next = Schedule(now.settings.hours).nextStart(now.at)
    listOfNotNull(
        "1시간 뒤" to now.at + 3_600_000, "2시간 뒤" to now.at + 2 * 3_600_000, "4시간 뒤" to now.at + 4 * 3_600_000, next?.let { "다음 출근" to it },
    ).filter { next == null || it.second <= next }.forEach { (label, until) -> Item(label, value = now.coming(until)) { onPick(until) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeaveDialog(now: Now, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val first = Days.toUtcMillis(now.today)
    val state = rememberDatePickerState(first, selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= first })
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ state.selectedDateMillis?.let { onPick(Days.fromUtcMillis(it)) } }) { Text("이날까지 켜 두기") } },
        dismissButton = { TextButton(onDismiss) { Text("취소") } },
    ) { DatePicker(state, title = { Text("쉬는 마지막 날", Modifier.padding(start = 24.dp, top = 16.dp), style = MaterialTheme.typography.titleSmall) }) }
}

/** 휴대폰 내려놓기. 하는 동안에는 통과시킬 말과 전화만 빼고 모두 맡는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestCard(now: Now, actions: ModeActions) {
    SectionTitle("휴대폰 내려놓기")
    Group {
        val left = now.restLeft
        val resting = now.settings.resting
        if (left != null && resting != null) Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text("${Say.length(left)} 남았어요", style = MaterialTheme.typography.titleLarge)
                Text(
                    (if (resting.looks == 0) "아직 한 번도 켜지 않았어요" else "${resting.looks}번 켰어요") + ". 전화와 통과시킬 말만 빼고 모든 알림을 맡고 있어요",
                    style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft,
                )
            }
            SecondaryButton("그만하기", actions::stopRest, Modifier.fillMaxWidth())
        }
        else Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("이 시간 동안은 전화만 빼고 모든 알림을 맡아요", style = MaterialTheme.typography.bodyMedium, color = LocalInk.current.soft)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60, 120).forEach { m -> Choice(Say.length(m), false, { actions.startRest(m) }) }
            }
        }
    }
}

@Composable
private fun ErrandCard(now: Now, actions: ModeActions, go: Navigator) {
    var text by rememberSaveable { mutableStateOf("") }
    fun add() { if (text.isNotBlank()) { actions.save(Errand(text = text.trim())); text = "" } }
    SectionTitle("퇴근길에 챙길 것")
    Group {
        now.errands.forEach { errand ->
            val done = Errands.isDone(errand, now.today)
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).toggleable(done, role = Role.Checkbox) { actions.check(errand, it) }.padding(start = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(done, null, Modifier.padding(12.dp))
                    Column {
                        Text(errand.text, style = MaterialTheme.typography.bodyLarge, color = if (done) LocalInk.current.soft else LocalInk.current.ink, textDecoration = if (done) TextDecoration.LineThrough else null)
                        if (Errands.repeats(errand)) Text("${Say.weekdays(Errands.days(errand))}마다", style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
                    }
                }
                IconButton({ go.errand(errand.id) }) { Icon(AppIcons.Forward, "${errand.text} 고치기", tint = LocalInk.current.soft) }
            }
            Line()
        }
        LineField(
            text, { text = it.take(60) }, "살 것이나 할 일", placeholder = "예: 기저귀, 세탁물 찾기",
            keyboard = KeyboardOptions(imeAction = ImeAction.Done), done = ::add,
            trailing = { if (text.isNotBlank()) IconButton(::add) { Icon(AppIcons.Plus, "챙길 것 더하기") } },
        )
    }
    val later = now.house.errands.filter { it !in now.errands && Errands.repeats(it) }
    if (later.isNotEmpty()) Text(
        "다른 요일: " + later.joinToString(", ") { "${it.text}(${Say.weekdays(Errands.days(it))})" },
        Modifier.clickable { go.errand(later.first().id) }.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft,
    )
}
