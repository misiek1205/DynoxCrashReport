package com.dynox.crashreport.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.dynox.crashreport.R
import com.dynox.crashreport.data.AppLanguageMode
import com.dynox.crashreport.data.CrashReportPreferences
import com.dynox.crashreport.data.DocumentOcrEngine
import com.dynox.crashreport.data.UserPreferences
import com.dynox.crashreport.ui.components.CrashReportTestTags
import com.dynox.crashreport.ui.screens.MoreScreen
import com.dynox.crashreport.ui.screens.SketchScreen
import com.dynox.crashreport.ui.screens.SosScreen
import com.dynox.crashreport.ui.screens.StatementScreen
import com.dynox.crashreport.ui.theme.CrashReportTheme
import kotlinx.coroutines.launch
import java.util.Locale

enum class CrashTab {
    SOS,
    STATEMENT,
    SKETCH,
    MORE,
}

@Composable
fun CrashReportApp(
    preferences: CrashReportPreferences,
    ocrEngine: DocumentOcrEngine,
    isDynoxInstalled: Boolean,
    onOpenDynox: () -> Unit,
    enableTestScanButton: Boolean = false,
) {
    val prefs by preferences.preferences.collectAsState(initial = UserPreferences())
    val scope = rememberCoroutineScope()

    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val activityResultOwner = LocalActivityResultRegistryOwner.current
    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val sysIsPolish = baseConfig.locales.get(0).language.equals("pl", ignoreCase = true)
    val isPolish = when (prefs.languageMode) {
        AppLanguageMode.PL -> true
        AppLanguageMode.EN -> false
        AppLanguageMode.SYSTEM -> sysIsPolish
    }

    val localizedContext = remember(baseContext, baseConfig, prefs.languageMode) {
        when (prefs.languageMode) {
            AppLanguageMode.SYSTEM -> baseContext
            AppLanguageMode.PL -> {
                val cfg = Configuration(baseConfig).apply { setLocale(Locale.forLanguageTag("pl")) }
                baseContext.createConfigurationContext(cfg)
            }
            AppLanguageMode.EN -> {
                val cfg = Configuration(baseConfig).apply { setLocale(Locale.ENGLISH) }
                baseContext.createConfigurationContext(cfg)
            }
        }
    }

    var activeTabName by rememberSaveable { mutableStateOf(CrashTab.SOS.name) }
    val activeTab = runCatching { CrashTab.valueOf(activeTabName) }.getOrDefault(CrashTab.SOS)

    val providers = buildList<ProvidedValue<*>> {
        add(LocalContext provides localizedContext)
        add(LocalResources provides localizedContext.resources)
        add(LocalConfiguration provides localizedContext.resources.configuration)
        if (activityResultOwner != null) add(LocalActivityResultRegistryOwner provides activityResultOwner)
        if (backDispatcherOwner != null) add(LocalOnBackPressedDispatcherOwner provides backDispatcherOwner)
    }.toTypedArray()

    CompositionLocalProvider(*providers) {
        CrashReportTheme(themeMode = prefs.themeMode, textSizeMode = prefs.textSizeMode) {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = activeTab == CrashTab.SOS,
                            onClick = { activeTabName = CrashTab.SOS.name },
                            icon = { Icon(Icons.Rounded.HealthAndSafety, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_sos), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(CrashReportTestTags.NAV_SOS),
                        )
                        NavigationBarItem(
                            selected = activeTab == CrashTab.STATEMENT,
                            onClick = { activeTabName = CrashTab.STATEMENT.name },
                            icon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_statement), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(CrashReportTestTags.NAV_STATEMENT),
                        )
                        NavigationBarItem(
                            selected = activeTab == CrashTab.SKETCH,
                            onClick = { activeTabName = CrashTab.SKETCH.name },
                            icon = { Icon(Icons.Rounded.Draw, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_sketch), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(CrashReportTestTags.NAV_SKETCH),
                        )
                        NavigationBarItem(
                            selected = activeTab == CrashTab.MORE,
                            onClick = { activeTabName = CrashTab.MORE.name },
                            icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_more), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(CrashReportTestTags.NAV_MORE),
                        )
                    }
                },
            ) { innerPadding ->
                when (activeTab) {
                    CrashTab.SOS -> SosScreen(
                        checkedIds = prefs.checkedSosIds,
                        isPolish = isPolish,
                        onToggleCheck = { id -> scope.launch { preferences.toggleSosCheck(id) } },
                        onGoToStatement = { activeTabName = CrashTab.STATEMENT.name },
                        modifier = Modifier.padding(innerPadding),
                    )
                    CrashTab.STATEMENT -> StatementScreen(
                        draft = prefs.draft,
                        sketch = prefs.sketch,
                        myProfile = prefs.myProfile,
                        ocrEngine = ocrEngine,
                        isPolish = isPolish,
                        onDraftChange = { next -> scope.launch { preferences.setDraft(next) } },
                        enableTestScanButton = enableTestScanButton,
                        modifier = Modifier.padding(innerPadding),
                    )
                    CrashTab.SKETCH -> SketchScreen(
                        sketch = prefs.sketch,
                        isPolish = isPolish,
                        onSketchChange = { next -> scope.launch { preferences.setSketch(next) } },
                        modifier = Modifier.padding(innerPadding),
                    )
                    CrashTab.MORE -> MoreScreen(
                        prefs = prefs,
                        isPolish = isPolish,
                        isDynoxInstalled = isDynoxInstalled,
                        onOpenDynox = onOpenDynox,
                        onThemeChange = { scope.launch { preferences.setThemeMode(it) } },
                        onTextSizeChange = { scope.launch { preferences.setTextSizeMode(it) } },
                        onLanguageChange = { scope.launch { preferences.setLanguageMode(it) } },
                        onSaveProfile = { scope.launch { preferences.setMyProfile(it) } },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
