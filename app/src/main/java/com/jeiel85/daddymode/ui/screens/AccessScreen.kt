package com.jeiel85.daddymode.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.provider.Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS
import android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
import android.provider.Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jeiel85.daddymode.notification.HomeListener
import com.jeiel85.daddymode.ui.components.Centered
import com.jeiel85.daddymode.ui.components.PrimaryButton
import com.jeiel85.daddymode.ui.components.SecondaryButton
import com.jeiel85.daddymode.ui.components.TopBar
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeActions

/** 알림 접근을 켜기 전에 무엇을 읽고 무엇을 남기는지 알린다. */
@Composable
fun AccessScreen(listening: Boolean, actions: ModeActions, go: Navigator) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopBar("알림 접근", go::back)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                Text(if (listening) "켜져 있어요" else "꺼져 있어요", Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.headlineSmall)
                AccessText()
                Column(Modifier.padding(16.dp)) {
                    if (listening) SecondaryButton("휴대폰의 알림 접근 설정", { openListenerSettings(context, actions) }, Modifier.fillMaxWidth())
                    else PrimaryButton("알림 접근 켜러 가기", { openListenerSettings(context, actions) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun AccessText() {
    val context = LocalContext.current
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Point("무엇을 하나요", "아빠모드가 켜져 있는 동안 회사 알림을 알림창에서 치우고 이 앱에 적어 둬요. 가족 시간에 휴대폰을 켠 횟수와 시간도 이 허락으로 세요.")
        Point("무엇을 남기나요", "맡은 알림의 앱, 제목, 글, 온 시각만 남기고 7일이 지나면 지워요. 맡지 않는 알림은 보고 바로 버려요.")
        Point("밖으로 나가나요", "이 앱에는 인터넷 권한이 없어요. 읽은 것은 이 휴대폰을 벗어나지 않아요.")
        Point("켜지지 않으면", "휴대폰이 '제한된 설정'이라고 하면, 앱 정보 화면 오른쪽 위 점 세 개에서 '제한된 설정 허용'을 누른 뒤 다시 켜면 돼요.")
        TextButton({ runCatching { context.startActivity(Intent(ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) } }) { Text("앱 정보 열기", style = MaterialTheme.typography.titleSmall) }
    }
}

@Composable
private fun Point(title: String, body: String) = Column {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(body, style = MaterialTheme.typography.bodyMedium, color = LocalInk.current.soft)
}

fun openListenerSettings(context: Context, actions: ModeActions) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val detail = Intent(ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, HomeListener.component(context).flattenToString())
        if (runCatching { context.startActivity(detail) }.isSuccess) return
    }
    runCatching { context.startActivity(Intent(ACTION_NOTIFICATION_LISTENER_SETTINGS)) }.onFailure { actions.notify("설정을 열지 못했어요") }
}
