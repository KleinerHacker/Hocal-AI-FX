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

package org.pcsoft.app.hocal.fx.model

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.video.VideoTools
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * Tests of the import of videos and of the access to their content. Those that need a real FFmpeg, which also makes
 * the files, are skipped without the environment variable `HOCAL_FFMPEG_DIRECTORY`, unless `HOCAL_FFMPEG_REQUIRED` is
 * `true`.
 */
class ProjectManagerVideoImportTest {

    private val originalCheck = ProjectManager.threadCheck

    /** Directory of the test; the files to import live below it. */
    @TempDir
    lateinit var directory: Path

    /** Lets the test thread pass as FX thread and starts on an empty project without FFmpeg. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.videoTools = null
        ProjectManager.reset()
    }

    /** Leaves an empty project without FFmpeg behind and restores the original check of the FX thread. */
    @AfterEach
    fun restore() {
        ProjectManager.threadCheck = { true }
        ProjectManager.videoTools = null
        ProjectManager.reset()
        ProjectManager.threadCheck = originalCheck
    }

    private fun programs(): Path {
        val folder = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") checkNotNull(folder) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        assumeTrue(folder != null, "No FFmpeg")
        return Path.of(folder!!)
    }

    private fun make(name: String, vararg arguments: String): Path {
        val file = directory.resolve(name)
        val command = listOf(programs().resolve("ffmpeg").toString(), "-v", "error") + arguments + file.toString()
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $name" }
        return file
    }

    private val picture = arrayOf("-f", "lavfi", "-i", "testsrc=size=64x48:rate=10")

    private val sound = arrayOf("-f", "lavfi", "-i", "sine=frequency=440")

    private fun video(name: String = "Holiday.mp4"): Path = make(name, *picture, "-t", "1", "-c:v", "mpeg4")

    private fun import(vararg files: Path): ImportResult =
        ProjectManager.importAndWait(ProjectManager.projectProperty, files.toList())

    /**
     * Use case: a video becomes a medium like an image, with its content unchanged, which can also be read from any
     * position.
     */
    @Test
    fun `a video is imported`() {
        ProjectManager.videoTools = VideoTools(programs())
        val file = video()
        val bytes = Files.readAllBytes(file)

        val result = import(file)

        assertTrue(result.failed.isEmpty())
        val entry = result.imported.single().historyModels.single()
        assertEquals("mp4", entry.extension)
        assertArrayEquals(bytes, ProjectManager.resolveContent(entry).use { it.readAllBytes() })
        assertEquals(bytes.size.toLong(), ProjectManager.contentSize(entry))
        val source = ProjectManager.contentSource(entry)
        assertEquals(bytes.size.toLong(), source.size)
        source.open().use { channel ->
            val part = ByteBuffer.allocate(4)
            channel.position(4).read(part)
            assertArrayEquals(bytes.copyOfRange(4, 8), part.array())
        }
    }

    /** Use case: a video survives saving and opening and is exported byte by byte. */
    @Test
    fun `a video is saved, opened and exported unchanged`() {
        ProjectManager.videoTools = VideoTools(programs())
        val file = video()
        import(file)
        val saved = directory.resolve("video.hai")

        ProjectManager.saveAndWait(saved, "secret".toCharArray())
        ProjectManager.loadAndWait(saved, "secret".toCharArray())

        val medium = ProjectManager.projectProperty.mediaModels.single()
        val target = directory.resolve("exported.mp4")
        assertTrue(ProjectManager.exportAndWait(listOf(ExportItem(medium, target))).isEmpty())
        assertArrayEquals(Files.readAllBytes(file), Files.readAllBytes(target))
    }

    /**
     * Use case: a single picture no image reader knows, a sound file with and without a cover picture and a broken
     * file are no videos.
     */
    @Test
    fun `what has no moving picture is rejected`() {
        ProjectManager.videoTools = VideoTools(programs())
        val cover = make("cover.png", *picture, "-frames:v", "1")
        val tone = make("sound.wav", *sound, "-t", "1")
        val song = make(
            "song.mp3", *sound, "-i", cover.toString(), "-map", "0", "-map", "1", "-t", "1", "-c:a", "libmp3lame",
            "-c:v", "copy", "-id3v2_version", "3", "-disposition:v", "attached_pic",
        )
        // No image reader of the Java runtime knows WebP, so FFmpeg has to tell that it is one single picture.
        val still = make("still.webp", *picture, "-frames:v", "1")
        val broken = Files.writeString(directory.resolve("broken.mp4"), "no video")

        val result = import(tone, song, still, broken)

        assertTrue(result.imported.isEmpty())
        assertEquals(
            listOf(tone, song, still, broken).map { ImportFailure(it, ImportFailureReason.NOT_SUPPORTED) },
            result.failed,
        )
    }

    /**
     * Use case: without FFmpeg a video is rejected with a reason of its own, while any other file that is no image stays
     * unsupported.
     */
    @Test
    fun `without FFmpeg a video is unavailable`() {
        val video = Files.writeString(directory.resolve("holiday.mp4"), "no video")
        val text = Files.writeString(directory.resolve("notes.txt"), "no picture")

        val result = import(video, text)

        assertEquals(
            listOf(
                ImportFailure(video, ImportFailureReason.VIDEO_UNAVAILABLE),
                ImportFailure(text, ImportFailureReason.NOT_SUPPORTED),
            ),
            result.failed,
        )
    }

    /** Use case: setting FFmpeg and asking for a source belong to the FX thread; unknown content is refused. */
    @Test
    fun `the access is restricted to the FX thread`() {
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.videoTools = null }

        ProjectManager.threadCheck = { true }
    }
}
