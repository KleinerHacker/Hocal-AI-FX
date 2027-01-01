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
import java.nio.file.StandardCopyOption
import java.time.Duration

/**
 * Installs software below `Tools` of the installation directory.
 *
 * The archive is downloaded, compared with its SHA-256, unpacked into a staging folder, checked and then swapped with
 * what was there before, so an installation that fails or is interrupted leaves nothing half done behind.
 *
 * An installation is only usable if every program runs and reports the pinned version; neither the folder nor the file
 * that remembers the version is trusted alone.
 *
 * @param installDirectory the installation directory of the application
 * @param platform the platform to install for; `null` if nothing can be installed for it
 * @param connectTimeout how long to wait for a connection and the answer of the server
 * @param idleTimeout how long a running download may deliver nothing
 */
class ToolInstaller(
    private val installDirectory: Path = InstallDirectory.current,
    private val platform: ToolPlatform? = ToolPlatform.current,
    private val connectTimeout: Duration = Duration.ofSeconds(15),
    private val idleTimeout: Duration = Duration.ofSeconds(30),
) {
    // How a program is tried: what it writes, or `null` if it does not end with success. Tests replace it, because they
    // cannot build a program for every platform.
    internal var outputOf: (List<String>) -> String? = { command -> Processes.output(command, CHECK_TIMEOUT) }

    /** The folder [tool] is installed into. */
    fun directoryOf(tool: ExternalTool): Path = installDirectory.resolve(TOOLS_DIRECTORY).resolve(tool.folderName)

    /**
     * Makes sure that [tool] is installed in its pinned version and runs, and installs it if not. It blocks the calling
     * thread and never throws: whatever goes wrong is told by the result. [ToolResult.Ready] is only told for the pinned
     * version; another one that stays on the disk, because it cannot be replaced, is reported as unavailable.
     *
     * @param tool the software
     * @param download whether it may be downloaded; without it an installation is only checked
     * @param onProgress called on the calling thread with what is done; the fraction is `null` where it is not measured
     */
    fun prepare(
        tool: ExternalTool,
        download: Boolean = true,
        onProgress: (ToolStage, Double?) -> Unit = { _, _ -> },
    ): ToolResult {
        onProgress(ToolStage.CHECK, null)
        val spec = platform?.let { tool.downloads[it] }
            ?: return ToolResult.Unavailable(ToolUnavailableReason.UNSUPPORTED_PLATFORM)
        val directory = directoryOf(tool)
        installedVersion(directory, tool, spec)?.let { return ToolResult.Ready(directory, it) }
        if (!download) return ToolResult.Unavailable(ToolUnavailableReason.DOWNLOAD_DISABLED)
        return install(tool, spec, directory, onProgress)
    }

    // The version of the installation, or `null` if it is not the pinned one or does not work.
    private fun installedVersion(directory: Path, tool: ExternalTool, spec: ToolDownload): String? = try {
        val marker = directory.resolve(VERSION_FILE)
        if (Files.isRegularFile(marker) && Files.readString(marker).trim() == tool.version) {
            reportedVersion(directory, tool, spec)
        } else {
            null
        }
    } catch (_: IOException) {
        null
    }

    // The version every program reports, or `null` if one is missing, fails or reports another than the pinned one.
    private fun reportedVersion(directory: Path, tool: ExternalTool, spec: ToolDownload): String? {
        val pattern = Regex(tool.versionPattern)
        val versions = spec.executables.map { name ->
            val executable = directory.resolve(name)
            if (!Files.isRegularFile(executable)) return null
            val output = outputOf(listOf(executable.toString()) + tool.checkArguments) ?: return null
            pattern.find(output)?.groupValues?.get(1)
        }
        return versions.distinct().singleOrNull()?.takeIf { it == tool.version }
    }

    private fun install(
        tool: ExternalTool,
        spec: ToolDownload,
        directory: Path,
        onProgress: (ToolStage, Double?) -> Unit,
    ): ToolResult {
        val tools = directory.parent
        val archive = tools.resolve(".${tool.folderName}.download")
        val staging = tools.resolve(".${tool.folderName}.staging")
        val previous = tools.resolve(".${tool.folderName}.previous")
        var failure = ToolUnavailableReason.NOT_WRITABLE
        try {
            Files.createDirectories(tools)
            Files.delete(Files.createTempFile(tools, ".write", null))
            // What an interrupted run has left behind.
            listOf(archive, staging, previous).forEach(::delete)

            failure = ToolUnavailableReason.DOWNLOAD_FAILED
            onProgress(ToolStage.DOWNLOAD, null)
            val sha256 = ToolDownloader(connectTimeout, idleTimeout)
                .download(spec.url, archive) { onProgress(ToolStage.DOWNLOAD, it) }
            if (!sha256.equals(spec.sha256, ignoreCase = true)) {
                return ToolResult.Unavailable(ToolUnavailableReason.CHECKSUM_MISMATCH)
            }

            failure = ToolUnavailableReason.UNPACK_FAILED
            onProgress(ToolStage.UNPACK, null)
            val content = ToolArchives.unpack(archive, spec.archive, staging)
            spec.executables.forEach { content.resolve(it).toFile().setExecutable(true) }
            val version = reportedVersion(content, tool, spec)
                ?: return ToolResult.Unavailable(ToolUnavailableReason.CHECK_FAILED)
            Files.writeString(content.resolve(VERSION_FILE), tool.version)

            failure = ToolUnavailableReason.NOT_WRITABLE
            swap(content, directory, previous)
            return ToolResult.Ready(directory, version)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return ToolResult.Unavailable(failure, e)
        } catch (e: Exception) {
            return ToolResult.Unavailable(failure, e)
        } finally {
            listOf(archive, staging, previous).forEach { runCatching { delete(it) } }
        }
    }

    // The old installation is only given up once the new one stands in its place.
    private fun swap(content: Path, directory: Path, previous: Path) {
        val replaces = Files.exists(directory)
        if (replaces) Files.move(directory, previous, StandardCopyOption.ATOMIC_MOVE)
        try {
            Files.move(content, directory, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            if (replaces) Files.move(previous, directory, StandardCopyOption.ATOMIC_MOVE)
            throw e
        }
    }

    private fun delete(path: Path) {
        if (Files.notExists(path)) return
        // The walk does not follow links, so nothing outside is touched.
        Files.walk(path).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::delete) }
    }

    companion object {
        /** The name of the folder of the installation directory that holds the downloaded software. */
        const val TOOLS_DIRECTORY = "Tools"

        internal const val VERSION_FILE = ".version"

        private val CHECK_TIMEOUT = Duration.ofSeconds(20)
    }
}
