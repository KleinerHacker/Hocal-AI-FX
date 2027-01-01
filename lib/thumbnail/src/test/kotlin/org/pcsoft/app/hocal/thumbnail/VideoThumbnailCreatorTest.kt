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

package org.pcsoft.app.hocal.thumbnail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.pcsoft.app.hocal.video.VideoTools
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * Tests of [VideoThumbnailCreator]. Those that need a real FFmpeg, which also makes the videos, are skipped without the
 * environment variable `HOCAL_FFMPEG_DIRECTORY`, unless `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
class VideoThumbnailCreatorTest {

    /** Directory of the test; the videos live below it. */
    @TempDir
    lateinit var directory: Path

    private fun programs(): Path {
        val folder = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") checkNotNull(folder) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        assumeTrue(folder != null, "No FFmpeg")
        return Path.of(folder!!)
    }

    // Matroska names no number of pictures, so a file of one picture counts as a video as well.
    private fun video(pictures: Int = 10): ByteArray {
        val file = directory.resolve("video.mkv")
        val command = listOf(
            programs().resolve("ffmpeg").toString(), "-v", "error", "-f", "lavfi", "-i", "testsrc=size=640x360:rate=10",
            "-frames:v", "$pictures", "-c:v", "mpeg4", file.toString(),
        )
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make the video" }
        return Files.readAllBytes(file)
    }

    /**
     * Use case: a video of one picture and one of several get an animated preview in the box of a thumbnail, which is
     * recognized when it is read again, also without FFmpeg.
     */
    @ParameterizedTest
    @ValueSource(ints = [1, 2, 50])
    fun `a video gets a preview`(pictures: Int) {
        val creator = VideoThumbnailCreator(VideoTools(programs()))
        val content = video(pictures).asSource()

        val thumbnail = creator.create(content)

        assertEquals(ThumbnailType.VIDEO, thumbnail.type)
        assertEquals("video", thumbnail.type.key)
        assertTrue(creator.isUsable(thumbnail))
        assertTrue(ThumbnailCreator.canShow(thumbnail))
        assertTrue(thumbnail.content.size <= VideoThumbnailCreator.MAX_SIZE)
        assertEquals(0, content.open)
    }

    /**
     * Use case: a preview that is cut off, carries a wrong size, is no animation or larger than the box was not made by
     * the creator and is refused.
     */
    @Test
    fun `a damaged preview is refused`() {
        val preview = VideoThumbnailCreator(VideoTools(programs())).create(video().asSource()).content

        val damaged = listOf(
            ByteArray(0),
            preview.copyOf(20),
            preview.copyOf(preview.size / 2),
            preview.copyOf(preview.size).also { it[4] = (it[4] + 1).toByte() },
            // The flag of the animation.
            preview.copyOf(preview.size).also { it[20] = 0 },
            // A width of more than 256.
            preview.copyOf(preview.size).also { it[25] = 1 },
        )

        for (content in damaged) {
            assertFalse(ThumbnailCreator.canShow(Thumbnail(ThumbnailType.VIDEO, content))) {
                "Accepted ${content.size} bytes"
            }
        }
    }

    /** Use case: content that is no video is reported like a damaged picture. */
    @Test
    fun `content that is no video is reported`() {
        val creator = VideoThumbnailCreator(VideoTools(programs()))

        assertThrows(ThumbnailException::class.java) { creator.create("no video".toByteArray().asSource()) }
    }

    /**
     * Use case: videos are the files that are no images, whatever their extension; they are previewed only with FFmpeg.
     */
    @Test
    fun `videos need FFmpeg`() {
        val creator = VideoThumbnailCreator(VideoTools(directory))

        assertTrue(creator.supports("mp4"))
        assertFalse(creator.supports("png"))
        assertTrue(ThumbnailCreator.standard(VideoTools(directory)).any { it.supports("mp4") })
        assertTrue(ThumbnailCreator.standard().none { it.supports("mp4") })
    }
}
