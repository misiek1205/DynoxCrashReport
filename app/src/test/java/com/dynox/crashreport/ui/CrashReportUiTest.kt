package com.dynox.crashreport.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.dynox.crashreport.data.AppLanguageMode
import com.dynox.crashreport.data.DynoxEcosystemLauncher
import com.dynox.crashreport.data.FakeDocumentOcrEngine
import com.dynox.crashreport.data.InMemoryCrashReportPreferences
import com.dynox.crashreport.data.UserPreferences
import com.dynox.crashreport.domain.RoadPreset
import com.dynox.crashreport.ui.components.CrashReportTestTags
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CrashReportUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sosChecklistTogglesAndNavigatesToStatement() {
        val prefs = InMemoryCrashReportPreferences(UserPreferences(languageMode = AppLanguageMode.PL))
        composeRule.setContent {
            CrashReportApp(
                preferences = prefs,
                ocrEngine = FakeDocumentOcrEngine(),
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag("sos_item_secure_scene").performClick()
        composeRule.waitForIdle()
        val checked = runBlocking { prefs.preferences.first().checkedSosIds }
        assertTrue("secure_scene" in checked)

        composeRule.onNodeWithTag(CrashReportTestTags.SOS_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.SOS_GO_STATEMENT_BTN))
        composeRule.onNodeWithTag(CrashReportTestTags.SOS_GO_STATEMENT_BTN).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_LIST).assertIsDisplayed()
    }

    @Test
    fun statementSampleClearAndOcrAutofillWork() {
        val ocrSample = """
            A. WA 8429K
            PZU SA
            Polisa nr: 908512345678
            Ważna do: 30.06.2027
        """.trimIndent()
        val prefs = InMemoryCrashReportPreferences(UserPreferences(languageMode = AppLanguageMode.PL))
        composeRule.setContent {
            CrashReportApp(
                preferences = prefs,
                ocrEngine = FakeDocumentOcrEngine(ocrSample),
                isDynoxInstalled = false,
                onOpenDynox = {},
                enableTestScanButton = true,
            )
        }

        composeRule.onNodeWithTag(CrashReportTestTags.NAV_STATEMENT).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_SAMPLE_BTN).performClick()
        composeRule.waitForIdle()
        assertEquals("WA 48291", runBlocking { prefs.preferences.first().draft.culprit.plateNumber })

        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_CLEAR_BTN).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_CLEAR_CONFIRM).performClick()
        composeRule.waitForIdle()
        assertEquals("", runBlocking { prefs.preferences.first().draft.culprit.plateNumber })

        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_SCAN_TEST_BTN).performClick()
        composeRule.waitForIdle()
        val draft = runBlocking { prefs.preferences.first().draft }
        assertEquals("WA 8429K", draft.culprit.plateNumber)
        assertEquals("PZU", draft.culprit.insurerName)
        assertEquals("908512345678", draft.culprit.policyNumber)
    }

    @Test
    fun sketchPresetSwitchAndRotateUpdateState() {
        val prefs = InMemoryCrashReportPreferences(UserPreferences(languageMode = AppLanguageMode.PL))
        composeRule.setContent {
            CrashReportApp(
                preferences = prefs,
                ocrEngine = FakeDocumentOcrEngine(),
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(CrashReportTestTags.NAV_SKETCH).performClick()
        composeRule.onNodeWithTag("road_CROSSROADS").performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.SKETCH_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.SKETCH_ROTATE_A))
        composeRule.onNodeWithTag(CrashReportTestTags.SKETCH_ROTATE_A).performClick()
        composeRule.waitForIdle()

        val sketch = runBlocking { prefs.preferences.first().sketch }
        assertEquals(RoadPreset.CROSSROADS, sketch.road)
        assertEquals(30f, sketch.carA.angleDeg, 0.01f)
    }

    @Test
    fun moreProfileSavesAndAppliesToVictimAndShowsAllSisterApps() {
        val prefs = InMemoryCrashReportPreferences(UserPreferences(languageMode = AppLanguageMode.PL))
        composeRule.setContent {
            CrashReportApp(
                preferences = prefs,
                ocrEngine = FakeDocumentOcrEngine(),
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(CrashReportTestTags.NAV_MORE).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.MORE_PROFILE_NAME))
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_PROFILE_NAME)
            .performTextReplacement("Marek Testowy")
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_PROFILE_PLATE)
            .performTextReplacement("GD 555AA")
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.MORE_PROFILE_SAVE))
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_PROFILE_SAVE).performClick()

        // Verify promo card, all 5 sister apps, and privacy row
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.DYNOX_PROMO_CARD))
        composeRule.onNodeWithTag(CrashReportTestTags.DYNOX_PROMO_CARD).assertIsDisplayed()

        DynoxEcosystemLauncher.SISTER_APPS.forEach { app ->
            val tag = "ecosystem_app_${app.packageId}"
            composeRule.onNodeWithTag(CrashReportTestTags.MORE_LIST)
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        composeRule.onNodeWithTag(CrashReportTestTags.MORE_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.MORE_PRIVACY_ROW))
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_PRIVACY_ROW).assertIsDisplayed()

        // Switch to Statement and apply saved profile to Victim B
        composeRule.onNodeWithTag(CrashReportTestTags.NAV_STATEMENT).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_LIST)
            .performScrollToNode(hasTestTag(CrashReportTestTags.STATEMENT_APPLY_PROFILE_BTN))
        composeRule.onNodeWithTag(CrashReportTestTags.STATEMENT_APPLY_PROFILE_BTN).performClick()
        composeRule.waitForIdle()

        val victim = runBlocking { prefs.preferences.first().draft.victim }
        assertEquals("Marek Testowy", victim.fullName)
        assertEquals("GD 555AA", victim.plateNumber)
    }

    @Test
    fun languageSwitchPlToEnUpdatesUiStrings() {
        val prefs = InMemoryCrashReportPreferences(UserPreferences(languageMode = AppLanguageMode.PL))
        composeRule.setContent {
            CrashReportApp(
                preferences = prefs,
                ocrEngine = FakeDocumentOcrEngine(),
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(CrashReportTestTags.NAV_MORE).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.MORE_LIST)
            .performScrollToNode(hasTestTag("lang_EN"))
        composeRule.onNodeWithTag("lang_EN").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CrashReportTestTags.NAV_STATEMENT).assertTextContains("Report")
        composeRule.onNodeWithTag(CrashReportTestTags.NAV_SKETCH).assertTextContains("Sketch")
    }

    @Test
    fun stateRestorationPreservesSelectedTab() {
        val tester = StateRestorationTester(composeRule)
        val prefs = InMemoryCrashReportPreferences(UserPreferences(languageMode = AppLanguageMode.PL))
        tester.setContent {
            CrashReportApp(
                preferences = prefs,
                ocrEngine = FakeDocumentOcrEngine(),
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(CrashReportTestTags.NAV_SKETCH).performClick()
        composeRule.onNodeWithTag(CrashReportTestTags.SKETCH_LIST).assertIsDisplayed()

        tester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag(CrashReportTestTags.SKETCH_LIST).assertIsDisplayed()
    }
}
