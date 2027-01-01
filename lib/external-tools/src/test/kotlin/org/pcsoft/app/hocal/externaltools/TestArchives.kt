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

import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.time.Instant
import java.util.HexFormat
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Archives made by the tests. */
internal object TestArchives {
    // A fixed time of every entry, so the same content always has the same checksum.
    private val ENTRY_TIME = Instant.parse("2026-01-01T10:00:00Z").toEpochMilli()

    /** A ZIP archive of [entries], name to text. */
    fun zip(entries: Map<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            entries.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name).apply { time = ENTRY_TIME })
                zip.write(text.toByteArray())
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    /**
     * A TAR.XZ archive made with `tar` of the system in [folder].
     *
     * @param entries name within the archive to text
     * @param transform an expression of GNU tar that renames the entries, to get names tar would not take otherwise
     */
    fun tarXz(folder: Path, entries: Map<String, String>, transform: String? = null): Path {
        val source = Files.createDirectories(folder.resolve("source"))
        entries.forEach { (name, text) ->
            val file = source.resolve(name)
            Files.createDirectories(file.parent)
            Files.writeString(file, text)
        }
        val archive = folder.resolve("archive.tar.xz")
        val options = transform?.let { listOf("--transform", it) }.orEmpty()
        val command = listOf("tar", "-cJf", archive.toString(), "-C", source.toString()) + options + entries.keys
        check(ProcessBuilder(command).inheritIO().start().waitFor() == 0) { "tar failed" }
        return archive
    }

    /** The SHA-256 of [content] as hexadecimal text. */
    fun sha256(content: ByteArray): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content))
}
