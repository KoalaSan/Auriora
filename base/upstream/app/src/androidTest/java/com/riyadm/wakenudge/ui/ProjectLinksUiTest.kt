package com.riyadm.wakenudge.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.riyadm.wakenudge.ui.onboarding.OnboardingScreen
import com.riyadm.wakenudge.ui.settings.AboutContent
import com.riyadm.wakenudge.ui.theme.WakeNudgeTheme
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The project's links, present in every build: the welcome screen's "Open source" line and the About screen's rows. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ProjectLinksUiTest {
    // The app's receivers need a component: a system broadcast during the run (a clock or time-zone change) would
    // otherwise crash the whole process, and the run would end with no result at all.
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createComposeRule()

    private val opened = CopyOnWriteArrayList<String>()

    @Test fun theWelcomeScreenLinksToTheSourceCodeAndTheWebsite() {
        compose.setContent { WakeNudgeTheme { OnboardingScreen(onFinish = {}, openLink = { opened += it }) } }
        compose.onNodeWithText("Wake up on purpose").assertIsDisplayed()
        compose.onNodeWithText("Open source · github.com/KoalaSan/Auriora").assertIsDisplayed().performClick()
        compose.onNodeWithText("github.com/KoalaSan/Auriora#readme").assertIsDisplayed().performClick()
        assertEquals(listOf("https://github.com/KoalaSan/Auriora", "https://github.com/KoalaSan/Auriora#readme"), opened.toList())
    }

    @Test fun theWelcomeLinkStaysReachableOnASmallPhoneAtTheLargestFont() {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                WakeNudgeTheme { Box(Modifier.size(320.dp, 480.dp)) { OnboardingScreen(onFinish = {}, openLink = { opened += it }) } }
            }
        }
        compose.onNodeWithText("Open source · github.com/KoalaSan/Auriora").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("github.com/KoalaSan/Auriora#readme").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("https://github.com/KoalaSan/Auriora", "https://github.com/KoalaSan/Auriora#readme"), opened.toList())
    }

    @Test fun bothWelcomeLinksFitOnANarrowScreenWithoutClipping() {
        // The welcome pages scroll, so even the smallest supported phone can reach both links without them being cut off.
        compose.setContent {
            WakeNudgeTheme { Box(Modifier.size(320.dp, 640.dp)) { OnboardingScreen(onFinish = {}, openLink = { opened += it }) } }
        }
        compose.onNodeWithText("Open source · github.com/KoalaSan/Auriora").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("github.com/KoalaSan/Auriora#readme").performScrollTo().assertIsDisplayed()
    }

    @Test fun bothWelcomeLinksAreVisibleWithoutScrollingOnAnOrdinaryPhone() {
        compose.setContent {
            WakeNudgeTheme { Box(Modifier.size(393.dp, 851.dp)) { OnboardingScreen(onFinish = {}, openLink = { opened += it }) } }
        }
        compose.onNodeWithText("Open source · github.com/KoalaSan/Auriora").assertIsDisplayed()
        compose.onNodeWithText("github.com/KoalaSan/Auriora#readme").assertIsDisplayed()
    }

    @Test fun onlyTheWelcomePageCarriesTheLink() {
        compose.setContent { WakeNudgeTheme { OnboardingScreen(onFinish = {}, openLink = { opened += it }) } }
        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Rings when it must").assertIsDisplayed()
        compose.onNode(hasText("Open source", substring = true)).assertDoesNotExist()
    }

    @Test fun theAboutScreenListsTheSourceAndPrivacyPolicyLinks() {
        compose.setContent { WakeNudgeTheme { AboutContent(onBack = {}, openLink = { opened += it }) } }
        val rows = listOf(
            "Website" to "https://github.com/KoalaSan/Auriora#readme",
            "Source code on GitHub" to "https://github.com/KoalaSan/Auriora",
            "Privacy policy" to "https://github.com/KoalaSan/Auriora/blob/main/PRIVACY.md",
        )
        for ((title, url) in rows) {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(title))
            compose.onNodeWithText(title).assertIsDisplayed()
            compose.onNode(hasText(url.removePrefix("https://"))).assertIsDisplayed()
            compose.onNodeWithText(title).performClick()
        }
        assertEquals(rows.map { it.second }, opened.toList())
    }

    @Test fun theReportRowRequestsReviewInsteadOfOpeningAGitHubLink() {
        val reports = CopyOnWriteArrayList<Unit>()
        compose.setContent {
            WakeNudgeTheme {
                AboutContent(onBack = {}, openLink = { opened += it }, onReportProblem = { reports += Unit })
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Report a problem"))
        compose.onNodeWithText("Report a problem").performClick()
        assertEquals(1, reports.size)
        assertTrue(opened.isEmpty())
    }

    @Test fun theWebsiteRowSitsAboveTheSourceCodeRow() {
        compose.setContent { WakeNudgeTheme { AboutContent(onBack = {}, openLink = { opened += it }) } }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Source code on GitHub"))
        compose.onNodeWithText("github.com/KoalaSan/Auriora#readme").assertIsDisplayed()
        val website = compose.onNodeWithText("Website").fetchSemanticsNode().boundsInRoot.top
        val source = compose.onNodeWithText("Source code on GitHub").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Website ($website) is above Source code ($source)", website < source)
    }
}
