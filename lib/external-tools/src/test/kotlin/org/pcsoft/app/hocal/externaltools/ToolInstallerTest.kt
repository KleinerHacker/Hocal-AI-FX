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
class ToolInstallerTest {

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

    private fun tool(path: String = "good.zip", content: ByteArray = good, version: String = "1.0"): ExternalTool {
        val download = ToolDownload(
            URI.create("http://127.0.0.1:${server.address.port}/$path"),
            TestArchives.sha256(content),
            ArchiveKind.ZIP,
            listOf("bin/tool"),
        )
        return ExternalTool("Tool", "tool", version, mapOf(ToolPlatform.LINUX_X64 to download), listOf("-version"))
    }

    private fun installer(
        directory: Path = folder,
        platform: ToolPlatform? = ToolPlatform.LINUX_X64,
        idleTimeout: Duration = Duration.ofSeconds(30),
    ) = ToolInstaller(directory, platform, Duration.ofSeconds(10), idleTimeout).apply {
        outputOf = { command -> Files.readString(Path.of(command.first())).takeIf { it != "broken" } }
    }

    private fun reasonOf(result: ToolResult) = (result as ToolResult.Unavailable).reason

    // Nothing but the installation itself may be left below Tools.
    private fun leftovers(): List<String> {
        val tools = folder.resolve("Tools")
        if (Files.notExists(tools)) return emptyList()
        return Files.list(tools).use { paths -> paths.map { it.fileName.toString() }.filter { it != "tool" }.toList() }
    }

    /** Use case: a first start downloads, verifies and unpacks the software and reports every stage. */
    @Test
    fun softwareIsInstalled() {
        val stages = mutableListOf<Pair<ToolStage, Double?>>()

        val result = installer().prepare(tool()) { stage, fraction -> stages.add(stage to fraction) }

        val directory = folder.resolve("Tools/tool")
        assertEquals(ToolResult.Ready(directory, "1.0"), result)
        assertEquals("tool version 1.0", Files.readString(directory.resolve("bin/tool")))
        assertEquals("free", Files.readString(directory.resolve("LICENSE.txt")))
        assertEquals(ToolStage.CHECK, stages.first().first)
        assertEquals(ToolStage.UNPACK, stages.last().first)
        assertTrue(stages.contains(ToolStage.DOWNLOAD to 1.0))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a second start only checks the installation and downloads nothing. */
    @Test
    fun installedSoftwareIsNotDownloadedAgain() {
        installer().prepare(tool())
        served.clear()

        assertTrue(installer().prepare(tool()) is ToolResult.Ready)
        assertTrue(served.isEmpty())
    }

    /** Use case: an update of the application pins another version, which replaces the installed one. */
    @Test
    fun outdatedSoftwareIsReplaced() {
        installer().prepare(tool())
        served.clear()

        val result = installer().prepare(tool("newer.zip", archive("2.0"), "2.0"))

        assertEquals("2.0", (result as ToolResult.Ready).version)
        assertEquals(listOf("/newer.zip"), served)
        assertEquals("2.0", Files.readString(folder.resolve("Tools/tool/.version")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a damaged program is detected at the start and the software is installed anew. */
    @Test
    fun brokenSoftwareIsReplaced() {
        installer().prepare(tool())
        Files.writeString(folder.resolve("Tools/tool/bin/tool"), "damaged")

        assertTrue(installer().prepare(tool()) is ToolResult.Ready)
        assertEquals("tool version 1.0", Files.readString(folder.resolve("Tools/tool/bin/tool")))
    }

    /**
     * Use case: the file that remembers the version names the pinned one, but the program is another one. The program is
     * asked itself, and the software is installed anew.
     */
    @Test
    fun programOfAnotherVersionIsReplaced() {
        installer().prepare(tool())
        Files.writeString(folder.resolve("Tools/tool/bin/tool"), "tool version 0.9")
        served.clear()

        assertEquals("1.0", (installer().prepare(tool()) as ToolResult.Ready).version)
        assertEquals(listOf("/good.zip"), served)
    }

    /**
     * Use case: a program of another version that cannot be replaced, without download or without network, is never
     * usable, although it stays on the disk.
     */
    @Test
    fun anotherVersionIsNeverUsed() {
        installer().prepare(tool())
        Files.writeString(folder.resolve("Tools/tool/bin/tool"), "tool version 0.9")

        val switchedOff = installer().prepare(tool(), download = false)
        assertEquals(ToolUnavailableReason.DOWNLOAD_DISABLED, reasonOf(switchedOff))
        assertEquals(ToolUnavailableReason.DOWNLOAD_FAILED, reasonOf(installer().prepare(tool("missing.zip"))))
        assertTrue(Files.exists(folder.resolve("Tools/tool/bin/tool")))
    }

    /** Use case: a downloaded archive whose programs report another version, or none, is not installed. */
    @Test
    fun downloadOfAnotherVersionIsRefused() {
        assertEquals(ToolUnavailableReason.CHECK_FAILED, reasonOf(installer().prepare(tool(version = "2.0"))))
        val silent = "no version"
        val archive = TestArchives.zip(mapOf("bin/tool" to silent))
        assertEquals(
            ToolUnavailableReason.CHECK_FAILED,
            reasonOf(installer().prepare(tool("silent.zip", archive))),
        )
        assertFalse(Files.exists(folder.resolve("Tools/tool")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a download address that forwards, as those of GitHub do, is followed. */
    @Test
    fun redirectsAreFollowed() {
        assertTrue(installer().prepare(tool("moved.zip")) is ToolResult.Ready)
    }

    /** Use case: a server that refuses, and a connection that breaks in the middle, end without an installation. */
    @Test
    fun failedDownloadsInstallNothing() {
        listOf("missing.zip", "aborted.zip").forEach { path ->
            assertEquals(ToolUnavailableReason.DOWNLOAD_FAILED, reasonOf(installer().prepare(tool(path))), path)
        }
        assertFalse(Files.exists(folder.resolve("Tools/tool")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: a server that stops sending does not keep the start waiting for ever. */
    @Test
    fun stalledDownloadIsEnded() {
        val result = installer(idleTimeout = Duration.ofMillis(500)).prepare(tool("stalled.zip"))

        assertEquals(ToolUnavailableReason.DOWNLOAD_FAILED, reasonOf(result))
    }

    /** Use case: an archive that is not the pinned one is discarded before it is unpacked. */
    @Test
    fun wrongChecksumInstallsNothing() {
        val result = installer().prepare(tool(content = "something else".toByteArray()))

        assertEquals(ToolUnavailableReason.CHECKSUM_MISMATCH, reasonOf(result))
        assertFalse(Files.exists(folder.resolve("Tools/tool")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: an archive that cannot be unpacked and programs that do not run leave the old installation alone. */
    @Test
    fun failedInstallationsKeepTheOldOne() {
        installer().prepare(tool())

        val noArchive = tool("no-archive.zip", "no archive".toByteArray(), "2.0")
        assertEquals(ToolUnavailableReason.UNPACK_FAILED, reasonOf(installer().prepare(noArchive)))
        val broken = tool("broken-program.zip", TestArchives.zip(mapOf("bin/tool" to "broken")), "2.0")
        assertEquals(ToolUnavailableReason.CHECK_FAILED, reasonOf(installer().prepare(broken)))

        assertEquals("1.0", Files.readString(folder.resolve("Tools/tool/.version")))
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: what an interrupted run has left behind is removed by the next one. */
    @Test
    fun leftoversAreRemoved() {
        val tools = Files.createDirectories(folder.resolve("Tools/.tool.staging/bin"))
        Files.writeString(tools.resolve("tool"), "half")
        Files.writeString(folder.resolve("Tools/.tool.download"), "half")

        assertTrue(installer().prepare(tool()) is ToolResult.Ready)
        assertEquals(emptyList<String>(), leftovers())
    }

    /** Use case: on a platform without a download, and with downloads switched off, the reason is told. */
    @Test
    fun missingSoftwareWithoutADownload() {
        assertEquals(ToolUnavailableReason.UNSUPPORTED_PLATFORM, reasonOf(installer(platform = null).prepare(tool())))
        assertEquals(
            ToolUnavailableReason.UNSUPPORTED_PLATFORM,
            reasonOf(installer(platform = ToolPlatform.WINDOWS_X64).prepare(tool())),
        )
        assertEquals(ToolUnavailableReason.DOWNLOAD_DISABLED, reasonOf(installer().prepare(tool(), download = false)))
        assertTrue(served.isEmpty())
    }

    /** Use case: an installation directory that cannot be written is told as such. */
    @Test
    fun unwritableDirectoryIsTold() {
        val file = Files.writeString(folder.resolve("occupied"), "")

        assertEquals(ToolUnavailableReason.NOT_WRITABLE, reasonOf(installer(directory = file).prepare(tool())))
    }
}
