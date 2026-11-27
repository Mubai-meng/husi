package com.fr.husi

import com.fr.husi.ktx.createPlatformTempFile
import com.fr.husi.ktx.deleteRecursivelyBlocking
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.resolve
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopAutoStartTest {
    @Test
    fun `removeLegacyAutoStartEntry deletes an existing entry`() {
        val entry = createPlatformTempFile("com.fr.husi.autostart-test", ".desktop")

        assertTrue(removeLegacyAutoStartEntry(entry))
        assertFalse(entry.exists())
    }

    @Test
    fun `removeLegacyAutoStartEntry ignores a missing entry`() {
        val dir = PlatformFile(createTempDirectory("com.fr.husi.autostart-test").toString())
        try {
            val entry = dir.resolve("com.fr.husi.desktop")

            assertFalse(removeLegacyAutoStartEntry(entry))
        } finally {
            dir.deleteRecursivelyBlocking()
        }
    }

    @Test
    fun `removeLegacyAutoStartEntry ignores a directory`() {
        val dir = PlatformFile(createTempDirectory("com.fr.husi.autostart-test").toString())
        try {
            assertFalse(removeLegacyAutoStartEntry(dir))
            assertTrue(dir.exists())
        } finally {
            dir.deleteRecursivelyBlocking()
        }
    }
}
