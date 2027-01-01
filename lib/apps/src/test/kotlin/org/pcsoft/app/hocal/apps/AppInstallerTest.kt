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

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.InetSocketAddress
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Tests of the installation against a server on this machine. The programs are text files that hold what they would
 * write; one fails if that is `broken`, because a real program cannot be made for every platform.
 */
class AppInstallerTest {

    @TempDir
    lateinit var folder: Path

    private lateinit var server: HttpServer

    private val served = mutableListOf<String>()
    private val stall = CountDownLatch(1)
    private val good = archive("1.0")

    private fun archive(version: String) =
        TestArchives.zip(mapOf("tool-1.0/bin/tool" to "tool version $version", "tool-1.0/LICENSE.txt" to "free"))

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newCachedThreadPool { Thread(it).apply { isDaemon = true } }
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            synchronized(served) { served.add(path) }
            val content = when (path) {
                "/good.zip" -> good
                "/newer.zip" -> archive("2.0")
                "/silent.zip" -> TestArchives.zip(mapOf("bin/tool" to "no version"))
                "/broken-program.zip" -> TestArchives.zip(mapOf("bin/tool" to "broken"))
                "/no-archive.zip" -> "no archive".toByteArray()
                else -> null
            }
            when {
                path == "/moved.zip" -> {
                    exchange.responseHeaders.add("Location", "/good.zip")
                    exchange.sendResponseHeaders(302, -1)
                }
                path == "/aborted.zip" -> {
                    exchange.sendResponseHeaders(200, good.size.toLong())
                    exchange.responseBody.write(good, 0, good.size / 2)
                    exchange.responseBody.flush()
                }
                path == "/stalled.zip" -> {
                    exchange.sendResponseHeaders(200, good.size.toLong())
                    exchange.responseBody.write(good, 0, good.size / 2)
                    exchange.responseBody.flush()
                    stall.await(30, TimeUnit.SECONDS)
                }
                content == null -> exchange.sendResponseHeaders(404, -1)
                else -> {
                    exchange.sendResponseHeaders(200, content.size.toLong())
                    exchange.responseBody.write(content)
                }
            }
            exchange.close()
        }
        server.start()
    }

    @AfterEach
    fun stopServer() {
        stall.countDown()
        server.stop(0)
    }

    private fun app(path: String = "good.zip", content: ByteArray = good, version: String = "1.0"): ExternalApp {
        val download = AppDownload(
            URI.create("http://127.0.0.1:${server.address.port}/$path"),
            TestArchives.sha256(content),
            ArchiveKind.ZIP,
            listOf("bin/tool"),
        )
        return ExternalApp("Tool", "tool", version, mapOf(AppPlatform.LINUX_X64 to download), listOf("-version"))
    }

    private fun installer(
        directory: Path = folder,
        platform: AppPlatform? = AppPlatform.LINUX_X64,
        idleTimeout: Duration = Duration.ofSeconds(30),
    ) = AppInstaller(directory, platform, Duration.ofSeconds(10), idleTimeout).apply {
        outputOf = { command -> Files.readString(Path.of(command.first())).takeIf { it != "broken" } }
    }

    private fun reasonOf(result: AppResult) = (result as AppResult.Unavailable).reason

    // Nothing but the installation itself may be left below Apps.
    private fun leftovers(): List<String> {
        val apps = folder.resolve("Apps")
        if (Files.notExists(apps)) return emptyList()
        return Files.list(apps).use { paths -> paths.map { it.fileName.toString() }.filter { it != "tool" }.toList() }
    }

    /** Use case: a first start downloads, verifies and unpacks the software and reports every stage. */
    @Test
    fun softwareIsInstalled() {
        val stages = mutableListOf<Pair<AppStage, Double?>>()

        val result = installer().prepare(app()) { stage, fraction -> stages.add(stage to fraction) }

        val directory = folder.resolve("Apps/tool")
        assertEquals(AppResult.Ready(directory, "1.0"), result)
        assertEquals("tool version 1.0", Files.readString(directory.resolve("bin/tool")))
        assertEquals("free", Files.readString(directory.resolve("LICENSE.txt")))
        assertEquals(AppStage.CHECK, stages.first().first)
        assertEquals(AppStage.UNPACK, stages.last().first)
        assertTrue(stages.contains(AppStage.DOWNLOAD to 1.0))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a second start only checks the installation and downloads nothing. */
    @Test
    fun installedSoftwareIsNotDownloadedAgain() {
        installer().prepare(app())
        served.clear()

        assertTrue(installer().prepare(app()) is AppResult.Ready)
        assertTrue(served.isEmpty())
    }

    /** Use case: an update of the application pins another version, which replaces the installed one. */
    @Test
    fun outdatedSoftwareIsReplaced() {
        installer().prepare(app())
        served.clear()

        val result = installer().prepare(app("newer.zip", archive("2.0"), "2.0"))

        assertEquals("2.0", (result as AppResult.Ready).version)
        assertEquals(listOf("/newer.zip"), served)
        assertEquals("2.0", Files.readString(folder.resolve("Apps/tool/.version")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a damaged program is detected at the start and the software is installed anew. */
    @Test
    fun brokenSoftwareIsReplaced() {
        installer().prepare(app())
        Files.writeString(folder.resolve("Apps/tool/bin/tool"), "damaged")

        assertTrue(installer().prepare(app()) is AppResult.Ready)
        assertEquals("tool version 1.0", Files.readString(folder.resolve("Apps/tool/bin/tool")))
    }

    /**
     * Use case: the file that remembers the version names the pinned one, but the program is another one. The program is
     * asked itself, and the software is installed anew.
     */
    @Test
    fun programOfAnotherVersionIsReplaced() {
        installer().prepare(app())
        Files.writeString(folder.resolve("Apps/tool/bin/tool"), "tool version 0.9")
        served.clear()

        assertEquals("1.0", (installer().prepare(app()) as AppResult.Ready).version)
        assertEquals(listOf("/good.zip"), served)
    }

    /**
     * Use case: a program of another version that cannot be replaced, without download or without network, is never
     * usable, although it stays on the disk.
     */
    @Test
    fun anotherVersionIsNeverUsed() {
        installer().prepare(app())
        Files.writeString(folder.resolve("Apps/tool/bin/tool"), "tool version 0.9")

        val switchedOff = installer().prepare(app(), download = false)
        assertEquals(AppUnavailableReason.DOWNLOAD_DISABLED, reasonOf(switchedOff))
        assertEquals(AppUnavailableReason.DOWNLOAD_FAILED, reasonOf(installer().prepare(app("missing.zip"))))
        assertTrue(Files.exists(folder.resolve("Apps/tool/bin/tool")))
    }

    /** Use case: a downloaded archive whose programs report another version, or none, is not installed. */
    @Test
    fun downloadOfAnotherVersionIsRefused() {
        assertEquals(AppUnavailableReason.CHECK_FAILED, reasonOf(installer().prepare(app(version = "2.0"))))
        val silent = "no version"
        val archive = TestArchives.zip(mapOf("bin/tool" to silent))
        assertEquals(
            AppUnavailableReason.CHECK_FAILED,
            reasonOf(installer().prepare(app("silent.zip", archive))),
        )
        assertFalse(Files.exists(folder.resolve("Apps/tool")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a download address that forwards, as those of GitHub do, is followed. */
    @Test
    fun redirectsAreFollowed() {
        assertTrue(installer().prepare(app("moved.zip")) is AppResult.Ready)
    }

    /** Use case: a server that refuses, and a connection that breaks in the middle, end without an installation. */
    @Test
    fun failedDownloadsInstallNothing() {
        listOf("missing.zip", "aborted.zip").forEach { path ->
            assertEquals(AppUnavailableReason.DOWNLOAD_FAILED, reasonOf(installer().prepare(app(path))), path)
        }
        assertFalse(Files.exists(folder.resolve("Apps/tool")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a server that stops sending does not keep the start waiting for ever. */
    @Test
    fun stalledDownloadIsEnded() {
        val result = installer(idleTimeout = Duration.ofMillis(500)).prepare(app("stalled.zip"))

        assertEquals(AppUnavailableReason.DOWNLOAD_FAILED, reasonOf(result))
    }

    /** Use case: an archive that is not the pinned one is discarded before it is unpacked. */
    @Test
    fun wrongChecksumInstallsNothing() {
        val result = installer().prepare(app(content = "something else".toByteArray()))

        assertEquals(AppUnavailableReason.CHECKSUM_MISMATCH, reasonOf(result))
        assertFalse(Files.exists(folder.resolve("Apps/tool")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: an archive that cannot be unpacked and programs that do not run leave the old installation alone. */
    @Test
    fun failedInstallationsKeepTheOldOne() {
        installer().prepare(app())

        val noArchive = app("no-archive.zip", "no archive".toByteArray(), "2.0")
        assertEquals(AppUnavailableReason.UNPACK_FAILED, reasonOf(installer().prepare(noArchive)))
        val broken = app("broken-program.zip", TestArchives.zip(mapOf("bin/tool" to "broken")), "2.0")
        assertEquals(AppUnavailableReason.CHECK_FAILED, reasonOf(installer().prepare(broken)))

        assertEquals("1.0", Files.readString(folder.resolve("Apps/tool/.version")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: what an interrupted run has left behind is removed by the next one. */
    @Test
    fun leftoversAreRemoved() {
        val apps = Files.createDirectories(folder.resolve("Apps/.tool.staging/bin"))
        Files.writeString(apps.resolve("tool"), "half")
        Files.writeString(folder.resolve("Apps/.tool.download"), "half")

        assertTrue(installer().prepare(app()) is AppResult.Ready)
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: on a platform without a download, and with downloads switched off, the reason is told. */
    @Test
    fun missingSoftwareWithoutADownload() {
        assertEquals(AppUnavailableReason.UNSUPPORTED_PLATFORM, reasonOf(installer(platform = null).prepare(app())))
        assertEquals(
            AppUnavailableReason.UNSUPPORTED_PLATFORM,
            reasonOf(installer(platform = AppPlatform.WINDOWS_X64).prepare(app())),
        )
        assertEquals(AppUnavailableReason.DOWNLOAD_DISABLED, reasonOf(installer().prepare(app(), download = false)))
        assertTrue(served.isEmpty())
    }

    /** Use case: an installation directory that cannot be written is told as such. */
    @Test
    fun unwritableDirectoryIsTold() {
        val file = Files.writeString(folder.resolve("occupied"), "")

        assertEquals(AppUnavailableReason.NOT_WRITABLE, reasonOf(installer(directory = file).prepare(app())))
    }
}
