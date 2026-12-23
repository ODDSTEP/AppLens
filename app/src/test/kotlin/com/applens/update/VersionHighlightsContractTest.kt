package com.applens.update

import com.applens.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** R7-B 契约测试：VersionHighlights.version 必须与 BuildConfig.VERSION_NAME 一致。 */
class VersionHighlightsContractTest {

    @Test
    fun versionMatchesBuildConfig() {
        assertEquals(BuildConfig.VERSION_NAME, VersionHighlights.version)
    }

    @Test
    fun changesAndAcceptanceAreNonEmpty() {
        assertTrue(VersionHighlights.changes.isNotEmpty())
        assertTrue(VersionHighlights.acceptance.isNotEmpty())
        assertTrue(VersionHighlights.buildDate.isNotBlank())
    }
}
