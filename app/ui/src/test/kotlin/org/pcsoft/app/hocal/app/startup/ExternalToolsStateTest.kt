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

package org.pcsoft.app.hocal.app.startup

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.externaltools.ToolResult
import org.pcsoft.app.hocal.externaltools.ToolUnavailableReason
import org.pcsoft.app.hocal.externaltools.ExternalTools
import java.nio.file.Path

/** Tests of what the start tells about the downloaded software. */
class ExternalToolsStateTest {

    private val ffmpeg = ExternalTools.FFMPEG
    private val directory = Path.of("Tools", "ffmpeg")

    private fun state(result: ToolResult) = ExternalToolsState(mapOf(ffmpeg to result))

    /** Use case: an FFmpeg of the pinned version is used for the video functions. */
    @Test
    fun pinnedVersionIsUsable() {
        val state = state(ToolResult.Ready(directory, ffmpeg.version))

        assertTrue(state.videoAvailable)
        assertEquals(directory, state.directoryOf(ffmpeg))
    }

    /**
     * Use case: the calls to FFmpeg are offered for the pinned version only and use the programs in the folder "bin"
     * of the installation.
     */
    @Test
    fun videoToolsNeedThePinnedVersion() {
        val ready = state(ToolResult.Ready(directory, ffmpeg.version))
        assertEquals(directory.resolve("bin"), ready.videoPrograms)
        assertNotNull(ready.videoTools)

        val other = state(ToolResult.Ready(directory, "n7.0"))
        assertNull(other.videoPrograms)
        assertNull(other.videoTools)
    }

    /** Use case: an FFmpeg of another version is never used, not even with a folder. */
    @Test
    fun anotherVersionIsNotUsable() {
        val state = state(ToolResult.Ready(directory, "n7.0"))

        assertFalse(state.videoAvailable)
        assertNull(state.directoryOf(ffmpeg))
    }

    /** Use case: without FFmpeg, and without any result, there are no video functions. */
    @Test
    fun missingSoftwareIsNotUsable() {
        assertFalse(state(ToolResult.Unavailable(ToolUnavailableReason.DOWNLOAD_FAILED)).videoAvailable)
        assertFalse(ExternalToolsState(emptyMap()).videoAvailable)
    }
}
