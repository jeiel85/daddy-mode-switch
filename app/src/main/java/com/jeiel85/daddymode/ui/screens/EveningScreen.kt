package com.jeiel85.daddymode.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Evening
import com.jeiel85.daddymode.domain.Evenings
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.ui.components.AppIcons
import com.jeiel85.daddymode.ui.components.BigNumber
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.Empty
import com.jeiel85.daddymode.ui.components.Group
import com.jeiel85.daddymode.ui.components.Line
import com.jeiel85.daddymode.ui.components.PrimaryButton
import com.jeiel85.daddymode.ui.components.SectionTitle
import com.jeiel85.daddymode.ui.components.TopBar
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.Now

@Composable
fun EveningScreen(now: Now, listening: Boolean, go: Navigator) {
    var back by rememberSaveable { mutableIntStateOf(0) }
    val ink = LocalInk.current
    val since = now.settings.since
    Column(Modifier.fillMaxSize()) {
        TopBar("저녁") { TextButton(go::family) { Text("가족 시간", style = MaterialTheme.typography.titleSmall) } }
        if (since.isEmpty()) {
            Empty("가족 시간에 휴대폰을 얼마나 볼까요?", "알림 접근을 켜면 ${Say.clock(now.settings.family.from)}부터 ${Say.clock(now.settings.family.to)} 사이에 휴대폰을 켠 횟수와 시간을 세요.") {
                if (!listening) PrimaryButton("알림 접근 켜기", go::access, Modifier.padding(top = 12.dp))
            }
            return@Column
        }
        val week = now.evenings.week(now.today, back)
        val average = now.evenings.average(week, now.today, since)
        val before = now.evenings.average(now.evenings.week(now.today, back + 1), now.today, since)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ back++ }, enabled = week.first().date > since) { Icon(AppIcons.Back, "앞 주") }
                    Text("${Days.monthDay(week.first().date)} – ${Days.monthDay(week.last().date)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    IconButton({ back-- }, enabled = back > 0) { Icon(AppIcons.Forward, "다음 주") }
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("가족 시간에 휴대폰을 본 시간", style = MaterialTheme.typography.bodyMedium, color = ink.soft)
                    if (average == null) Text("오늘 저녁부터 세고 있어요", style = MaterialTheme.typography.titleLarge)
                    else BigNumber("하루 ${Say.length(average)}", size = 36)
                    if (average != null && before != null) Text(
                        when { average < before -> "앞 주보다 ${Say.length(before - average)} 줄었어요"; average > before -> "앞 주보다 ${Say.length(average - before)} 늘었어요"; else -> "앞 주와 같아요" },
                        style = MaterialTheme.typography.bodyMedium, color = ink.soft,
                    )
                }
                Group(Modifier.padding(top = 8.dp)) { WeekChart(week, now, since) }
                if (back == 0) {
                    SectionTitle("오늘")
                    Group {
                        Fact("켠 횟수", "${now.evening.times}번")
                        Line()
                        Fact("본 시간", Say.length(now.evening.minutes))
                    }
                }
                val rests = now.house.rests.filter { Days.ofMillis(it.start).let { d -> d >= week.first().date && d <= week.last().date } }
                if (rests.isNotEmpty()) {
                    SectionTitle("내려놓기")
                    Group {
                        Fact("내려놓은 시간", Say.length(Evenings.rested(rests)))
                        Line()
                        Fact("한 번도 켜지 않은 때", "${rests.size}번 중 ${rests.count { it.looks == 0 }}번")
                    }
                }
                Text(
                    "${Say.clock(now.settings.family.from)}부터 ${Say.clock(now.settings.family.to)}까지, 화면을 켜서 끌 때까지를 세요. 시계만 보고 5초 안에 끈 것은 넣지 않아요.",
                    Modifier.padding(20.dp), style = MaterialTheme.typography.bodySmall, color = ink.soft,
                )
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) = Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    Text(value, style = MaterialTheme.typography.titleMedium)
}

/** 요일마다 막대 하나. 정한 시간이 있으면 점선으로 보이고, 넘긴 날은 붉은 막대에 글로도 적는다. */
@Composable
private fun WeekChart(week: List<Evening>, now: Now, since: String) {
    val ink = LocalInk.current
    val goal = now.settings.goal
    val top = maxOf(week.maxOf { it.minutes }, goal, 10)
    Column(Modifier.padding(16.dp)) {
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            if (goal > 0) Canvas(Modifier.fillMaxSize()) {
                val y = size.height - BAR.toPx() * goal / top
                drawLine(ink.soft, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                week.forEach { e ->
                    val counted = e.date in since..now.today
                    Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = Say.day(e.date, now.today) + if (counted) " ${Say.length(e.minutes)}" else " 세지 않음" }, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (counted) Text("${e.minutes}", style = MaterialTheme.typography.labelMedium, color = if (goal in 1..<e.minutes) ink.over else ink.ink, maxLines = 1)
                        Box(
                            Modifier.padding(top = 4.dp).width(18.dp).height(if (counted) maxOf(BAR * e.minutes.toFloat() / top.toFloat(), 2.dp) else 2.dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (!counted) ink.line else if (goal in 1..<e.minutes) ink.over else if (e.date == now.today) ink.ink else ink.ink.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(top = 6.dp).clearAndSetSemantics { }) {
            week.forEach { e -> Text(Days.weekday(e.date).toString(), Modifier.weight(1f), style = if (e.date == now.today) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall, color = if (e.date == now.today) ink.ink else ink.soft, textAlign = TextAlign.Center) }
        }
        Text(if (goal > 0) "단위는 분이고, 점선은 정해 둔 ${Say.length(goal)}이에요" else "단위는 분이에요", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall, color = ink.soft)
    }
}

private val BAR = 120.dp
