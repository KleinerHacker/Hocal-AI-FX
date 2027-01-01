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

package org.pcsoft.app.hocal.app.ui

import org.junit.jupiter.api.Assumptions.assumeTrue
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * The real FFmpeg of the tests with videos. The environment variable `HOCAL_FFMPEG_DIRECTORY` names the folder of its
 * programs; without it such a test is skipped, unless `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
object VideoSupport {

    /** The folder of the programs of FFmpeg; skips the test without one. */
    fun programs(): Path {
        val folder = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") checkNotNull(folder) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        assumeTrue(folder != null, "No FFmpeg")
        return Path.of(folder!!)
    }

    /**
     * Lets FFmpeg of [programs] write a video without sound into the file [name] of [directory].
     *
     * @param seconds how long it plays
     * @param size its pictures, width times height, like `64x48`
     * @param rate number of pictures per second
     */
    fun video(
        programs: Path,
        directory: Path,
        name: String,
        seconds: Int = 1,
        size: String = "64x48",
        rate: Int = 10,
    ): Path {
        val file = directory.resolve(name)
        val command = listOf(
            programs.resolve("ffmpeg").toString(), "-v", "error", "-f", "lavfi", "-i", "testsrc=size=$size:rate=$rate",
            "-t", "$seconds", "-c:v", "mpeg4", file.toString(),
        )
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $name" }
        return file
    }
}
