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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import org.pcsoft.app.hocal.thumbnail.ThumbnailGenerator
import org.pcsoft.app.hocal.thumbnail.ThumbnailType
import org.pcsoft.app.hocal.video.VideoTools
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Tests of the previews of videos the [ProjectManager] has created. The work of the background thread is collected and run
 * by the test. Those tests need a real FFmpeg, which also makes the videos; without the environment variable
 * `HOCAL_FFMPEG_DIRECTORY` they are skipped, unless `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
class ProjectManagerVideoThumbnailTest {

    private val originalCheck = ProjectManager.threadCheck
    private val originalDispatcher = ProjectManager.fxDispatcher
    private val originalGenerator = ProjectManager.thumbnails.generator
    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the videos, project files and temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    // What the background thread would have to do.
    private val work = LinkedBlockingQueue<Runnable>()

    private val pending: List<HistoryEntryModel>
        get() = ProjectManager.entriesWithPendingThumbnail

    private val missing: List<HistoryEntryModel>
        get() = ProjectManager.entriesWithoutThumbnail

    /** Lets the test thread pass as FX thread, collects the background work and starts on an empty project. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.fxDispatcher = { it() }
        ProjectManager.thumbnails.generator =
            ThumbnailGenerator(Executor { work.add(it) }, { Executor { work.add(it) } })
        ProjectManager.videoTools = null
        ProjectManager.reset()
        System.setProperty("java.io.tmpdir", temporary().also(Files::createDirectories).toString())
    }

    /** Ends everything that still runs, leaves an empty project without FFmpeg behind and restores the manager. */
    @AfterEach
    fun restore() {
        ProjectManager.threadCheck = { true }
        ProjectManager.abort()
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.videoTools = null
        ProjectManager.reset()
        ProjectManager.thumbnails.generator = originalGenerator
        ProjectManager.fxDispatcher = originalDispatcher
        ProjectManager.threadCheck = originalCheck
    }

    private fun temporary(): Path = directory.resolve("tmp")

    private fun programs(): Path {
        val folder = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") checkNotNull(folder) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        assumeTrue(folder != null, "No FFmpeg")
        return Path.of(folder!!)
    }

    // Matroska names no number of pictures, so a file of one picture counts as a video as well.
    private fun video(pictures: Int = 10): Path {
        val file = directory.resolve("Waves.mkv")
        val command = listOf(
            programs().resolve("ffmpeg").toString(), "-v", "error", "-f", "lavfi", "-i", "testsrc=size=64x48:rate=10",
            "-frames:v", "$pictures", "-c:v", "mpeg4", file.toString(),
        )
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make the video" }
        return file
    }

    private fun importVideo(pictures: Int = 10): HistoryEntryModel =
        ProjectManager.importAndWait(ProjectManager.projectProperty, listOf(video(pictures))).imported.single()
            .historyModels.single()

    // Opens a file with one medium "Waves" of the extension "mp4" that holds [content] and has no preview.
    private fun loadVideo(content: ByteArray): HistoryEntryModel {
        val time = Instant.parse("2026-01-01T10:00:00Z")
        val version = HistoryEntry(extension = "mp4", created = time)
        val project = Project(
            info = ProjectInfo(time, time),
            media = mutableListOf(ProjectMedia(name = "Waves", history = mutableListOf(version))),
        )
        val file = directory.resolve("waves.hai")
        EncryptedTempMediaStore(directory).use { store ->
            store.write(version.id, content)
            ProjectFileWriter().write(project, store, file, null)
        }
        ProjectManager.loadAndWait(file)
        return ProjectManager.projectProperty.mediaModels.single().historyModels.single()
    }

    private fun finishWork(): Int = generateSequence { work.poll() }.onEach(Runnable::run).count()

    private fun assertPreview(entry: HistoryEntryModel) {
        assertEquals(ThumbnailType.VIDEO, ProjectManager.thumbnail(entry)!!.type)
        assertEquals(ThumbnailState.AVAILABLE, entry.thumbnailState)
    }

    /**
     * Use case: an imported video, of one picture or of several, is pending and gets its preview in the background,
     * without its content or the preview ever lying on disk in the clear.
     */
    @ParameterizedTest
    @ValueSource(ints = [1, 2, 50])
    fun `an imported video gets its preview`(pictures: Int) {
        ProjectManager.videoTools = VideoTools(programs())
        val entry = importVideo(pictures)
        assertEquals(listOf(entry), pending)

        assertEquals(1, finishWork())

        assertPreview(entry)
        assertTrue(pending.isEmpty())
        assertTrue(missing.isEmpty())
        val files = Files.walk(temporary()).use { paths -> paths.filter(Files::isRegularFile).toList() }
        assertTrue(files.isNotEmpty())
        for (file in files) {
            val text = Files.readAllBytes(file).toString(Charsets.ISO_8859_1)
            // The head of a Matroska file and the one of the preview.
            assertFalse("matroska" in text || "WEBP" in text) { "Clear content in $file" }
        }
    }

    /** Use case: a stored preview is kept and saved again without FFmpeg. */
    @Test
    fun `a stored preview stays without FFmpeg`() {
        ProjectManager.videoTools = VideoTools(programs())
        importVideo()
        finishWork()
        val file = directory.resolve("saved.hai")
        ProjectManager.saveAndWait(file, "secret".toCharArray())
        ProjectManager.videoTools = null
        ProjectManager.reset()

        ProjectManager.loadAndWait(file, "secret".toCharArray())
        ProjectManager.saveAndWait(file, "secret".toCharArray())
        ProjectManager.loadAndWait(file, "secret".toCharArray())

        assertPreview(ProjectManager.projectProperty.mediaModels.single().historyModels.single())
        assertTrue(pending.isEmpty())
        assertEquals(0, finishWork())
    }

    /** Use case: a video without preview waits for none without FFmpeg, and gets it as soon as there is one. */
    @Test
    fun `a missing preview is created with FFmpeg only`() {
        val content = Files.readAllBytes(video())
        val entry = loadVideo(content)
        assertTrue(pending.isEmpty())
        assertEquals(listOf(entry), missing)
        assertEquals(ThumbnailState.MISSING, entry.thumbnailState)

        ProjectManager.videoTools = VideoTools(programs())

        assertEquals(listOf(entry), pending)
        assertEquals(1, finishWork())
        assertPreview(entry)
    }

    /** Use case: a broken video is tried once; it is not pending any more and stays without a preview. */
    @Test
    fun `a broken video ends without a preview`() {
        ProjectManager.videoTools = VideoTools(programs())
        val entry = loadVideo("no video".toByteArray())

        assertEquals(1, finishWork())

        assertNull(ProjectManager.thumbnail(entry))
        assertTrue(pending.isEmpty())
        assertEquals(listOf(entry), missing)
        assertEquals(ThumbnailState.MISSING, entry.thumbnailState)
    }

    /**
     * Use case: a video is deleted while the real background thread creates its preview. The task is dropped and FFmpeg
     * is stopped, so no result arrives.
     */
    @Test
    fun `deleting a video ends the creation of its preview`() {
        loadVideo(Files.readAllBytes(video(600)))
        val results = LinkedBlockingQueue<() -> Unit>()
        ProjectManager.fxDispatcher = { results.add(it) }
        ProjectManager.thumbnails.generator = NoThumbnailCreation.original
        ProjectManager.videoTools = VideoTools(programs())
        assertTrue(await { ffmpegRunning() }) { "FFmpeg was not started" }

        ProjectManager.delete(ProjectManager.projectProperty.mediaModels.toList())

        assertNull(results.poll(3, TimeUnit.SECONDS))
        assertTrue(await { !ffmpegRunning() }) { "FFmpeg is still running" }
    }

    private fun ffmpegRunning(): Boolean = ProcessHandle.current().descendants().anyMatch { process ->
        val command = process.info().command().orElse("")
        command.endsWith("ffmpeg") || command.endsWith("ffprobe")
    }

    // Waits at most ten seconds for [condition], looking often, because a single process lives only shortly.
    private fun await(condition: () -> Boolean): Boolean {
        repeat(2000) {
            if (condition()) return true
            Thread.sleep(5)
        }
        return false
    }
}
