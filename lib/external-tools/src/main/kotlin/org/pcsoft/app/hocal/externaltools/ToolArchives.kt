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

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.zip.ZipFile

/** Unpacks the archives of the downloads. Nothing is ever written outside of the target folder. */
internal object ToolArchives {
    private val TAR_TIMEOUT: Duration = Duration.ofMinutes(5)

    /**
     * Unpacks [archive] into the new folder [target].
     *
     * @return the folder of the content: the single folder inside [target] if the archive has one around everything,
     * [target] itself otherwise
     * @throws IOException if the archive is broken, an entry points outside of [target] or it cannot be written
     */
    fun unpack(archive: Path, kind: ArchiveKind, target: Path): Path {
        val root = Files.createDirectories(target).toAbsolutePath().normalize()
        when (kind) {
            ArchiveKind.ZIP -> unzip(archive, root)
            ArchiveKind.TAR_XZ -> untar(archive, root)
        }
        val entries = Files.list(root).use { it.toList() }
        return entries.singleOrNull()?.takeIf { Files.isDirectory(it) && !Files.isSymbolicLink(it) } ?: root
    }

    private fun unzip(archive: Path, root: Path) {
        ZipFile(archive.toFile()).use { zip ->
            for (entry in zip.entries()) {
                val file = root.resolve(entry.name).normalize()
                if (!file.startsWith(root)) throw IOException("The entry ${entry.name} points outside of the archive")
                if (entry.isDirectory) {
                    Files.createDirectories(file)
                } else {
                    Files.createDirectories(file.parent)
                    zip.getInputStream(entry).use { Files.copy(it, file) }
                }
            }
        }
    }

    private fun untar(archive: Path, root: Path) {
        // The names are checked before anything is written.
        val names = tar(root, "-tJf", archive.toString())
        names.lines().filter { it.isNotEmpty() }.forEach { name ->
            if (name.startsWith("/") || name.split('/').any { it == ".." }) {
                throw IOException("The entry $name points outside of the archive")
            }
        }
        tar(root, "-xJf", archive.toString(), "-C", root.toString())
        Files.walk(root).use { paths ->
            paths.filter(Files::isSymbolicLink).forEach { link ->
                val aim = link.parent.resolve(Files.readSymbolicLink(link)).normalize()
                if (!aim.startsWith(root)) throw IOException("The link ${link.fileName} points outside of the archive")
            }
        }
    }

    private fun tar(root: Path, vararg arguments: String): String {
        val output = Files.createTempFile(root.parent, ".tar", ".log")
        try {
            val code = Processes.run(listOf("tar") + arguments, TAR_TIMEOUT, output)
            val text = Files.readString(output, Charsets.ISO_8859_1)
            if (code != 0) throw IOException("tar ended with ${code ?: "a timeout"}: ${text.takeLast(2000)}")
            return text
        } finally {
            Files.deleteIfExists(output)
        }
    }
}
