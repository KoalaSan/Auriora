package com.riyadm.wakenudge.update

import com.riyadm.wakenudge.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectLinksTest {

    @Test fun `the links are the project's public addresses`() {
        assertEquals("https://github.com/KoalaSan/Auriora", ProjectLinks.REPO)
        assertEquals(BuildConfig.REPO_URL, ProjectLinks.REPO)
        assertEquals("https://github.com/KoalaSan/Auriora#readme", ProjectLinks.SITE)
        assertEquals(BuildConfig.SITE_URL, ProjectLinks.SITE)
        assertEquals("https://github.com/KoalaSan/Auriora/issues", ProjectLinks.ISSUES)
        assertEquals("https://github.com/KoalaSan/Auriora/blob/main/PRIVACY.md", ProjectLinks.PRIVACY_POLICY)
    }

    @Test fun `every link is https`() {
        listOf(ProjectLinks.SITE, ProjectLinks.REPO, ProjectLinks.ISSUES, ProjectLinks.PRIVACY_POLICY).forEach { assertTrue(it, it.startsWith("https://")) }
    }

    @Test fun `addresses are shown without the scheme`() {
        assertEquals("github.com/KoalaSan/Auriora#readme", ProjectLinks.display(ProjectLinks.SITE))
        assertEquals("github.com/KoalaSan/Auriora", ProjectLinks.display(ProjectLinks.REPO))
        assertEquals("github.com/KoalaSan/Auriora/issues", ProjectLinks.display(ProjectLinks.ISSUES))
        assertEquals("github.com/KoalaSan/Auriora/blob/main/PRIVACY.md", ProjectLinks.display(ProjectLinks.PRIVACY_POLICY))
        assertEquals("example.com", ProjectLinks.display("https://example.com/"))
    }
}
