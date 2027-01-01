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

package org.pcsoft.app.hocal.apps

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration

/**
 * Installs software below `Apps` of the installation directory.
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
class AppInstaller(
    private val installDirectory: Path = InstallDirectory.current,
    private val platform: AppPlatform? = AppPlatform.current,
    private val connectTimeout: Duration = Duration.ofSeconds(15),
    private val idleTimeout: Duration = Duration.ofSeconds(30),
) {
    // How a program is tried: what it writes, or `null` if it does not end with success. Tests replace it, because they
    // cannot build a program for every platform.
    internal var outputOf: (List<String>) -> String? = { command -> Processes.output(command, CHECK_TIMEOUT) }

    /** The folder [app] is installed into. */
    fun directoryOf(app: ExternalApp): Path = installDirectory.resolve(APPS_DIRECTORY).resolve(app.folderName)

    /**
     * Makes sure that [app] is installed in its pinned version and runs, and installs it if not. It blocks the calling
     * thread and never throws: whatever goes wrong is told by the result. [AppResult.Ready] is only told for the pinned
     * version; another one that stays on the disk, because it cannot be replaced, is reported as unavailable.
     *
     * @param app the software
     * @param download whether it may be downloaded; without it an installation is only checked
     * @param onProgress called on the calling thread with what is done; the fraction is `null` where it is not measured
     */
    fun prepare(
        app: ExternalApp,
        download: Boolean = true,
        onProgress: (AppStage, Double?) -> Unit = { _, _ -> },
    ): AppResult {
        onProgress(AppStage.CHECK, null)
        val spec = platform?.let { app.downloads[it] }
            ?: return AppResult.Unavailable(AppUnavailableReason.UNSUPPORTED_PLATFORM)
        val directory = directoryOf(app)
        installedVersion(directory, app, spec)?.let { return AppResult.Ready(directory, it) }
        if (!download) return AppResult.Unavailable(AppUnavailableReason.DOWNLOAD_DISABLED)
        return install(app, spec, directory, onProgress)
    }

    // The version of the installation, or `null` if it is not the pinned one or does not work.
    private fun installedVersion(directory: Path, app: ExternalApp, spec: AppDownload): String? = try {
        val marker = directory.resolve(VERSION_FILE)
        if (Files.isRegularFile(marker) && Files.readString(marker).trim() == app.version) {
            reportedVersion(directory, app, spec)
        } else {
            null
        }
    } catch (_: IOException) {
        null
    }

    // The version every program reports, or `null` if one is missing, fails or reports another than the pinned one.
    private fun reportedVersion(directory: Path, app: ExternalApp, spec: AppDownload): String? {
        val pattern = Regex(app.versionPattern)
        val versions = spec.executables.map { name ->
            val executable = directory.resolve(name)
            if (!Files.isRegularFile(executable)) return null
            val output = outputOf(listOf(executable.toString()) + app.checkArguments) ?: return null
            pattern.find(output)?.groupValues?.get(1)
        }
        return versions.distinct().singleOrNull()?.takeIf { it == app.version }
    }

    private fun install(
        app: ExternalApp,
        spec: AppDownload,
        directory: Path,
        onProgress: (AppStage, Double?) -> Unit,
    ): AppResult {
        val apps = directory.parent
        val archive = apps.resolve(".${app.folderName}.download")
        val staging = apps.resolve(".${app.folderName}.staging")
        val previous = apps.resolve(".${app.folderName}.previous")
        var failure = AppUnavailableReason.NOT_WRITABLE
        try {
            Files.createDirectories(apps)
            Files.delete(Files.createTempFile(apps, ".write", null))
            // What an interrupted run has left behind.
            listOf(archive, staging, previous).forEach(::delete)

            failure = AppUnavailableReason.DOWNLOAD_FAILED
            onProgress(AppStage.DOWNLOAD, null)
            val sha256 = AppDownloader(connectTimeout, idleTimeout)
                .download(spec.url, archive) { onProgress(AppStage.DOWNLOAD, it) }
            if (!sha256.equals(spec.sha256, ignoreCase = true)) {
                return AppResult.Unavailable(AppUnavailableReason.CHECKSUM_MISMATCH)
            }

            failure = AppUnavailableReason.UNPACK_FAILED
            onProgress(AppStage.UNPACK, null)
            val content = AppArchives.unpack(archive, spec.archive, staging)
            spec.executables.forEach { content.resolve(it).toFile().setExecutable(true) }
            val version = reportedVersion(content, app, spec)
                ?: return AppResult.Unavailable(AppUnavailableReason.CHECK_FAILED)
            Files.writeString(content.resolve(VERSION_FILE), app.version)

            failure = AppUnavailableReason.NOT_WRITABLE
            swap(content, directory, previous)
            return AppResult.Ready(directory, version)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return AppResult.Unavailable(failure, e)
        } catch (e: Exception) {
            return AppResult.Unavailable(failure, e)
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
        const val APPS_DIRECTORY = "Apps"

        internal const val VERSION_FILE = ".version"

        private val CHECK_TIMEOUT = Duration.ofSeconds(20)
    }
}
