package com.maheshtechnicals.sealplus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadPlanTest {
    @Test
    fun acceptsHttpAndHttpsUrlsOnly() {
        assertTrue(UrlValidator.isSupportedHttpUrl("https://example.com/video"))
        assertTrue(UrlValidator.isSupportedHttpUrl("http://example.com"))
        assertFalse(UrlValidator.isSupportedHttpUrl("javascript:alert(1)"))
        assertFalse(UrlValidator.isSupportedHttpUrl("ftp://example.com/video"))
        assertFalse(UrlValidator.isSupportedHttpUrl(""))
    }

    @Test
    fun createsArgumentsWithoutSplittingPathsContainingSpaces() {
        val plan =
            DownloadPlan(
                url = "https://example.com/video",
                outputDirectory = "/home/user/My Downloads",
                format = DownloadFormat.AUDIO,
            )

        assertEquals(
            listOf(
                "-P",
                "/home/user/My Downloads",
                "--newline",
                "--no-warnings",
                "--extract-audio",
                "https://example.com/video",
            ),
            plan.arguments(),
        )
    }
}
