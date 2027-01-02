package com.riyadm.wakenudge.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.riyadm.wakenudge.HiltTestActivity
import com.riyadm.wakenudge.ui.settings.SettingsNav
import com.riyadm.wakenudge.ui.settings.SettingsScreen
import com.riyadm.wakenudge.ui.theme.WakeNudgeTheme
import com.riyadm.wakenudge.ui.update.TransferContent
import com.riyadm.wakenudge.ui.update.UpdatesCard
import com.riyadm.wakenudge.ui.update.UpdatesUiState
import com.riyadm.wakenudge.update.AppVersion
import com.riyadm.wakenudge.update.ReleaseInfo
import com.riyadm.wakenudge.update.UpdateStatus
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import es.koalasan.suite.update.SuiteUpdates
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AurioraUpdatePanelUiTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    private val release = ReleaseInfo(AppVersion(1,0,9), "v1.0.9", "https://github.com/KoalaSan/Auriora/releases/tag/v1.0.9", "Synthetic release notes.")

    @Test fun settingsHomeExposesAurioraIdentityAndUpdatesDestination() {
        hilt.inject()
        val open = AtomicInteger()
        compose.setContent {
            WakeNudgeTheme {
                SettingsScreen(SettingsNav({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { open.incrementAndGet() }))
            }
        }
        compose.waitUntil(5000) { compose.onAllNodesWithText("Updates").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Adapted and maintained by Nicolás Rivas (@KoalaSan)").assertIsDisplayed()
        compose.onNodeWithText("Updates").performClick()
        assertEquals(1, open.get())
    }

    @Test fun availableShowsReleaseNotesBeforeDownload() {
        hilt.inject()
        val chosen = AtomicInteger()
        compose.setContent {
            WakeNudgeTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    UpdatesCard(UpdatesUiState(status = UpdateStatus.Available(release)), {}, {}, { chosen.incrementAndGet() })
                }
            }
        }
        compose.onNodeWithText("Synthetic release notes.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Download").performScrollTo().performClick()
        assertEquals(1, chosen.get())
    }

    @Test fun downloadReportsRealPercentageAndCanCancel() {
        hilt.inject()
        val cancel = AtomicInteger()
        compose.setContent { WakeNudgeTheme {
            Column { TransferContent(SuiteUpdates.Transfer.Downloading("1.0.9", 500_000, 1_000_000), release, { cancel.incrementAndGet() }, {}, {}) }
        } }
        compose.onNodeWithText("Downloading 1.0.9").assertIsDisplayed()
        compose.onNodeWithText("50%", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(1, cancel.get())
    }

    @Test fun verifiedCandidateRequiresSeparateInstallTap() {
        hilt.inject()
        val install = AtomicInteger()
        compose.setContent { WakeNudgeTheme {
            Column { TransferContent(SuiteUpdates.Transfer.Ready("1.0.9"), release, {}, { install.incrementAndGet() }, {}) }
        } }
        assertEquals(0, install.get())
        compose.onNodeWithText("Version 1.0.9 is ready to install").assertIsDisplayed()
        compose.onNodeWithText("Install").performClick()
        assertEquals(1, install.get())
    }

    @Test fun failureReportsReasonAndCanRetry() {
        hilt.inject()
        val retry = AtomicInteger()
        compose.setContent { WakeNudgeTheme {
            Column { TransferContent(SuiteUpdates.Transfer.Failed(SuiteUpdates.Failure.INTEGRITY), release, {}, {}, { retry.incrementAndGet() }) }
        } }
        compose.onNodeWithText("The update did not pass verification. Nothing was installed.").assertIsDisplayed()
        compose.onNodeWithText("Retry download").performClick()
        assertEquals(1, retry.get())
    }
}
