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

import org.pcsoft.app.hocal.externaltools.ToolResult
import org.pcsoft.app.hocal.externaltools.ExternalTool
import org.pcsoft.app.hocal.externaltools.ExternalTools
import org.pcsoft.app.hocal.video.VideoTools
import java.nio.file.Path

/**
 * What became of the downloaded software at the start.
 *
 * @property results the result of every piece of software
 */
data class ExternalToolsState(val results: Map<ExternalTool, ToolResult>) {
    /**
     * The folder [tool] is installed in, or `null` if it cannot be used. It is only told if the programs have reported
     * the pinned version, so nothing is ever run with another one.
     */
    fun directoryOf(tool: ExternalTool): Path? =
        (results[tool] as? ToolResult.Ready)?.takeIf { it.version == tool.version }?.directory

    /** The folder of the programs of FFmpeg of the pinned version, or `null` if there is none. */
    val videoPrograms: Path?
        get() = directoryOf(ExternalTools.FFMPEG)?.resolve(ExternalTools.FFMPEG_PROGRAMS)

    /** The calls to FFmpeg of the pinned version, or `null` if there is none. */
    val videoTools: VideoTools?
        get() = videoPrograms?.let(::VideoTools)

    /** Whether there is an FFmpeg of the pinned version for the video functions. */
    val videoAvailable: Boolean
        get() = videoTools != null
}
