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

package org.pcsoft.app.hocal.video

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * Tests of probing with a real FFmpeg, which also makes the files. The environment variable `HOCAL_FFMPEG_DIRECTORY`
 * names the folder of its programs; without it the tests are skipped, unless `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
class VideoToolsTest {

    @TempDir
    lateinit var folder: Path

    private fun programs(): Path {
        val directory = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") {
            checkNotNull(directory) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        }
        assumeTrue(directory != null, "No FFmpeg")
        return Path.of(directory!!)
    }

    // Lets FFmpeg write [name] from the given arguments.
    private fun make(name: String, vararg arguments: String): Path {
        val file = folder.resolve(name)
        val command = listOf(programs().resolve("ffmpeg").toString(), "-v", "error") + arguments + file.toString()
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $name" }
        return file
    }

    private fun picture(rate: Int = 10) = arrayOf("-f", "lavfi", "-i", "testsrc=size=64x48:rate=$rate")

    private val sound = arrayOf("-f", "lavfi", "-i", "sine=frequency=440")

    private fun probe(file: Path) = VideoTools(programs()).probe(file)

    /** Use case: a video with sound tells its size, length, frame rate and sound track. */
    @Test
    fun videoWithSound() {
        val file = make("video.mp4", *picture(), *sound, "-t", "1", "-c:v", "mpeg4", "-c:a", "aac")

        val probe = probe(file)

        assertEquals(VideoPictureKind.MOVING, probe.pictureKind)
        assertEquals(VideoResolution(64, 48), probe.resolution)
        assertEquals(10.0, probe.frameRate!!, 0.5)
        assertTrue(probe.duration!! > Duration.ofMillis(900) && probe.duration!! < Duration.ofMillis(1200))
        assertTrue(probe.hasSound)
    }

    /** Use case: a video without sound. */
    @Test
    fun videoWithoutSound() {
        val probe = probe(make("silent.mkv", *picture(), "-t", "1", "-c:v", "mpeg4"))

        assertEquals(VideoPictureKind.MOVING, probe.pictureKind)
        assertFalse(probe.hasSound)
    }

    /** Use case: a single picture is no video. */
    @Test
    fun singlePicture() {
        val probe = probe(make("still.png", *picture(), "-frames:v", "1"))

        assertEquals(VideoPictureKind.STILL, probe.pictureKind)
        assertEquals(VideoResolution(64, 48), probe.resolution)
    }

    /** Use case: a sound file has no picture. */
    @Test
    fun soundOnly() {
        val probe = probe(make("sound.wav", *sound, "-t", "1"))

        assertEquals(VideoPictureKind.NONE, probe.pictureKind)
        assertEquals(null, probe.resolution)
        assertTrue(probe.hasSound)
    }

    /** Use case: a sound file with a cover picture is told apart from a video. */
    @Test
    fun soundWithCover() {
        val cover = make("cover.png", *picture(), "-frames:v", "1")
        val file = make(
            "song.mp3", *sound, "-i", cover.toString(), "-map", "0", "-map", "1", "-t", "1", "-c:a", "libmp3lame",
            "-c:v", "copy", "-id3v2_version", "3", "-disposition:v", "attached_pic",
        )

        val probe = probe(file)

        assertEquals(VideoPictureKind.COVER, probe.pictureKind)
        assertTrue(probe.hasSound)
    }

    /**
     * Use case: content that is not a file is probed over the local server; FFmpeg seeks in it, here to the index at
     * the end of an MP4.
     */
    @Test
    fun contentSource() {
        val file = make("content.mp4", *picture(), *sound, "-t", "1", "-c:v", "mpeg4", "-c:a", "aac")
        val content = object : ContentSource {
            override val size: Long = Files.size(file)

            override fun open(): SeekableByteChannel = FileChannel.open(file, StandardOpenOption.READ)
        }

        val probe = VideoTools(programs()).probe(content)

        assertEquals(VideoPictureKind.MOVING, probe.pictureKind)
        assertEquals(VideoResolution(64, 48), probe.resolution)
        assertTrue(probe.hasSound)
    }

    /** Use case: a file FFmpeg cannot read fails with what FFmpeg says about it. */
    @Test
    fun unreadableFile() {
        programs()
        val file = Files.writeString(folder.resolve("broken.mp4"), "no video")

        val failure = assertThrows(VideoToolException::class.java) { probe(file) }

        assertTrue(failure.processOutput.isNotEmpty())
    }

    /** Use case: a folder without FFmpeg is told as a failure. */
    @Test
    fun missingProgram() {
        assertThrows(VideoToolException::class.java) {
            VideoTools(folder).probe(folder.resolve("video.mp4"))
        }
    }
}
