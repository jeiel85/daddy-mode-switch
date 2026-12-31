package com.jeiel85.daddymode.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.InstalledApp
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.HouseArt
import com.jeiel85.daddymode.ui.components.PrimaryButton
import com.jeiel85.daddymode.ui.components.TopBar
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeActions
import com.jeiel85.daddymode.viewmodel.Now

/** 처음 한 번. 회사 시간, 회사 앱, 알림 접근 차례로 정한다. 정한 것은 그때그때 저장된다. */
@Composable
fun SetupScreen(now: Now, installed: List<InstalledApp>?, listening: Boolean, actions: ModeActions, first: Int = 0) {
    var step by rememberSaveable { mutableIntStateOf(first) }
    BackHandler(step > 0) { step-- }
    fun finish() = actions.update { it.copy(ready = true) }
    // 설정에서 알림 접근을 켜고 돌아오면 바로 시작한다.
    LaunchedEffect(listening, step) { if (step == 2 && listening) finish() }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        TopBar("${step + 1} / 3", if (step > 0) ({ step-- }) else null)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                when (step) {
                    0 -> {
                        HouseArt(true, Modifier.padding(horizontal = 20.dp).width(150.dp))
                        Lead("퇴근하면 회사 알림을 맡아 둘게요", "회사 시간을 알려 주세요. 이 시간이 끝나면 아빠모드가 켜지고, 그사이 온 회사 알림은 다음 출근 때 한꺼번에 돌려드려요.")
                        HoursForm(now.settings.hours, actions)
                    }
                    1 -> {
                        Lead("회사 앱을 골라 주세요", "이 앱들의 알림을 맡아요. 카톡처럼 식구와도 쓰는 앱은 고르지 말고, 나중에 '더보기'에서 회사 방 이름만 맡기면 돼요.")
                        AppsForm(now.settings.rules.workApps, installed, actions)
                    }
                    else -> {
                        Lead("알림 접근을 켜 주세요", "알림을 치워 두려면 휴대폰의 허락이 필요해요.")
                        AccessText()
                    }
                }
            }
        }
        Centered {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step < 2) PrimaryButton("다음", { step++ }, Modifier.fillMaxWidth())
                else {
                    val context = LocalContext.current
                    PrimaryButton("알림 접근 켜러 가기", { openListenerSettings(context, actions) }, Modifier.fillMaxWidth())
                    TextButton({ finish() }, Modifier.fillMaxWidth()) { Text("나중에 켤게요", style = MaterialTheme.typography.titleSmall) }
                }
            }
        }
    }
}

@Composable
private fun Lead(title: String, body: String) = Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    Text(body, style = MaterialTheme.typography.bodyMedium, color = LocalInk.current.soft)
}
