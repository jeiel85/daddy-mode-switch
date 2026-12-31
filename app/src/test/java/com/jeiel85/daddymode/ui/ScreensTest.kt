package com.jeiel85.daddymode.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel85.daddymode.data.House
import com.jeiel85.daddymode.data.Resting
import com.jeiel85.daddymode.data.Settings
import com.jeiel85.daddymode.domain.Override
import com.jeiel85.daddymode.ui.screens.AccessScreen
import com.jeiel85.daddymode.ui.screens.AppsScreen
import com.jeiel85.daddymode.ui.screens.ErrandScreen
import com.jeiel85.daddymode.ui.screens.EveningScreen
import com.jeiel85.daddymode.ui.screens.FamilyScreen
import com.jeiel85.daddymode.ui.screens.HeldScreen
import com.jeiel85.daddymode.ui.screens.HoursScreen
import com.jeiel85.daddymode.ui.screens.MoreScreen
import com.jeiel85.daddymode.ui.screens.Navigator
import com.jeiel85.daddymode.ui.screens.NowScreen
import com.jeiel85.daddymode.ui.screens.OffChoices
import com.jeiel85.daddymode.ui.screens.OldScreen
import com.jeiel85.daddymode.ui.screens.SetupScreen
import com.jeiel85.daddymode.ui.screens.Tab
import com.jeiel85.daddymode.ui.screens.Tabs
import com.jeiel85.daddymode.ui.screens.WordsScreen
import com.jeiel85.daddymode.viewmodel.Now
import com.jeiel85.daddymode.ui.theme.LocalInk
import com.jeiel85.daddymode.ui.theme.ModeTheme
import com.jeiel85.daddymode.viewmodel.ModeActions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.lang.reflect.Proxy

/** 화면마다 그림을 남긴다. 그리다 죽거나 끝나지 않는 화면을 잡고, 사람이 그림을 보고 모양을 확인한다. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class ScreensTest(private val shot: Shot) {
    @get:Rule val rule = createComposeRule()

    class Shot(val name: String, val device: String = PHONE, val dark: Boolean = false, val font: Float = 1f, val tab: Tab? = null, val content: @Composable () -> Unit) {
        override fun toString() = name
    }

    @Test
    fun draw() {
        RuntimeEnvironment.setQualifiers(shot.device)
        RuntimeEnvironment.setFontScale(shot.font)
        rule.setContent {
            ModeTheme(shot.dark) {
                CompositionLocalProvider(LocalContentColor provides LocalInk.current.ink) {
                    Column(Modifier.fillMaxSize().background(LocalInk.current.paper)) {
                        Box(Modifier.weight(1f)) {
                            shot.content()
                        }
                        shot.tab?.let { Tabs(it, 8) {} }
                    }
                }
            }
        }
        rule.onRoot().captureRoboImage("build/screens/${shot.name}.png")
    }

    companion object {
        private const val PHONE = "ko-rKR-w392dp-h780dp-port-notnight-420dpi"
        private const val TALL = "ko-rKR-w392dp-h1500dp-port-notnight-420dpi"
        private const val SMALL = "ko-rKR-w340dp-h680dp-port-notnight-320dpi"
        private const val TABLET = "ko-rKR-w900dp-h1280dp-port-notnight-240dpi"

        private val go = Navigator(null)
        private val actions = Proxy.newProxyInstance(ModeActions::class.java.classLoader, arrayOf(ModeActions::class.java)) { self, method, args ->
            if (method.name == "equals") self === args[0] else if (method.name == "hashCode") 0 else null
        } as ModeActions
        private val t = Samples::t
        private fun at(clock: String, date: String = Samples.TODAY, house: House = Samples.house, settings: Settings = Samples.settings) = Now(house, settings, t(date, clock))
        private val evening = at("19:45")
        private val work = at("14:00")
        private val fresh = at("19:45", house = House(), settings = Settings(ready = true))

        private fun now(n: Now = evening, listening: Boolean = true) = @Composable { NowScreen(n, listening, actions, go) }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots() = listOf(
            Shot("01-now-on", TALL, tab = Tab.NOW, content = now()),
            Shot("02-now-on-dark", dark = true, tab = Tab.NOW, content = now()),
            Shot("03-now-work", tab = Tab.NOW, content = now(work)),
            Shot("04-now-work-dark", dark = true, tab = Tab.NOW, content = now(work)),
            Shot("05-now-big-font", SMALL, font = 1.6f, tab = Tab.NOW, content = now()),
            Shot("06-now-tablet", TABLET, tab = Tab.NOW, content = now()),
            Shot("07-now-fresh-off", tab = Tab.NOW, content = now(fresh, false)),
            Shot("08-now-overtime", tab = Tab.NOW, content = now(at("19:45", settings = Samples.settings.copy(override = Override(false, t(Samples.TODAY, "21:45")))))),
            Shot("09-now-resting", tab = Tab.NOW, content = now(at("19:45", settings = Samples.settings.copy(resting = Resting(t(Samples.TODAY, "19:30"), t(Samples.TODAY, "20:30"), 1))))),
            Shot("10-setup-hours") { SetupScreen(fresh, Samples.apps, false, actions) },
            Shot("11-setup-apps") { SetupScreen(fresh, Samples.apps, false, actions, 1) },
            Shot("12-setup-access") { SetupScreen(fresh, Samples.apps, false, actions, 2) },
            Shot("13-setup-big-font", SMALL, font = 1.6f) { SetupScreen(fresh, Samples.apps, false, actions) },
            Shot("20-held", TALL, tab = Tab.HELD) { HeldScreen(evening, true, actions, go) },
            Shot("21-held-dark", dark = true, tab = Tab.HELD) { HeldScreen(evening, true, actions, go) },
            Shot("22-held-empty", tab = Tab.HELD) { HeldScreen(fresh, true, actions, go) },
            Shot("23-held-big-font", SMALL, font = 1.6f, tab = Tab.HELD) { HeldScreen(evening, true, actions, go) },
            Shot("30-evening", tab = Tab.EVENING) { EveningScreen(evening, true, go) },
            Shot("31-evening-dark", dark = true, tab = Tab.EVENING) { EveningScreen(evening, true, go) },
            Shot("32-evening-big-font", SMALL, font = 1.6f, tab = Tab.EVENING) { EveningScreen(evening, true, go) },
            Shot("33-evening-empty", tab = Tab.EVENING) { EveningScreen(fresh, false, go) },
            Shot("34-evening-first-day", tab = Tab.EVENING) { EveningScreen(at("19:45", house = House(), settings = Settings(ready = true, since = Samples.TODAY)), true, go) },
            Shot("40-more", TALL, tab = Tab.MORE) { MoreScreen(evening, true, actions, go) },
            Shot("41-more-big-font", SMALL, font = 1.6f, tab = Tab.MORE) { MoreScreen(fresh, false, actions, go) },
            Shot("50-hours") { HoursScreen(evening, actions, go) },
            Shot("51-apps") { AppsScreen(evening, Samples.apps, actions, go) },
            Shot("52-words", TALL) { WordsScreen(evening, actions, go) },
            Shot("53-family") { FamilyScreen(evening, actions, go) },
            Shot("54-access-on", dark = true) { AccessScreen(true, actions, go) },
            Shot("55-errand") { ErrandScreen(evening, actions, go, 3) },
            Shot("56-old") { OldScreen(evening, go) },
            Shot("57-off-choices") { OffChoices(evening) {} },
        ).map { arrayOf<Any>(it) }
    }
}
