package com.applens.core.qa

import com.applens.core.model.PermissionGlossary
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** 权限词典：条目覆盖量、唯一性、可查性、未知权限不编造。 */
class PermissionGlossaryTest {

    @Test
    fun containsAtLeastSixtyUniqueWellFormedEntries() {
        val entries = PermissionGlossary.entries
        assertTrue(entries.size >= 60, "entries=${entries.size}")
        assertEquals(entries.size, entries.map { it.permission }.toSet().size, "duplicate permission names")
        entries.forEach { info ->
            assertTrue(info.permission.startsWith("android.permission."), info.permission)
            assertTrue(info.displayName.isNotBlank(), info.permission)
            assertTrue(info.description.isNotBlank(), info.permission)
            assertTrue(info.protectionLevel in setOf("normal", "dangerous", "signature", "special"), info.protectionLevel)
        }
    }

    @Test
    fun findsKnownPermissionsAndRejectsUnknown() {
        assertEquals("相机", PermissionGlossary.find("android.permission.CAMERA")?.displayName)
        assertEquals("dangerous", PermissionGlossary.find("CAMERA")?.protectionLevel) // 短名自动补前缀
        assertNotNull(PermissionGlossary.find("android.permission.POST_NOTIFICATIONS"))
        assertNotNull(PermissionGlossary.find("android.permission.MANAGE_EXTERNAL_STORAGE"))
        assertNotNull(PermissionGlossary.find("android.permission.BIND_VPN_SERVICE"))
        assertNull(PermissionGlossary.find("com.example.CUSTOM_PERMISSION"))
        assertNull(PermissionGlossary.find("   "))
    }
}
