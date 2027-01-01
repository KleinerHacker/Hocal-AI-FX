/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.externaltools

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** Tests of unpacking both kinds of archives. The TAR archives are only downloaded on Linux. */
class ToolArchivesTest {

    @TempDir
    lateinit var folder: Path

    private fun zip(entries: Map<String, String>): Path =
        Files.write(folder.resolve("archive.zip"), TestArchives.zip(entries))

    /** Use case: the single folder around the content of a ZIP archive is not part of the software. */
    @Test
    fun singleFolderOfAZipIsLeftOut() {
        val target = folder.resolve("target")

        val content = ToolArchives.unpack(zip(mapOf("tool-1.0/bin/tool" to "ok")), ArchiveKind.ZIP, target)

        assertEquals("ok", Files.readString(content.resolve("bin/tool")))
        assertEquals("tool-1.0", content.fileName.toString())
    }

    /** Use case: an archive without such a folder is the content itself. */
    @Test
    fun zipWithoutASingleFolder() {
        val target = folder.resolve("target")

        val content = ToolArchives.unpack(zip(mapOf("tool" to "ok", "readme" to "x")), ArchiveKind.ZIP, target)

        assertEquals(target.toAbsolutePath(), content)
    }

    /** Use case: an entry of a ZIP archive that points outside of the target folder is refused. */
    @Test
    fun zipEntryOutsideIsRefused() {
        val archive = zip(mapOf("../outside" to "bad"))

        assertThrows(IOException::class.java) {
            ToolArchives.unpack(archive, ArchiveKind.ZIP, folder.resolve("target"))
        }
        assertFalse(Files.exists(folder.resolve("outside")))
    }

    /** Use case: a TAR.XZ archive is unpacked with `tar` of the system. */
    @Test
    @EnabledOnOs(OS.LINUX)
    fun tarIsUnpacked() {
        val archive = TestArchives.tarXz(folder, mapOf("tool-1.0/bin/tool" to "ok"))

        val content = ToolArchives.unpack(archive, ArchiveKind.TAR_XZ, folder.resolve("target"))

        assertEquals("ok", Files.readString(content.resolve("bin/tool")))
    }

    /** Use case: an entry of a TAR archive that points outside of the target folder is refused before unpacking. */
    @Test
    @EnabledOnOs(OS.LINUX)
    fun tarEntryOutsideIsRefused() {
        val archive = TestArchives.tarXz(folder, mapOf("outside" to "bad"), "s,^,../,")

        assertThrows(IOException::class.java) {
            ToolArchives.unpack(archive, ArchiveKind.TAR_XZ, folder.resolve("target"))
        }
        assertFalse(Files.exists(folder.resolve("outside")))
    }

    /** Use case: a file that is no TAR archive is told as a failure. */
    @Test
    @EnabledOnOs(OS.LINUX)
    fun brokenTarIsRefused() {
        val archive = Files.writeString(folder.resolve("archive.tar.xz"), "no archive")

        assertThrows(IOException::class.java) {
            ToolArchives.unpack(archive, ArchiveKind.TAR_XZ, folder.resolve("target"))
        }
    }
}
