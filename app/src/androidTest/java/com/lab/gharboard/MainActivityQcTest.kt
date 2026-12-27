package com.lab.gharboard

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.lab.gharboard.service.LanListenerService
import com.lab.gharboard.ui.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Exercises the real activity, root insets, setup, and PIN gate on a fresh emulator. */
class MainActivityQcTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun setupAndPinLockedParentCorner() {
        val app = compose.activity.application as GharBoardApp
        val original = app.kidsRepo.state.value
        val originalRole = app.prefs.role
        val originalLanguage = UiCopy.language
        try {
            compose.runOnIdle { UiCopy.changeLanguage("gu") }
            compose.onNodeWithText(ui(R.string.ui_set_up_this_device_000)).assertIsDisplayed()
            compose.onNodeWithTag("global-language-toggle").performScrollTo().performClick()
            compose.onNodeWithText("Set up this device").assertIsDisplayed()
            compose.runOnIdle { assertEquals("en", app.prefs.language) }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Set up this device").assertIsDisplayed()
            captureLauncherIcon()
            capture("16-role-selection")
            compose.onNodeWithText(ui(R.string.ui_children_s_device_001)).performClick()
            capture("17-kids-setup")
            compose.onNodeWithText(ui(R.string.ui_profile_053) + "1" + ui(R.string.ui_name_054)).performScrollTo().performTextInput("આરવ")
            compose.onNodeWithText(ui(R.string.ui_profile_053) + "2" + ui(R.string.ui_name_054)).performScrollTo().performTextInput("દિયા")
            compose.onNodeWithTag("global-language-toggle").performScrollTo().performClick()
            compose.onNodeWithText("આરવ").assertExists()
            compose.onNodeWithText(ui(R.string.ui_create_a_4_digit_pin_057)).performScrollTo().performTextInput("1234")
            compose.onNodeWithText(ui(R.string.ui_confirm_pin_058)).performScrollTo().performTextInput("1234")
            compose.onNodeWithText(ui(R.string.ui_complete_setup_060)).performScrollTo().performClick()
            compose.onNodeWithText(ui(R.string.ui_select_a_profile_034)).assertIsDisplayed()
            compose.onNodeWithTag("global-language-toggle").performClick()
            compose.onNodeWithText(ui(R.string.ui_parent_access_016)).performClick()
            compose.onNodeWithText(ui(R.string.ui_enter_your_4_digit_pin_018)).assertIsDisplayed()
            capture("18-parent-pin")
            for (digit in listOf("1", "2", "3", "4")) compose.onNodeWithText(digit).performClick()
            compose.onNodeWithText(ui(R.string.ui_parent_dashboard_121)).assertIsDisplayed()
            compose.runOnIdle { assertEquals(2, app.kidsRepo.state.value.kids.size) }
            capture("19-real-parent-home")
        } finally {
            UiCopy.changeLanguage(originalLanguage)
            app.stopService(Intent(app, LanListenerService::class.java))
            app.kidsRepo.update { original }
            app.prefs.role = originalRole
        }
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = InstrumentationRegistry.getArguments().getString("screenshots", "qc")
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), folder).apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun captureLauncherIcon() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val folder = InstrumentationRegistry.getArguments().getString("screenshots", "qc")
        val directory = File(context.getExternalFilesDir(null), folder).apply { mkdirs() }
        val bitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        val icon = context.packageManager.getApplicationIcon(context.packageName)
        icon.setBounds(0, 0, bitmap.width, bitmap.height)
        icon.draw(Canvas(bitmap))
        File(directory, "20-launcher-icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
