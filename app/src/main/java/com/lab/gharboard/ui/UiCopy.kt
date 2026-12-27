package com.lab.gharboard.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.lab.gharboard.R
import com.lab.gharboard.data.AppPrefs
import com.lab.gharboard.service.LanListenerService
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Device-wide interface preference. Stored task/reward text is never translated. */
@android.annotation.SuppressLint("StaticFieldLeak") // Cached contexts are derived from the application only.
object UiCopy {
    private lateinit var application: Context
    private lateinit var preferences: AppPrefs
    private val contexts = mutableMapOf<String, Context>()
    var language by mutableStateOf("gu")
        private set

    fun initialize(context: Context, prefs: AppPrefs) {
        application = context.applicationContext
        preferences = prefs
        contexts.clear()
        language = prefs.language
    }

    fun changeLanguage(value: String) {
        require(value == "gu" || value == "en")
        preferences.language = value
        language = value
        LanListenerService.refreshLanguage(application)
    }

    fun toggle() = changeLanguage(if (language == "gu") "en" else "gu")

    @Synchronized
    private fun resources(locale: String) = contexts.getOrPut(locale) {
        application.createConfigurationContext(Configuration(application.resources.configuration).apply { setLocale(Locale.forLanguageTag(locale)) })
    }.resources

    fun text(id: Int, vararg args: Any): String = resources(language).getString(id, *args)

    /** Refresh transient system messages created before a language change. */
    fun message(value: String): String {
        val other = resources(if (language == "gu") "en" else "gu")
        val target = resources(language)
        val pairs = uiResourceIds.map { other.getString(it) to target.getString(it) }.filter { '%' !in it.first }
        pairs.firstOrNull { it.first == value }?.let { return it.second }
        var result = value
        for ((from, to) in pairs.sortedByDescending { it.first.length }) {
            if (from.length >= 5 && (result.startsWith(from) || result.endsWith(from))) result = result.replace(from, to)
        }
        return result
    }
}

fun ui(id: Int, vararg args: Any) = UiCopy.text(id, *args)
fun uiMessage(value: String) = UiCopy.message(value)
fun localizedDayLabel(date: String): String = LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag(UiCopy.language)))
fun localizedMonthLabel(date: String): String = LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag(UiCopy.language)))
fun languageName() = ui(if (UiCopy.language == "en") R.string.language_english else R.string.language_gujarati)

@Composable
fun InterfaceLanguage(content: @Composable () -> Unit) {
    val base = LocalContext.current
    val system = LocalConfiguration.current
    val language = UiCopy.language
    val configuration = remember(system, language) { Configuration(system).apply { setLocale(Locale.forLanguageTag(language)) } }
    val context = remember(base, configuration) { base.createConfigurationContext(configuration) }
    CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration, content = content)
}

@Composable
fun LanguageButton(modifier: Modifier = Modifier) {
    val target = ui(if (UiCopy.language == "gu") R.string.language_english else R.string.language_gujarati)
    TextButton(onClick = { UiCopy.toggle() }, modifier = modifier.testTag("global-language-toggle").semantics {
        contentDescription = ui(R.string.language_switch_to, target)
    }) { Text(target) }
}

fun connectionMessage(result: String): String = ui(when (result) {
    "VERSION" -> R.string.connection_version
    "STORAGE" -> R.string.connection_storage
    "RATE_LIMIT" -> R.string.connection_rate_limit
    "LAN_ONLY" -> R.string.connection_lan_only
    "REVIEW" -> R.string.connection_review
    "BAD_CODE" -> R.string.ui_incorrect_pairing_code_generate_a_new__089
    "PAIR", "not_paired", "needs_pair" -> R.string.ui_reconnect_the_children_s_device_117
    "UNREACHABLE", "unreachable" -> R.string.ui_unable_to_connect_check_that_both_devi_090
    else -> R.string.ui_sync_incomplete_please_try_again_118
})
