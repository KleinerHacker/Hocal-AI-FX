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
import java.io.IOException
import java.io.InputStream
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Tests of cutting with a real FFmpeg, which also makes the videos. The environment variable `HOCAL_FFMPEG_DIRECTORY`
 * names the folder of its programs; without it the tests are skipped, unless `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
class VideoTrimTest {

    /** Directory of the test; the videos live below it. */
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

    private fun run(vararg arguments: String): ByteArray {
        val command = listOf(programs().resolve("ffmpeg").toString(), "-v", "error") + arguments
        val process = ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        val output = process.inputStream.readAllBytes()
        check(process.waitFor(120, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg failed: $command" }
        return output
    }

    private fun make(name: String, vararg arguments: String): Path =
        folder.resolve(name).also { run(*arguments, it.toString()) }

    // 10 pictures per second, 2 seconds, without sound.
    private fun silentVideo(): Path =
        make("silent.mp4", "-f", "lavfi", "-i", "testsrc=size=64x48:rate=10", "-t", "2", "-c:v", "mpeg4")

    private fun content(file: Path) = object : ContentSource {
        override val size: Long = Files.size(file)

        override fun open(): SeekableByteChannel = FileChannel.open(file, StandardOpenOption.READ)
    }

    private fun trim(file: Path, start: Long, end: Long): Path {
        val result = folder.resolve("cut-$start-$end.mp4")
        VideoTools(programs()).trim(content(file), VideoRange(millis(start), millis(end))) {
            Files.copy(it, result, StandardCopyOption.REPLACE_EXISTING)
        }
        return result
    }

    private fun probe(file: Path) = VideoTools(programs()).probe(content(file))

    private fun millis(value: Long): Duration = Duration.ofMillis(value)

    private fun assertLength(expected: Long, probe: VideoProbe) {
        val actual = checkNotNull(probe.duration) { "The cut video tells no length" }
        assertTrue(actual.minus(millis(expected)).abs() <= millis(150)) { "Length $actual instead of $expected ms" }
    }

    /** Use case: many pictures with sound are cut; the result is a video of that length with its size and sound. */
    @Test
    fun `cuts a video with sound`() {
        val video = make(
            "sound.mp4", "-f", "lavfi", "-i", "testsrc=size=64x48:rate=10", "-f", "lavfi", "-i",
            "sine=sample_rate=44100", "-t", "2", "-c:v", "mpeg4", "-c:a", "aac",
        )

        val probe = probe(trim(video, 500, 1500))

        assertEquals(VideoPictureKind.MOVING, probe.pictureKind)
        assertEquals(VideoResolution(64, 48), probe.resolution)
        assertEquals(10.0, checkNotNull(probe.frameRate), 0.5)
        assertTrue(probe.hasSound)
        assertLength(1000, probe)
    }

    /** Use case: a video without sound stays without. */
    @Test
    fun `cuts a video without sound`() {
        val probe = probe(trim(silentVideo(), 0, 2000))

        assertEquals(VideoPictureKind.MOVING, probe.pictureKind)
        assertFalse(probe.hasSound)
        assertLength(2000, probe)
    }

    /** Use case: the cut begins with exactly the marked picture, not with the key frame before it. */
    @Test
    fun `cuts exactly at the start`() {
        val video = make(
            "colors.mp4", "-f", "lavfi", "-i", "color=c=red:size=64x48:rate=10:duration=1.5", "-f", "lavfi", "-i",
            "color=c=blue:size=64x48:rate=10:duration=1.5", "-filter_complex", "concat=n=2:v=1", "-c:v", "mpeg4",
        )

        val result = trim(video, 1500, 2500)
        val pixel = run("-i", result.toString(), "-frames:v", "1", "-f", "rawvideo", "-pix_fmt", "rgb24", "pipe:1")

        assertTrue((pixel[2].toInt() and 0xFF) > 200) { "The first picture is not blue" }
        assertTrue((pixel[0].toInt() and 0xFF) < 60) { "The first picture is not blue" }
    }

    /** Use case: a range of a single picture, also one at the very end, still gives a video. */
    @Test
    fun `a single picture still gives a video`() {
        val video = silentVideo()

        listOf(trim(video, 1000, 1050), trim(video, 1990, 2000)).forEach { result ->
            val probe = probe(result)
            assertEquals(VideoPictureKind.MOVING, probe.pictureKind)
            assertLength(200, probe)
        }
    }

    /** Use case: pictures of an odd size lose one pixel. */
    @Test
    fun `cuts a video of an odd size`() {
        val video = make(
            "odd.mkv", "-f", "lavfi", "-i", "testsrc=size=65x49:rate=10", "-t", "1", "-c:v", "ffv1",
            "-pix_fmt", "yuv444p",
        )

        assertEquals(VideoResolution(64, 48), probe(trim(video, 0, 500)).resolution)
    }

    /** Use case: content that is no video is refused. */
    @Test
    fun `refuses content that is no video`() {
        val broken = Files.write(folder.resolve("broken.mp4"), ByteArray(4000) { (it % 251).toByte() })

        assertThrows(VideoToolException::class.java) { trim(broken, 0, 500) }
    }

    /** Use case: whoever reads the result fails; the failure arrives at the caller and FFmpeg is stopped. */
    @Test
    fun `passes on the failure of the reader`() {
        val video = silentVideo()

        val failure = assertThrows(IOException::class.java) {
            VideoTools(programs()).trim(content(video), VideoRange(Duration.ZERO, millis(1000))) {
                throw IOException("Full")
            }
        }

        assertEquals("Full", failure.message)
        awaitNoProcess()
    }

    /** Use case: the cutting thread is interrupted; the call ends with it and FFmpeg is stopped. */
    @Test
    fun `an interrupt stops the cut`() {
        val video = make("long.mp4", "-f", "lavfi", "-i", "testsrc=size=640x360:rate=25", "-t", "60", "-c:v", "mpeg4")
        val reading = CountDownLatch(1)
        val failure = AtomicReference<Throwable>()
        // Reads slowly, so FFmpeg is still at work when the interrupt comes.
        fun slowly(input: InputStream) {
            val buffer = ByteArray(1024)
            while (input.read(buffer) >= 0) {
                reading.countDown()
                Thread.sleep(20)
            }
        }
        val caller = thread {
            failure.set(
                runCatching {
                    VideoTools(programs()).trim(content(video), VideoRange(Duration.ZERO, millis(60_000)), ::slowly)
                }.exceptionOrNull(),
            )
        }
        assertTrue(reading.await(60, TimeUnit.SECONDS))

        caller.interrupt()
        caller.join(TimeUnit.SECONDS.toMillis(60))

        assertFalse(caller.isAlive)
        assertTrue(failure.get() is InterruptedException) { "Ended with ${failure.get()}" }
        awaitNoProcess()
    }

    private fun awaitNoProcess() {
        fun running() = ProcessHandle.current().descendants()
            .anyMatch { it.isAlive && it.info().command().orElse("").contains("ff") }
        repeat(1000) {
            if (!running()) return
            Thread.sleep(10)
        }
        assertFalse(running()) { "A process of FFmpeg is left" }
    }
}
