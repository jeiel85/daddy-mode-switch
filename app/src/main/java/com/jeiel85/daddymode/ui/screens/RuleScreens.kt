package com.jeiel85.daddymode.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.InstalledApp
import com.jeiel85.daddymode.data.Errand
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.Errands
import com.jeiel85.daddymode.domain.FamilyTime
import com.jeiel85.daddymode.domain.Rules
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.domain.WorkHours
import com.jeiel85.daddymode.ui.components.AppBadge
import com.jeiel85.daddymode.ui.components.AppIcons
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.Choice
import com.jeiel85.daddymode.ui.components.Choices
import com.jeiel85.daddymode.ui.components.Group
import com.jeiel85.daddymode.ui.components.Line
import com.jeiel85.daddymode.ui.components.LineField
import com.jeiel85.daddymode.ui.components.PrimaryButton
import com.jeiel85.daddymode.ui.components.SectionTitle
import com.jeiel85.daddymode.ui.components.TimeRow
import com.jeiel85.daddymode.ui.components.Toggle
import com.jeiel85.daddymode.ui.components.TopBar
import com.jeiel85.daddymode.ui.components.WeekdayRow
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeActions
import com.jeiel85.daddymode.viewmodel.Now

/** 제목과 뒤로 단추 아래에 길게 이어지는 설정 화면. */
@Composable
private fun Page(title: String, go: Navigator, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize()) {
    TopBar(title, go::back)
    Centered(Modifier.weight(1f)) { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) { content() } }
}

@Composable
private fun Note(text: String) = Text(text, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)

@Composable
fun HoursScreen(now: Now, actions: ModeActions, go: Navigator) = Page("회사 시간", go) { HoursForm(now.settings.hours, actions) }

@Composable
fun HoursForm(hours: WorkHours, actions: ModeActions) {
    fun set(next: WorkHours) = actions.update { it.copy(hours = next) }
    Group {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("회사 가는 날", style = MaterialTheme.typography.bodyLarge)
            WeekdayRow(hours.days) { set(hours.copy(days = it)) }
        }
        Line()
        TimeRow("출근", hours.start) { set(hours.copy(start = it)) }
        Line()
        TimeRow("퇴근", hours.end) { set(hours.copy(end = it)) }
    }
    Note(
        when {
            hours.days.isEmpty() -> "회사 가는 날이 없으면 아빠모드가 늘 켜져 있어요."
            hours.start == hours.end -> "출근과 퇴근이 같으면 하루 내내 일하는 것으로 봐요."
            hours.end < hours.start -> "이튿날 ${Say.clock(hours.end)}에 끝나는 밤 근무로 봐요."
            else -> "${Say.weekdays(hours.days)} ${Say.clock(hours.end)}부터 다음 출근까지, 그리고 쉬는 날에는 하루 내내 아빠모드가 켜져요."
        }
    )
}

@Composable
fun AppsScreen(now: Now, installed: List<InstalledApp>?, actions: ModeActions, go: Navigator) = Page("회사 앱", go) {
    Note("고른 앱의 알림은 아빠모드가 켜져 있는 동안 모두 맡아요.")
    AppsForm(now.settings.rules.workApps, installed, actions)
}

@Composable
fun AppsForm(chosen: Set<String>, installed: List<InstalledApp>?, actions: ModeActions) {
    var word by rememberSaveable { mutableStateOf("") }
    // 고르는 동안 차례가 바뀌면 엉뚱한 앱을 누르게 된다. 화면을 열 때 고른 것만 위로 올린다.
    val first = remember { chosen }
    if (installed == null) return Note("앱 목록을 읽고 있어요")
    LineField(word, { word = it }, "앱 찾기", Modifier.padding(horizontal = 16.dp))
    val found = installed.filter { word.isBlank() || word.trim().lowercase() in it.name.lowercase() }
    val (top, rest) = found.partition { it.work || it.id in first }
    AppList("회사에서 쓸 법한 앱", top, chosen, actions)
    AppList(if (top.isEmpty()) "휴대폰에 있는 앱" else "다른 앱", rest, chosen, actions)
    if (found.isEmpty()) Note("'${word.trim()}'라는 앱이 없어요")
}

@Composable
private fun AppList(title: String, apps: List<InstalledApp>, chosen: Set<String>, actions: ModeActions) {
    if (apps.isEmpty()) return
    SectionTitle(title)
    Group {
        apps.forEachIndexed { i, app ->
            if (i > 0) Line()
            Row(
                Modifier.fillMaxWidth().toggleable(app.id in chosen, role = Role.Checkbox) { on -> actions.update { s -> s.copy(rules = s.rules.copy(workApps = if (on) s.rules.workApps + app.id else s.rules.workApps - app.id)) } }
                    .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppBadge(app.id, app.name)
                Text(app.name, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge)
                Checkbox(app.id in chosen, null)
            }
        }
    }
}

@Composable
fun WordsScreen(now: Now, actions: ModeActions, go: Navigator) = Page("맡길 말과 통과시킬 말", go) {
    val rules = now.settings.rules
    fun set(change: (Rules) -> Rules) = actions.update { it.copy(rules = change(it.rules)) }
    Words("맡길 방이나 사람 이름", "카톡처럼 식구와도 쓰는 앱에서, 보낸 사람이나 방 이름에 이 말이 든 알림만 맡아요.", "예: 영업1팀", rules.holdWords, emptyList()) { v -> set { it.copy(holdWords = v) } }
    Words("통과시킬 말", "보낸 사람이나 글에 이 말이 들어 있으면 맡지 않고 바로 알려요.", "예: 긴급, 어린이집", rules.passWords, listOf("긴급", "장애", "사고")) { v -> set { it.copy(passWords = v) } }
    SectionTitle("잇따라 오는 알림")
    Group { Toggle("5분 안에 세 번째면 통과", "같은 사람이 거듭 보내면 급한 일로 봐요", rules.passRepeats, Modifier.padding(horizontal = 16.dp)) { v -> set { it.copy(passRepeats = v) } } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Words(title: String, body: String, example: String, words: List<String>, offers: List<String>, onChange: (List<String>) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    fun add(word: String) { val w = word.trim(); if (w.isNotEmpty() && w !in words) onChange(words + w) }
    fun add() { text.split(",").fold(words) { all, w -> w.trim().let { if (it.isEmpty() || it in all) all else all + it } }.let { if (it != words) onChange(it) }; text = "" }
    SectionTitle(title)
    Group {
        Text(body, Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
        if (words.isNotEmpty()) FlowRow(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            words.forEach { w ->
                Row(
                    Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).background(LocalInk.current.fill).clickable(onClickLabel = "빼기") { onChange(words - w) }.padding(start = 14.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(w, style = MaterialTheme.typography.bodyMedium)
                    Icon(AppIcons.Close, "$w 빼기", Modifier.padding(start = 6.dp).size(16.dp))
                }
            }
        }
        LineField(
            text, { text = it }, "더하기", placeholder = example, keyboard = KeyboardOptions(imeAction = ImeAction.Done), done = ::add,
            trailing = { if (text.isNotBlank()) IconButton(::add) { Icon(AppIcons.Plus, "$title 더하기") } },
        )
        val left = offers.filter { it !in words }
        if (left.isNotEmpty()) FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { left.forEach { w -> Choice("+ $w", false, { add(w) }) } }
    }
}

@Composable
fun FamilyScreen(now: Now, actions: ModeActions, go: Navigator) = Page("가족 시간", go) {
    val family = now.settings.family
    // 거꾸로 되지 않게 한쪽을 옮기면 다른 쪽도 적어도 30분 떨어지게 민다.
    fun set(from: Int, to: Int) = actions.update { it.copy(family = FamilyTime(from, to)) }
    Note("날마다 이 시간에 휴대폰을 몇 번, 얼마나 봤는지 세요.")
    Group {
        TimeRow("시작", family.from) { v -> minOf(v, LAST - GAP).let { set(it, maxOf(family.to, it + GAP)) } }
        Line()
        TimeRow("끝", family.to) { v -> maxOf(v, GAP).let { set(minOf(family.from, it - GAP), it) } }
    }
    SectionTitle("하루에 볼 시간")
    val goals = listOf(0 to "정하지 않음", 15 to "15분", 30 to "30분", 60 to "1시간")
    Choices(goals.map { it.second }, goals.firstOrNull { it.first == now.settings.goal }?.second.orEmpty(), { label -> actions.update { it.copy(goal = goals.first { g -> g.second == label }.first) } }, Modifier.padding(horizontal = 16.dp))
    Note("정해 두면 '저녁' 그림에 점선으로 보이고, 넘긴 날은 붉게 보여요. 휴대폰을 막지는 않아요.")
}

private const val GAP = 30
private const val LAST = 23 * 60 + 59

@Composable
fun ErrandScreen(now: Now, actions: ModeActions, go: Navigator, id: Long) {
    val old = now.house.errands.firstOrNull { it.id == id }
    var text by rememberSaveable { mutableStateOf(old?.text.orEmpty()) }
    var days by rememberSaveable { mutableIntStateOf(old?.days ?: 0) }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (old == null) "챙길 것 더하기" else "챙길 것 고치기", go::back, close = true) {
            if (old != null) IconButton({ actions.delete(old); go.back() }) { Icon(AppIcons.Trash, "챙길 것 지우기") }
        }
        Centered(Modifier.weight(1f)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                LineField(text, { text = it.take(60) }, "살 것이나 할 일")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("되풀이할 요일", style = MaterialTheme.typography.titleSmall)
                    WeekdayRow(Errands.days(Errand(text = "", days = days))) { days = Errands.mask(it) }
                    Text(if (days == 0) "고르지 않으면 한 번 챙기고 끝나요" else "${Say.weekdays(Errands.days(Errand(text = "", days = days)))}마다 다시 나와요", style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
                }
            }
        }
        Centered { PrimaryButton("저장", { actions.save((old ?: Errand(text = "")).copy(text = text.trim(), days = days)); go.back() }, Modifier.fillMaxWidth().padding(16.dp), enabled = text.isNotBlank()) }
    }
}

/** 1.0에서 적은 기분과 호흡. */
@Composable
fun OldScreen(now: Now, go: Navigator) = Page("1.0에서 적은 기록", go) {
    now.house.old.forEach { record ->
        SectionTitle(Days.long(record.date))
        Group { Text(record.text, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium) }
    }
}
