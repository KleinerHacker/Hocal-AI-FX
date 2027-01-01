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

import java.net.URI

/** The software of the application. */
object ExternalTools {
    /** The folder of the programs within the folder of [FFMPEG]. */
    const val FFMPEG_PROGRAMS = "bin"

    // The last build of a month is kept for two years by the publisher; the pin has to be moved before it expires.
    private const val FFMPEG_RELEASE =
        "https://github.com/BtbN/FFmpeg-Builds/releases/download/autobuild-2026-12-31-12-43/ffmpeg-n8.1.4-54-gc9f829d653"

    /** FFmpeg and ffprobe as LGPL build of BtbN/FFmpeg-Builds. */
    val FFMPEG = ExternalTool(
        name = "FFmpeg",
        folderName = "ffmpeg",
        version = "n8.1.4-54-gc9f829d653-20261231",
        downloads = mapOf(
            ToolPlatform.LINUX_X64 to ToolDownload(
                url = URI.create("$FFMPEG_RELEASE-linux64-lgpl-8.1.tar.xz"),
                sha256 = "935863fe4aa505d11892c08e390f50d73072487528ecaede0d11d03d48311d7b",
                archive = ArchiveKind.TAR_XZ,
                executables = listOf("$FFMPEG_PROGRAMS/ffmpeg", "$FFMPEG_PROGRAMS/ffprobe"),
            ),
            ToolPlatform.WINDOWS_X64 to ToolDownload(
                url = URI.create("$FFMPEG_RELEASE-win64-lgpl-8.1.zip"),
                sha256 = "9b5ca5410a48a9c43db0eb87b39caf9256651d088aa63cb5fa4fc2dfa91391a2",
                archive = ArchiveKind.ZIP,
                executables = listOf("$FFMPEG_PROGRAMS/ffmpeg.exe", "$FFMPEG_PROGRAMS/ffprobe.exe"),
            ),
        ),
        checkArguments = listOf("-version"),
    )

    /** Every piece of software the application installs at its start. */
    val all: List<ExternalTool> = listOf(FFMPEG)
}
