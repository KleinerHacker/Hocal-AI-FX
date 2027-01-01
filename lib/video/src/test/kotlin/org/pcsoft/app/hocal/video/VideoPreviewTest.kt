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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Tests of the previews of [VideoTools] with a real FFmpeg, which also makes the videos. The environment variable
 * `HOCAL_FFMPEG_DIRECTORY` names the folder of its programs; without it the tests are skipped, unless
 * `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
class VideoPreviewTest {

    /** Directory of the test; the videos live below it. */
    @TempDir
    lateinit var folder: Path

    private val box = VideoResolution(256, 72)

    private fun programs(): Path {
        val directory = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") {
            checkNotNull(directory) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        }
        assumeTrue(directory != null, "No FFmpeg")
        return Path.of(directory!!)
    }

    private fun make(name: String, vararg arguments: String): Path {
        val file = folder.resolve(name)
        val command = listOf(programs().resolve("ffmpeg").toString(), "-v", "error") + arguments + file.toString()
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(120, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $name" }
        return file
    }

    private fun video(name: String, size: String, rate: Int, seconds: Int): Path =
        make(name, "-f", "lavfi", "-i", "testsrc=size=$size:rate=$rate", "-t", "$seconds", "-c:v", "mpeg4")

    private fun content(file: Path) = object : ContentSource {
        override val size: Long = Files.size(file)

        override fun open(): SeekableByteChannel = FileChannel.open(file, StandardOpenOption.READ)
    }

    private fun preview(file: Path, maxSize: Int = MAX_SIZE): ByteArray =
        VideoTools(programs()).preview(content(file), box, maxSize)

    // What the chunks of a WebP say.
    private class WebP(bytes: ByteArray) {
        var width = 0
        var height = 0
        var loops = -1
        val durations = ArrayList<Int>()

        // The encoded picture of every frame, to tell them apart.
        val pictures = ArrayList<List<Byte>>()

        init {
            val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals("RIFF", String(bytes, 0, 4))
            assertEquals(bytes.size - 8, data.getInt(4))
            assertEquals("WEBP", String(bytes, 8, 4))
            var position = 12
            while (position < bytes.size) {
                val size = data.getInt(position + 4)
                val body = position + 8
                when (String(bytes, position, 4)) {
                    "VP8X" -> {
                        width = (data.getInt(body + 4) and 0xFFFFFF) + 1
                        height = (data.getInt(body + 6) ushr 8) + 1
                    }
                    "ANIM" -> loops = data.getShort(body + 4).toInt()
                    "ANMF" -> {
                        durations += data.getInt(body + 12) and 0xFFFFFF
                        // Behind position, size, duration and flags.
                        pictures += bytes.copyOfRange(body + 16, body + size).toList()
                    }
                }
                position = body + size + (size and 1)
            }
        }
    }

    /**
     * Use case: a longer video with sound becomes a silent animation of 40 pictures at 8 per second that loops forever,
     * scaled into the box.
     */
    @Test
    fun `a long video gets forty pictures`() {
        val file = make(
            "video.mp4", "-f", "lavfi", "-i", "testsrc=size=640x360:rate=10", "-f", "lavfi", "-i", "sine", "-t", "10",
            "-c:v", "mpeg4", "-c:a", "aac",
        )

        val preview = WebP(preview(file))

        assertEquals(List(40) { 125 }, preview.durations)
        assertEquals(0, preview.loops)
        assertEquals(128 to 72, preview.width to preview.height)
    }

    /** Use case: a very long video gets as many pictures as a long one. */
    @Test
    fun `a very long video gets forty pictures`() {
        val preview = WebP(preview(video("long.mp4", "64x48", 1, 600)))

        assertEquals(40, preview.durations.size)
    }

    /** Use case: a video with fewer pictures than the preview gives all of them, and nothing is enlarged. */
    @Test
    fun `a short video gives all its pictures`() {
        val preview = WebP(preview(video("short.mp4", "64x48", 12, 1)))

        assertEquals(12, preview.durations.size)
        assertEquals(64 to 48, preview.width to preview.height)
    }

    private fun videoOf(name: String, pictures: Int): Path = make(
        name, "-f", "lavfi", "-i", "testsrc=size=64x48:rate=10", "-frames:v", "$pictures", "-c:v", "mpeg4",
    )

    /**
     * Use case: videos of one picture and of several, up to and beyond the number of pictures of a preview. One picture
     * is shown twice, so it is an animation as well; up to forty every picture is taken; of more, forty are taken from
     * different positions.
     */
    @ParameterizedTest
    @CsvSource("1, 2", "2, 2", "3, 3", "39, 39", "40, 40", "41, 40", "200, 40")
    fun `videos of one and of several pictures`(pictures: Int, expected: Int) {
        val preview = WebP(preview(videoOf("video.mkv", pictures)))

        assertEquals(List(expected) { 125 }, preview.durations)
        val different = preview.pictures.distinct().size
        if (pictures == 1) assertEquals(1, different) else assertTrue(different > 1) { "Only one picture is shown" }
    }

    /**
     * Use case: a container that names the number of its pictures says that it holds one only: like at the import it is
     * a still picture and no video.
     */
    @Test
    fun `one picture in an MP4 is no video`() {
        val file = videoOf("one.mp4", 1)

        assertThrows(VideoToolException::class.java) { preview(file) }
    }

    /** Use case: an upright video keeps its ratio, and one that says to be turned is turned. */
    @Test
    fun `upright and turned videos keep their ratio`() {
        val upright = WebP(preview(video("upright.mp4", "90x180", 10, 1)))
        assertEquals(36 to 72, upright.width to upright.height)

        val wide = video("wide.mp4", "640x360", 10, 1)
        val turned = WebP(preview(make("turned.mp4", "-display_rotation", "90", "-i", wide.toString(), "-c", "copy")))
        assertEquals(72, turned.height)
        assertTrue(turned.width < 72) { "Not turned: ${turned.width}" }
    }

    /** Use case: a preview over the limit is created in lower quality; one that cannot fit at all is a failure. */
    @Test
    fun `the size limit is kept`() {
        val file = video("video.mp4", "640x360", 10, 5)
        val size = preview(file).size

        assertTrue(preview(file, size - 1).size < size)
        assertThrows(VideoToolException::class.java) { preview(file, 100) }
    }

    /** Use case: sound without a picture and a broken file give no preview. */
    @Test
    fun `what is no video gives no preview`() {
        val sound = make("sound.wav", "-f", "lavfi", "-i", "sine", "-t", "1")
        val broken = Files.writeString(folder.resolve("broken.mp4"), "no video")

        assertThrows(VideoToolException::class.java) { preview(sound) }
        assertThrows(VideoToolException::class.java) { preview(broken) }
    }

    /**
     * Use case: the calling thread is interrupted while FFmpeg waits for the content. The call ends and no process is
     * left behind.
     */
    @Test
    fun `an interrupt stops the process`() {
        val tools = VideoTools(programs())
        val reading = CountDownLatch(1)
        val never = CountDownLatch(1)
        val stalling = object : ContentSource {
            override val size: Long = 1_000_000

            override fun open(): SeekableByteChannel = object : SeekableByteChannel {
                override fun read(dst: ByteBuffer): Int {
                    reading.countDown()
                    try {
                        never.await()
                    } catch (e: InterruptedException) {
                        throw IOException(e)
                    }
                    return -1
                }

                override fun write(src: ByteBuffer): Int = throw IOException()

                override fun position(): Long = 0

                override fun position(newPosition: Long): SeekableByteChannel = this

                override fun size(): Long = 1_000_000

                override fun truncate(size: Long): SeekableByteChannel = throw IOException()

                override fun isOpen(): Boolean = true

                override fun close() = Unit
            }
        }
        val failure = CompletableFuture<Throwable?>()
        val caller = thread { failure.complete(runCatching { tools.preview(stalling, box, MAX_SIZE) }.exceptionOrNull()) }
        assertTrue(reading.await(30, TimeUnit.SECONDS))

        caller.interrupt()

        val thrown = failure.get(30, TimeUnit.SECONDS)
        assertTrue(thrown is InterruptedException) { "Ended with $thrown" }
        assertTrue(noFfmpegLeft()) { "A process is still running" }
    }

    // A stopped process needs a moment to be gone.
    private fun noFfmpegLeft(): Boolean {
        repeat(100) {
            val running = ProcessHandle.current().descendants().anyMatch { process ->
                val command = process.info().command().orElse("")
                command.endsWith("ffmpeg") || command.endsWith("ffprobe")
            }
            if (!running) return true
            Thread.sleep(100)
        }
        return false
    }

    private companion object {
        const val MAX_SIZE = 1024 * 1024
    }
}
