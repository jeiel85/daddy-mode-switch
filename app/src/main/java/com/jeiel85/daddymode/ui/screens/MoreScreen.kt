package com.jeiel85.daddymode.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.BuildConfig
import com.jeiel85.daddymode.data.ThemeMode
import com.jeiel85.daddymode.domain.Say
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.Choices
import com.jeiel85.daddymode.ui.components.Confirm
import com.jeiel85.daddymode.ui.components.Group
import com.jeiel85.daddymode.ui.components.Item
import com.jeiel85.daddymode.ui.components.Line
import com.jeiel85.daddymode.ui.components.SectionTitle
import com.jeiel85.daddymode.ui.components.Toggle
import com.jeiel85.daddymode.ui.components.TopBar
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeActions
import com.jeiel85.daddymode.viewmodel.Now

@Composable
fun MoreScreen(now: Now, listening: Boolean, actions: ModeActions, go: Navigator) {
    var clearing by rememberSaveable { mutableStateOf(false) }
    val s = now.settings
    val rules = s.rules
    Column(Modifier.fillMaxSize()) {
        TopBar("더보기")
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                Group {
                    Item("회사 시간", if (s.hours.days.isEmpty()) "회사 가는 날이 없어요" else "${Say.weekdays(s.hours.days)} ${Say.clock(s.hours.start)}부터 ${Say.clock(s.hours.end)}까지") { go.hours() }
                    Line()
                    Item("회사 앱", if (rules.workApps.isEmpty()) "아직 고르지 않았어요" else "이 앱들의 알림을 맡아요", value = if (rules.workApps.isEmpty()) "" else "${rules.workApps.size}개") { go.apps() }
                    Line()
                    Item("맡길 말과 통과시킬 말", listOfNotNull(
                        rules.holdWords.takeIf { it.isNotEmpty() }?.let { "맡기기: ${it.joinToString(", ")}" }, rules.passWords.takeIf { it.isNotEmpty() }?.let { "통과: ${it.joinToString(", ")}" },
                    ).joinToString("\n").ifEmpty { "카톡의 회사 방만 맡기거나, 급한 말은 바로 받아요" }) { go.words() }
                    Line()
                    Item("가족 시간", "${Say.clock(s.family.from)}부터 ${Say.clock(s.family.to)}까지") { go.family() }
                    Line()
                    Item("알림 접근", if (listening) "켜져 있어요" else "꺼져 있어서 알림을 맡지 못해요") { go.access() }
                }
                SectionTitle("알림")
                Group {
                    val pad = Modifier.padding(horizontal = 16.dp)
                    Toggle("맡은 알림은 울리지 않기", "끄면 맡기 전에 한 번 울릴 수 있어요", s.quiet, pad) { v -> actions.update { it.copy(quiet = v) } }
                    Line()
                    Toggle("출근할 때 맡아 둔 알림 알리기", "몇 건이 모였는지 한 번에 알려요", s.notifyBack, pad) { v -> actions.update { it.copy(notifyBack = v) } }
                    Line()
                    Toggle("퇴근할 때 챙길 것 알리기", "적어 둔 것이 있을 때만 알려요", s.notifyErrands, pad) { v -> actions.update { it.copy(notifyErrands = v) } }
                }
                SectionTitle("화면")
                Group {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("밝기", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        val names = mapOf(ThemeMode.SYSTEM to "자동", ThemeMode.LIGHT to "밝게", ThemeMode.DARK to "어둡게")
                        Choices(names.values.toList(), names.getValue(s.theme), { name -> actions.update { it.copy(theme = names.entries.first { e -> e.value == name }.key) } })
                    }
                }
                SectionTitle("정보")
                Group {
                    if (now.house.old.isNotEmpty()) { Item("1.0에서 적은 기록", "기분과 호흡, 그날의 말", value = "${now.house.old.size}일") { go.old() }; Line() }
                    Item("기록 모두 지우기", "맡은 알림, 휴대폰 본 시간, 챙길 것") { clearing = true }
                    Line()
                    Column(Modifier.padding(16.dp)) {
                        Text("버전 ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                        Text("기록은 이 휴대폰에만 저장되고, 이 앱은 인터넷을 쓰지 않아요.\n글꼴: Pretendard (SIL Open Font License 1.1)", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
                    }
                }
            }
        }
    }
    if (clearing) Confirm("기록을 모두 지울까요?", "맡은 알림 ${now.house.held.size}건과 휴대폰 본 시간, 내려놓기, 챙길 것" + (if (now.house.old.isEmpty()) "" else ", 1.0에서 적은 기록") + "이 사라지고 되돌릴 수 없어요. 회사 시간과 고른 앱은 그대로예요.", "모두 지우기", actions::clearAll, { clearing = false })
}
