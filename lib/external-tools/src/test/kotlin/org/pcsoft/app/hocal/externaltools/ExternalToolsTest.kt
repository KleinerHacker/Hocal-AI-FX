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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Duration

/** Tests of the definitions of the software and of the platforms. */
class ExternalToolsTest {

    /** Use case: every software has a pinned download with a checksum and programs for every platform. */
    @Test
    fun definitionsAreComplete() {
        ExternalTools.all.forEach { tool ->
            assertEquals(ToolPlatform.entries.toSet(), tool.downloads.keys, tool.name)
            tool.downloads.values.forEach {
                assertEquals("https", it.url.scheme)
                assertTrue(Regex("[0-9a-f]{64}").matches(it.sha256), it.sha256)
                assertTrue(it.executables.isNotEmpty())
            }
        }
    }

    /** Use case: the platforms of the releases are recognized, others are not supported. */
    @Test
    fun platformsAreRecognized() {
        assertEquals(ToolPlatform.LINUX_X64, ToolPlatform.of("Linux", "amd64"))
        assertEquals(ToolPlatform.WINDOWS_X64, ToolPlatform.of("Windows 11", "amd64"))
        assertEquals(ToolPlatform.LINUX_X64, ToolPlatform.of("Linux", "x86_64"))
        assertNull(ToolPlatform.of("Mac OS X", "x86_64"))
        assertNull(ToolPlatform.of("Linux", "aarch64"))
    }

    /**
     * Use case: the real FFmpeg writes its version in the form the definition reads, and it is the pinned one. The
     * environment variable `HOCAL_FFMPEG_DIRECTORY` names the folder of its programs; without it the test is skipped,
     * unless `HOCAL_FFMPEG_REQUIRED` is `true`.
     */
    @Test
    fun ffmpegReportsThePinnedVersion() {
        val directory = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") {
            checkNotNull(directory) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        }
        assumeTrue(directory != null, "No FFmpeg")
        val tool = ExternalTools.FFMPEG

        listOf("ffmpeg", "ffprobe").forEach { program ->
            val command = listOf(Path.of(directory!!).resolve(program).toString()) + tool.checkArguments
            val output = checkNotNull(Processes.output(command, Duration.ofSeconds(30))) { "$program fails" }

            assertEquals(tool.version, Regex(tool.versionPattern).find(output)?.groupValues?.get(1), program)
        }
    }
}
