package com.jeiel85.daddymode.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jeiel85.daddymode.ui.components.AppIcons
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.viewmodel.ModeViewModel
import kotlinx.coroutines.flow.collectLatest

/** [listening]은 휴대폰 설정에서 알림 접근이 켜져 있는지. 앱으로 돌아올 때마다 다시 본다. */
@Composable
fun AppScreen(vm: ModeViewModel, listening: Boolean) {
    val loaded by vm.now.collectAsStateWithLifecycle()
    val now = loaded ?: return
    val installed by vm.installed.collectAsStateWithLifecycle()
    val request by vm.request.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val go = remember(nav) { Navigator(nav) }
    val snackbar = remember { SnackbarHostState() }
    val ready = now.settings.ready

    LaunchedEffect(Unit) {
        // 이어서 바꿀 때 앞 알림이 끝나기를 기다리지 않고 바로 새 것으로 바꾼다.
        vm.messages.collectLatest { m ->
            val result = snackbar.showSnackbar(m.text, if (m.undo == null) null else "되돌리기", duration = if (m.undo == null) SnackbarDuration.Short else SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) m.undo?.invoke()
        }
    }
    AskNotifications(ready && listening)

    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    LaunchedEffect(request, ready, route) {
        val asked = request
        if (asked == null || !ready || route == null) return@LaunchedEffect
        vm.request.value = null
        go.tab(asked)
    }
    if (!ready) {
        SetupScreen(now, installed, listening, vm)
        return
    }
    val tab = Tab.entries.firstOrNull { it.route == route }
    Scaffold(
        containerColor = LocalInk.current.paper,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = if (tab == null) 84.dp else 0.dp)) },
        bottomBar = { if (tab != null) Tabs(tab, now.waiting.size, go::tab) },
    ) { padding ->
        NavHost(
            nav, Tab.NOW.route, Modifier.padding(padding).fillMaxSize(),
            enterTransition = { if (targetState.destination.route in TAB_ROUTES) EnterTransition.None else fadeIn() },
            exitTransition = { if (targetState.destination.route in TAB_ROUTES) ExitTransition.None else fadeOut() },
        ) {
            composable(Tab.NOW.route) { NowScreen(now, listening, vm, go) }
            composable(Tab.HELD.route) { HeldScreen(now, listening, vm, go) }
            composable(Tab.EVENING.route) { EveningScreen(now, listening, go) }
            composable(Tab.MORE.route) { MoreScreen(now, listening, vm, go) }
            composable("hours") { HoursScreen(now, vm, go) }
            composable("apps") { AppsScreen(now, installed, vm, go) }
            composable("words") { WordsScreen(now, vm, go) }
            composable("access") { AccessScreen(listening, vm, go) }
            composable("family") { FamilyScreen(now, vm, go) }
            composable("errand?id={id}", listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L })) { ErrandScreen(now, vm, go, it.arguments?.getLong("id") ?: 0) }
            composable("old") { OldScreen(now, go) }
        }
    }
}

private val TAB_ROUTES = Tab.entries.map { it.route }

@Composable
fun Tabs(selected: Tab, waiting: Int, onSelect: (Tab) -> Unit) {
    val ink = LocalInk.current
    Column {
        HorizontalDivider(color = ink.line)
        NavigationBar(containerColor = ink.paper, tonalElevation = 0.dp) {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    tab == selected, { onSelect(tab) },
                    icon = { Icon(when (tab) { Tab.NOW -> AppIcons.House; Tab.HELD -> AppIcons.Tray; Tab.EVENING -> AppIcons.Moon; Tab.MORE -> AppIcons.More }, null) },
                    label = { Text(if (tab == Tab.HELD && waiting > 0) "${tab.label} $waiting" else tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ink.ink, selectedTextColor = ink.ink, indicatorColor = ink.fill, unselectedIconColor = ink.soft, unselectedTextColor = ink.soft,
                    ),
                )
            }
        }
    }
}

/** 알림을 맡기 시작한 뒤에 한 번만 묻는다. 켜자마자 묻지 않는다. */
@Composable
private fun AskNotifications(needed: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(needed) {
        // 이미 허용했거나 두 번 거절한 기기에서는 시스템이 창을 띄우지 않고 바로 답한다.
        if (needed && !asked) { asked = true; ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }
}
