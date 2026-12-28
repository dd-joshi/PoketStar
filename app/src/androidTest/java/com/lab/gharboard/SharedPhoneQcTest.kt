package com.lab.gharboard

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import com.lab.gharboard.core.*
import com.lab.gharboard.data.*
import com.lab.gharboard.sync.*
import com.lab.gharboard.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/** Run only on an emulator: these tests use isolated family fixtures. */
class SharedPhoneQcTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val kid = Kid("shared-kid", "આરવ", "🐯")
    private fun fixture(pin: String = "2468") = Engine.ensureDay(FamilyState(
        kids = listOf(kid), tasks = listOf(Task("shared-task", kid.id, "Read", stars = 5, createdAt = 1)),
        perks = listOf(Perk("shared-reward", "Stickers", costStars = 50)),
        ledger = listOf(LedgerEntry("shared-funds", kid.id, Dates.today(), 1, 100, "Savings", LedgerKind.BONUS)),
        settings = Settings(pinHash = Pins.hash(pin, "shared-salt"), pinSalt = "shared-salt", lastInterestWeek = Dates.addDays(Dates.weekStart(Dates.today()), -1)),
    ), Dates.today())

    @Test fun bothPhonesSharePickerLanguageAndPinProtectedParentScreens() {
        val app = compose.activity.application as GharBoardApp
        val originalKids = app.kidsRepo.state.value
        val originalParent = app.parentRepo.mirror.value
        val originalRole = app.prefs.role
        val originalLanguage = UiCopy.language
        try {
            compose.runOnIdle {
                app.kidsRepo.update { fixture() }; app.prefs.role = "KIDS"; UiCopy.changeLanguage("gu")
            }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText(ui(R.string.ui_select_a_profile_034)).assertIsDisplayed()
            compose.onNodeWithTag("global-language-toggle").performClick()
            compose.onNodeWithText("Select a profile").assertIsDisplayed()
            capture("41-primary-picker-en")
            compose.onNodeWithText(ui(R.string.ui_parent_access_016)).performClick()
            capture("42-primary-pin")
            enterPin("0000")
            compose.onNodeWithText(ui(R.string.ui_incorrect_pin_please_try_again_019)).assertIsDisplayed()
            enterPin("2468")
            compose.onNodeWithText(ui(R.string.ui_parent_dashboard_121)).assertIsDisplayed()
            capture("43-primary-dashboard")
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            compose.onNodeWithText(ui(R.string.ui_select_a_profile_034)).assertIsDisplayed()

            compose.runOnIdle {
                app.kidsRepo.update { fixture("1357") }
                app.parentRepo.update { ParentMirror(state = fixture()) }
                app.prefs.role = "PARENT"
            }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Select a profile").assertIsDisplayed()
            capture("44-linked-picker-en")
            compose.onNodeWithText(kid.name).performClick()
            compose.onNodeWithText("Read").assertIsOff().performClick().assertIsOn()
            compose.onNodeWithTag("kids-shop-tab").performClick()
            compose.onNodeWithText(ui(R.string.ui_request_045)).performClick()
            compose.runOnIdle { assertEquals(50, Engine.holds(app.parentRepo.projected.value!!, kid.id)) }
            compose.onNodeWithText(ui(R.string.ui_cancel_048)).performClick()
            compose.runOnIdle {
                assertEquals(ItemStatus.REPORTED, app.parentRepo.projected.value!!.days[Dates.today()]!!.items["shared-task"]!!.status)
                assertEquals(0, Engine.holds(app.parentRepo.projected.value!!, kid.id))
                assertTrue(app.kidsRepo.state.value.days[Dates.today()]!!.items.isEmpty())
                assertTrue(app.kidsRepo.state.value.redemptions.isEmpty())
                assertEquals(3, app.parentRepo.mirror.value.outbox.size)
            }
            compose.onNodeWithText(ui(R.string.ui_back_005)).performClick()
            compose.onNodeWithTag("global-language-toggle").performClick()
            compose.onNodeWithText(ui(R.string.ui_select_a_profile_034)).assertIsDisplayed()
            compose.onNodeWithText(ui(R.string.ui_parent_access_016)).performClick()
            capture("45-linked-pin-gu")
            enterPin("1357")
            compose.onNodeWithText(ui(R.string.ui_incorrect_pin_please_try_again_019)).assertIsDisplayed()
            enterPin("2468")
            compose.onNodeWithText(ui(R.string.ui_parent_dashboard_122)).assertIsDisplayed()
            capture("46-linked-dashboard-gu")
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            compose.onNodeWithText(ui(R.string.ui_select_a_profile_034)).assertIsDisplayed()
        } finally {
            UiCopy.changeLanguage(originalLanguage)
            app.kidsRepo.update { originalKids }; app.parentRepo.update { originalParent }; app.prefs.role = originalRole
        }
    }

    @Test fun linkedPhoneActionsSurviveResponseLossAndCancelTheSameRewardRequest() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.cacheDir, "shared-phone-qc-${System.nanoTime()}").apply { mkdirs() }
        val isolated = object : ContextWrapper(context) { override fun getFilesDir() = dir }
        val master = KidsRepo(isolated)
        master.update { fixture().copy(settings = fixture().settings.copy(pairCode = "123456")) }
        val calls = AtomicInteger()
        var loseResponse = false
        val server = SyncServer { payload ->
            val response = SyncHost.handle(master, payload)
            if (loseResponse && calls.incrementAndGet() == 1) error("Lost response after commit")
            response
        }
        val port = server.start()
        try {
            val paired = SyncClient.pair("127.0.0.1", port, "123456", "shared-parent", "Linked phone")
            assertTrue(paired.ok)
            val parent = ParentRepo(isolated)
            parent.update { ParentMirror(state = paired.state, token = paired.token) }
            parent.enqueue(Engine.newAction("SET_CHILD_ITEM").copy(date = Dates.today(), kidId = kid.id, itemId = "shared-task", flag = true))
            parent.enqueue(Engine.newAction("REQUEST_PERK").copy(kidId = kid.id, itemId = "shared-reward"))
            val restarted = ParentRepo(isolated)
            val actions = restarted.mirror.value.outbox
            val projectedRequestId = restarted.projected.value!!.redemptions.single().id
            loseResponse = true
            assertFalse(SyncClient.sync("127.0.0.1", port, paired.token, "shared-parent", "Linked phone", actions).ok)
            assertEquals(projectedRequestId, master.state.value.redemptions.single().id)
            master.apply(Engine.newAction("APPROVE_ITEM").copy(date = Dates.today(), kidId = kid.id, itemId = "shared-task"))
            val retry = SyncClient.sync("127.0.0.1", port, paired.token, "shared-parent", "Linked phone", actions)
            assertTrue(retry.ok)
            assertTrue(restarted.onSyncOk(retry.state!!, actions.map { it.actionId }.toSet()))
            assertEquals(105, Engine.balance(restarted.projected.value!!, kid.id))
            assertEquals(1, master.state.value.redemptions.size)
            restarted.enqueue(Engine.newAction("CANCEL_REDEMPTION").copy(itemId = projectedRequestId))
            val cancelled = SyncClient.sync("127.0.0.1", port, paired.token, "shared-parent", "Linked phone", restarted.mirror.value.outbox)
            assertTrue(cancelled.ok)
            assertEquals(0, Engine.holds(cancelled.state!!, kid.id))
            assertEquals(105, Engine.balance(KidsRepo(isolated).state.value, kid.id))
        } finally { server.stop(); dir.deleteRecursively() }
    }

    private fun enterPin(pin: String) { pin.forEach { compose.onNodeWithText(it.toString()).performClick() } }
    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(700); compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = InstrumentationRegistry.getArguments().getString("screenshots", "qc")
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), folder).apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
