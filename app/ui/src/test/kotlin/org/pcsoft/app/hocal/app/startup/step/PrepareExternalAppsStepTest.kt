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

package org.pcsoft.app.hocal.app.startup.step

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.startup.ExternalAppsState
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.apps.AppDownload
import org.pcsoft.app.hocal.apps.AppInstaller
import org.pcsoft.app.hocal.apps.AppPlatform
import org.pcsoft.app.hocal.apps.AppResult
import org.pcsoft.app.hocal.apps.AppUnavailableReason
import org.pcsoft.app.hocal.apps.ArchiveKind
import org.pcsoft.app.hocal.apps.ExternalApp
import java.net.ServerSocket
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path

/** Tests of the step that prepares the downloaded software; nothing leaves the machine. */
class PrepareExternalAppsStepTest {

    @TempDir
    lateinit var folder: Path

    // A port that was free a moment ago and that nothing listens at: the same as a machine without network.
    private fun unreachable(): ExternalApp {
        val port = ServerSocket(0).use { it.localPort }
        val download = AppDownload(
            URI.create("http://127.0.0.1:$port/tool.zip"),
            "0".repeat(64),
            ArchiveKind.ZIP,
            listOf("bin/tool"),
        )
        return ExternalApp("Tool", "tool", "1.0", AppPlatform.entries.associateWith { download }, listOf("-version"))
    }

    private fun run(installDirectory: Path, app: ExternalApp, download: Boolean): AppResult {
        val context = StartupContext()
        val installer = AppInstaller(installDirectory, AppPlatform.LINUX_X64)
        PrepareExternalAppsStep(installer, listOf(app), download).run(context)
        val state = context.get<ExternalAppsState>()
        assertNull(state.directoryOf(app))
        assertFalse(state.videoAvailable)
        return state.results.getValue(app)
    }

    private fun reasonOf(result: AppResult) = (result as AppResult.Unavailable).reason

    /** Use case: without network the start goes on and tells that the software could not be downloaded. */
    @Test
    fun startGoesOnWithoutNetwork() {
        assertEquals(AppUnavailableReason.DOWNLOAD_FAILED, reasonOf(run(folder, unreachable(), true)))
    }

    /** Use case: in an installation directory that cannot be written the start goes on as well. */
    @Test
    fun startGoesOnInAReadOnlyDirectory() {
        // Nothing can be created below a file, whoever runs the test.
        val file = Files.writeString(folder.resolve("occupied"), "")

        assertEquals(AppUnavailableReason.NOT_WRITABLE, reasonOf(run(file, unreachable(), true)))
    }

    /** Use case: with downloads switched off, as for tests and demos, nothing is downloaded. */
    @Test
    fun nothingIsDownloadedWhenSwitchedOff() {
        assertEquals(AppUnavailableReason.DOWNLOAD_DISABLED, reasonOf(run(folder, unreachable(), false)))
        assertTrue(Files.notExists(folder.resolve("Apps")))
    }

    /** Use case: the application has the text of every stage the step can report. */
    @Test
    fun everyStageHasItsText() {
        val bundle = java.util.ResourceBundle.getBundle("messages/bundle")

        listOf("check", "download", "unpack").forEach {
            assertTrue(bundle.containsKey("window.splash.step.apps.$it"), it)
        }
    }
}
