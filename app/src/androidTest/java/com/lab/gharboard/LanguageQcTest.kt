package com.lab.gharboard

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.lab.gharboard.core.*
import com.lab.gharboard.data.AppPrefs
import com.lab.gharboard.ui.*
import com.lab.gharboard.ui.kids.KidHome
import com.lab.gharboard.ui.kids.KidPicker
import com.lab.gharboard.ui.parent.ParentCorner
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Language fixtures only. Run on an emulator, never on a household phone. */
class LanguageQcTest {
    @get:Rule val compose = createComposeRule()

    @Test fun languageAppliesAcrossScreensWithoutChangingUserContentOrValues() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as GharBoardApp
        val original = app.kidsRepo.state.value
        val originalLanguage = UiCopy.language
        val today = Dates.today()
        val kid = Kid("language-kid", "આરવ", "🐯")
        val taskTitle = "મારું હોમવર્ક પૂરું કરું"
        val rewardTitle = "મારી પસંદગીનું સ્ટિકર"
        val fixture = Engine.ensureDay(FamilyState(kids = listOf(kid),
            tasks = listOf(Task("language-task", kid.id, taskTitle, "📚", 5, createdAt = 1)),
            perks = listOf(Perk("language-reward", rewardTitle, "⭐", 50)),
            ledger = listOf(LedgerEntry("language-savings", kid.id, today, 1, 100, "Saved points", LedgerKind.BONUS)),
            settings = Settings(lastInterestWeek = Dates.addDays(Dates.weekStart(today), -1))), today)
        var screen by mutableStateOf("picker")
        var largeText by mutableStateOf(false)
        try {
            app.kidsRepo.update { fixture }
            UiCopy.changeLanguage("gu")
            compose.setContent {
                val density = LocalDensity.current
                val state by app.kidsRepo.state.collectAsState()
                CompositionLocalProvider(LocalDensity provides Density(density.density, if (largeText) 1.5f else 1f)) {
                    GharTheme { InterfaceLanguage { Surface(Modifier.fillMaxSize()) { Box(Modifier.safeDrawingPadding()) {
                        when (screen) {
                            "picker" -> KidPicker(state, { screen = "child" }, { screen = "parent" })
                            "child" -> KidHome(app, kid) { screen = "picker" }
                            else -> ParentCorner(app) { screen = "picker" }
                        }
                    } } } }
                }
            }
            compose.onNodeWithTag("global-language-toggle").performClick()
            compose.onNodeWithText("Select a profile").assertIsDisplayed()
            compose.runOnIdle { assertEquals("en", AppPrefs(app).language) }
            compose.onNodeWithText(kid.name).performClick()
            compose.onNodeWithText(ui(R.string.ui_today_s_tasks_063)).assertIsDisplayed()
            compose.onNodeWithText(taskTitle).assertIsDisplayed().assertIsOff().performClick().assertIsOn()
            capture("31-child-en")
            compose.onNodeWithTag("kids-shop-tab").performClick()
            compose.onNodeWithText(rewardTitle).assertIsDisplayed()
            capture("32-store-en")
            val reported = compose.runOnIdle { app.kidsRepo.state.value }
            compose.runOnIdle { screen = "parent" }
            capture("33-parent-en")
            compose.onNodeWithTag("parent-settings").performClick()
            compose.onNodeWithText(ui(R.string.interface_language)).performScrollTo().performClick()
            compose.onNodeWithText("ભાષા").assertIsDisplayed()
            capture("34-settings-gu")
            compose.onNodeWithText(ui(R.string.ui_back_005)).performClick()
            compose.onNodeWithText(ui(R.string.ui_parent_dashboard_121)).assertIsDisplayed()
            capture("35-parent-gu")
            compose.runOnIdle {
                assertEquals(reported, app.kidsRepo.state.value)
                assertEquals(taskTitle, app.kidsRepo.state.value.tasks.single().title)
                assertEquals(5, app.kidsRepo.state.value.tasks.single().stars)
                assertEquals(rewardTitle, app.kidsRepo.state.value.perks.single().title)
                assertEquals(50, app.kidsRepo.state.value.perks.single().costStars)
                assertEquals(100, Engine.balance(app.kidsRepo.state.value, kid.id))
                screen = "picker"; largeText = true
            }
            compose.onNodeWithTag("global-language-toggle").performClick()
            compose.onNodeWithText(kid.name).performClick()
            capture("36-child-en-large-text")
            compose.onNodeWithText(ui(R.string.ui_back_005)).performClick()
            compose.onNodeWithTag("global-language-toggle").performClick()
            compose.onNodeWithText(kid.name).performClick()
            capture("37-child-gu-large-text")
            compose.onNodeWithText(taskTitle).assertIsDisplayed().assertIsOn()
        } finally {
            UiCopy.changeLanguage(originalLanguage)
            app.kidsRepo.update { original }
        }
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(700); compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = InstrumentationRegistry.getArguments().getString("screenshots", "qc")
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), folder).apply { mkdirs() }
        android.os.SystemClock.sleep(250)
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }
}
