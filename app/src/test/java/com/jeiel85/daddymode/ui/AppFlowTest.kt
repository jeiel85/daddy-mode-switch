package com.jeiel85.daddymode.ui

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.daddymode.MainActivity
import com.jeiel85.daddymode.ModeApp
import com.jeiel85.daddymode.data.Held
import com.jeiel85.daddymode.data.Reason
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Days
import com.jeiel85.daddymode.domain.WorkHours
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 진짜 앱을 띄워 사람이 하는 순서대로 누르고, 저장된 것으로 확인한다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-rKR-w392dp-h820dp-port-notnight-420dpi")
class AppFlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app: ModeApp = ApplicationProvider.getApplicationContext()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val today = Days.today()

    private fun house() = runBlocking { app.repository.snapshot() }
    private fun settings() = app.settings.settings.value
    private fun shown() = rule.onAllNodes(isRoot()).fetchSemanticsNodes().flatMap { root -> generateSequence(listOf(root)) { level -> level.flatMap { it.children }.takeIf { it.isNotEmpty() } }.flatten() }
        .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.joinToString(" | ")
    private fun wait(what: String, check: () -> Boolean) = try {
        // 화면의 일은 메인 루퍼에서 이어지므로, 저장된 것만 들여다볼 때도 루퍼를 돌려 준다.
        rule.waitUntil(10_000) { rule.waitForIdle(); check() }
    } catch (e: ComposeTimeoutException) {
        throw AssertionError("$what 기다리다 멈춤. 화면: ${shown()}", e)
    }
    private fun waitFor(text: String) = wait("'$text'") { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun tap(text: String) = rule.onAllNodesWithText(text).onLast().performClick()
    private fun scrollTap(text: String) = rule.onAllNodesWithText(text).onFirst().performScrollTo().performClick()
    private fun tapIcon(name: String) { wait("$name 단추") { rule.onAllNodesWithContentDescription(name).fetchSemanticsNodes().isNotEmpty() }; rule.onAllNodesWithContentDescription(name).onFirst().performClick() }
    private fun type(label: String, text: String) = rule.onAllNodes(hasSetTextAction() and hasText(label, substring = true)).onFirst().performScrollTo().performTextInput(text)

    @Before
    fun empty() {
        // 앞 시험의 앱을 붙든 채로 남은 것을 비운다.
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply { isAccessible = true }.set(null, null)
        runBlocking { app.repository.clearAll() }
        app.settings.update { Settings() }
    }

    @After fun close() { scenario?.close() }

    private fun open(action: String = Intent.ACTION_MAIN) { scenario = ActivityScenario.launch(Intent(app, MainActivity::class.java).setAction(action)) }

    /** 쉬는 날만 있는 사람. 시험이 언제 돌아도 아빠모드가 켜져 있다. */
    private fun alwaysHome() = app.settings.update { Settings(ready = true, hours = WorkHours(emptySet())) }

    @Test
    fun setUpInThreeSteps() {
        open()
        waitFor("퇴근하면 회사 알림을 맡아 둘게요")
        scrollTap("토")
        wait("토요일이 더해지기를") { 6 in settings().hours.days }
        tap("다음")
        waitFor("회사 앱을 골라 주세요")
        tap("다음")
        waitFor("알림 접근을 켜 주세요")
        tap("나중에 켤게요")
        waitFor("알림 접근이 꺼져 있어요")
        assertTrue(settings().ready)
    }

    @Test
    fun workALittleLaterThenComeBack() {
        alwaysHome()
        open()
        waitFor("아빠모드 켜짐")
        tap("일하는 중이에요")
        waitFor("언제까지 꺼 둘까요?")
        tap("1시간 뒤")
        wait("꺼지기를") { settings().override?.on == false }
        waitFor("회사 시간대로 돌아가기")
        tap("회사 시간대로 돌아가기")
        wait("다시 켜지기를") { settings().override == null }
        waitFor("아빠모드 켜짐")
    }

    @Test
    fun putThePhoneDownAndStop() {
        alwaysHome()
        open()
        waitFor("휴대폰 내려놓기")
        scrollTap("30분")
        waitFor("남았어요")
        assertTrue(app.holding())
        scrollTap("그만하기")
        wait("그만두기를") { settings().resting == null }
    }

    @Test
    fun writeCheckChangeAndDeleteAnErrand() {
        alwaysHome()
        open()
        waitFor("퇴근길에 챙길 것")
        type("살 것이나 할 일", "우유")
        tapIcon("챙길 것 더하기")
        wait("적히기를") { house().errands.map { it.text } == listOf("우유") }
        waitFor("우유")
        scrollTap("우유")
        wait("표시되기를") { house().errands.single().doneOn == today }
        tapIcon("우유 고치기")
        waitFor("되풀이할 요일")
        scrollTap("월")
        waitFor("월요일마다 다시 나와요")
        tap("저장")
        wait("요일이 남기를") { house().errands.single().days == 2 }
    }

    @Test
    fun readDeleteAndUndoWhatWasHeld() {
        alwaysHome()
        val now = System.currentTimeMillis()
        runBlocking { listOf("첫째", "둘째").forEachIndexed { i, s -> app.repository.put(Held(app = "work", title = s, text = "글", at = now - i * 1000, reason = Reason.WORK)) } }
        open(MainActivity.ACTION_HELD)
        waitFor("아직 안 본 알림 2건")
        tapIcon("첫째 알림 지우기")
        wait("지워지기를") { house().held.size == 1 }
        waitFor("되돌리기")
        tap("되돌리기")
        wait("돌아오기를") { house().held.size == 2 }
        tap("다 봤어요")
        wait("모두 본 것이 되기를") { house().held.all { it.seen } }
        tapIcon("모두 지우기")
        waitFor("맡아 둔 알림을 모두 지울까요?")
        tap("모두 지우기")
        wait("비기를") { house().held.isEmpty() }
        waitFor("맡아 둔 알림이 없어요")
    }

    @Test
    fun wordsAreKept() {
        alwaysHome()
        open()
        waitFor("아빠모드 켜짐")
        tap("더보기")
        waitFor("맡길 말과 통과시킬 말")
        tap("맡길 말과 통과시킬 말")
        waitFor("맡길 방이나 사람 이름")
        type("더하기", "영업1팀, 총무")
        tapIcon("맡길 방이나 사람 이름 더하기")
        wait("두 말이 남기를") { settings().rules.holdWords == listOf("영업1팀", "총무") }
        tapIcon("총무 빼기")
        wait("빠지기를") { settings().rules.holdWords == listOf("영업1팀") }
        scrollTap("+ 긴급")
        wait("추천이 들어가기를") { settings().rules.passWords == listOf("긴급") }
        assertEquals(emptySet<Int>(), settings().hours.days)
    }
}
