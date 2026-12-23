package com.applens.core.qa

import com.applens.core.model.UpdateVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** 更新版本号解析/比较（R7-B）。 */
class UpdateVersionTest {

    @Test
    fun parsesOptionalPrefixAndBuildSuffix() {
        assertEquals(UpdateVersion(1, 2, 3), UpdateVersion.parse("v1.2.3"))
        assertEquals(UpdateVersion(1, 2, 3), UpdateVersion.parse("1.2.3"))
        assertEquals(UpdateVersion(1, 2, 3), UpdateVersion.parse("  v1.2.3+20261223  "))
        assertNull(UpdateVersion.parse("main"))
        assertNull(UpdateVersion.parse("v1.2"))
        assertNull(UpdateVersion.parse(""))
    }

    @Test
    fun comparesNumericSegments() {
        assertTrue(UpdateVersion.parse("1.1.0")!! > UpdateVersion.parse("1.0.9")!!)
        assertTrue(UpdateVersion.parse("2.0.0")!! > UpdateVersion.parse("1.9.9")!!)
        assertTrue(UpdateVersion.parse("1.2.10")!! > UpdateVersion.parse("1.2.9")!!)
        assertEquals(0, UpdateVersion.parse("v1.2.3")!!.compareTo(UpdateVersion.parse("1.2.3")!!))
    }

    @Test
    fun releaseBeatsPrereleaseOfSameCore() {
        val release = UpdateVersion.parse("1.2.3")!!
        val pre = UpdateVersion.parse("1.2.3-beta.2")!!
        val pre2 = UpdateVersion.parse("v1.2.3-beta.10")!!
        assertTrue(release > pre)
        assertFalse(pre > release)
        assertTrue(pre2 > pre) // 数字标识符 10 > 2
        assertTrue(UpdateVersion.parse("1.2.4-rc.1")!! > release)
    }

    @Test
    fun toStringKeepsPrerelease() {
        assertEquals("1.2.3", UpdateVersion.parse("v1.2.3")!!.toString())
        assertEquals("1.2.3-beta.1", UpdateVersion.parse("1.2.3-beta.1")!!.toString())
        assertTrue(UpdateVersion.parse("1.2.3-beta.1")!!.isPreRelease)
    }
}
