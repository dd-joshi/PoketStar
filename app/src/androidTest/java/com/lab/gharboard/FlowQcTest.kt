package com.lab.gharboard

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.lab.gharboard.core.*
import com.lab.gharboard.ui.*
import com.lab.gharboard.ui.kids.KidHome
import com.lab.gharboard.ui.kids.KidPicker
import com.lab.gharboard.ui.parent.ParentCorner
import com.lab.gharboard.ui.parent.ProfileDayScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Uses fixture data only. Run on an emulator, never on a household's phone. */
class FlowQcTest {
    @get:Rule val compose = createComposeRule()

    @Test fun childAndParentFlow() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as GharBoardApp
        val original = app.kidsRepo.state.value
        val originalLanguage = UiCopy.language
        UiCopy.changeLanguage("gu")
        var screen by mutableStateOf("picker")
        var largeText by mutableStateOf(false)
        val today = Dates.today()
        val kid = Kid("qc-kid", "આરવ", "🐯")
        val state = FamilyState(
            kids = listOf(kid, Kid("qc-kid2", "દિયા", "🐼", 1)),
            tasks = listOf(
                Task("qc-task", kid.id, "મારું હોમવર્ક પૂરું કરું", "📚", 5, createdAt = 1),
                Task("qc-task2", kid.id, "સૂતા પહેલાં વાર્તા વાંચું", "📖", 7, createdAt = 1),
                Task("qc-task3", kid.id, "મારા રમકડાં ગોઠવું", "🧸", 3, createdAt = 1)
            ),
            perks = listOf(Perk("qc-perk", "પરિવાર સાથે ફિલ્મ અને પોપકોર્ન", "🍿", 50),
                Perk("qc-perk2", "મારી પસંદગીનું ખાસ આઉટિંગ", "🎡", 150)),
            ledger = listOf(LedgerEntry("qc-ledger", kid.id, today, 1, 100, "બચત", LedgerKind.BONUS)),
            settings = Settings(lastInterestWeek = Dates.addDays(Dates.weekStart(today), -1))
        ).let { Engine.ensureDay(it, today) }
        try {
            app.kidsRepo.update { state }
            compose.setContent {
                val density = LocalDensity.current
                val currentState by app.kidsRepo.state.collectAsState()
                CompositionLocalProvider(LocalDensity provides Density(density.density, if (largeText) 1.5f else 1f)) {
                    GharTheme {
                        Surface(Modifier.fillMaxSize()) {
                            Box(Modifier.safeDrawingPadding()) {
                                when (screen) {
                                    "picker" -> KidPicker(state, { screen = "child" }, { screen = "parent" })
                                    "child" -> KidHome(app, kid) { screen = "picker" }
                                    "parent" -> ParentCorner(app) { screen = "picker" }
                                    "profile" -> ProfileDayScreen(currentState, kid.id, app.kidsRepo::apply, {}, {})
                                }
                            }
                        }
                    }
                }
            }
            capture("01-picker")
            compose.onNodeWithText(kid.name).performClick()
            capture("21-ready-to-tap")
            val task = compose.onNodeWithText("મારું હોમવર્ક પૂરું કરું")
            task.assertIsDisplayed().assertIsOff().performClick()
            task.assertIsOn()
            compose.runOnIdle {
                assertEquals(ItemStatus.REPORTED, app.kidsRepo.state.value.days[today]!!.items["qc-task"]!!.status)
                assertEquals(100, Engine.balance(app.kidsRepo.state.value, kid.id))
            }
            capture("02-child-reported")
            task.performClick().assertIsOff()
            compose.runOnIdle { assertEquals(ItemStatus.PENDING, app.kidsRepo.state.value.days[today]!!.items["qc-task"]!!.status) }
            task.performClick().assertIsOn()
            compose.onNodeWithTag("kids-chart-tab").performClick()
            capture("03-week-chart")
            compose.onNodeWithTag("kids-shop-tab").performClick()
            capture("04-prize-shop")
            compose.onAllNodesWithText(ui(R.string.ui_request_045))[0].performClick()
            compose.runOnIdle { assertEquals(50, Engine.available(app.kidsRepo.state.value, kid.id)) }
            capture("05-prize-hold")
            compose.onNodeWithTag("kids-savings-tab").performClick()
            capture("06-savings")
            compose.runOnIdle { screen = "parent" }
            capture("07-parent-home")
            compose.onNodeWithText(kid.name).performClick()
            capture("08-parent-review")
            compose.onNodeWithTag("save-review").performClick()
            compose.runOnIdle {
                assertEquals(ItemStatus.APPROVED, app.kidsRepo.state.value.days[today]!!.items["qc-task"]!!.status)
                assertEquals(105, Engine.balance(app.kidsRepo.state.value, kid.id))
            }
            capture("09-parent-approved")
            compose.onNodeWithText(ui(R.string.ui_approve_135) + "50" + ui(R.string.ui__136)).performClick()
            compose.runOnIdle {
                assertTrue(app.kidsRepo.state.value.redemptions.single().delivered)
                assertEquals(55, Engine.balance(app.kidsRepo.state.value, kid.id))
            }
            capture("10-prize-delivered")
            compose.onNodeWithTag("manage-tasks").performClick()
            capture("11-task-schedule")
            compose.runOnIdle { screen = "picker"; largeText = true }
            compose.onNodeWithText(kid.name).performClick()
            task.assertIsOn().assertIsNotEnabled()
            capture("12-large-text-today")
            compose.onNodeWithTag("kids-shop-tab").performClick()
            capture("13-large-text-shop")
            compose.onNodeWithTag("kids-chart-tab").performClick()
            capture("14-large-text-chart")
            compose.runOnIdle { screen = "profile" }
            capture("15-large-text-parent")
        } finally {
            UiCopy.changeLanguage(originalLanguage)
            app.kidsRepo.update { original }
        }
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val args = InstrumentationRegistry.getArguments()
        val folder = args.getString("screenshots", "qc")
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), folder).apply { mkdirs() }
        val screenshot = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        screenshot.recycle()
    }
}
