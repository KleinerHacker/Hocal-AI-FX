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

import javafx.collections.ListChangeListener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.Project
import java.util.concurrent.CountDownLatch
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailGenerator
import org.pcsoft.app.hocal.thumbnail.ThumbnailType
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.concurrent.Executor
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Tests of the creation of missing thumbnails by the [ProjectManager]. The work of the background thread is collected and
 * run by the test, so every state in between can be looked at; only one test uses the real thread. The manager is a
 * singleton, so every test starts and ends on a fresh empty project.
 */
class ProjectManagerThumbnailCreationTest {

    private val originalCheck = ProjectManager.threadCheck
    private val originalDispatcher = ProjectManager.fxDispatcher
    private val originalGenerator = ProjectManager.thumbnails.generator
    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the image files, project files and temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    private val root: ProjectContainerModel
        get() = ProjectManager.projectProperty

    private val pending: List<HistoryEntryModel>
        get() = ProjectManager.entriesWithPendingThumbnail

    private val missing: List<HistoryEntryModel>
        get() = ProjectManager.entriesWithoutThumbnail

    // What the background thread would have to do.
    private val work = LinkedBlockingQueue<Runnable>()

    /** Lets the test thread pass as FX thread, collects the background work and starts on an empty project. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.fxDispatcher = { it() }
        ProjectManager.thumbnails.generator = ThumbnailGenerator(Executor { work.add(it) })
        ProjectManager.reset()
        System.setProperty("java.io.tmpdir", directory.resolve("tmp").also(Files::createDirectories).toString())
    }

    /** Ends everything that still runs, leaves an empty project behind and restores the manager. */
    @AfterEach
    fun restore() {
        ProjectManager.threadCheck = { true }
        ProjectManager.abort()
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.reset()
        ProjectManager.thumbnails.generator = originalGenerator
        ProjectManager.fxDispatcher = originalDispatcher
        ProjectManager.threadCheck = originalCheck
    }

    private fun png(width: Int = 600, height: Int = 300): ByteArray = ByteArrayOutputStream().also {
        check(ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", it))
    }.toByteArray()

    private fun addMedium(name: String, target: ProjectContainerModel = root): ProjectMediaModel {
        val file = Files.createTempDirectory(directory, "image").resolve("$name.png")
        Files.write(file, png())
        return ProjectManager.importAndWait(target, listOf(file)).imported.single()
    }

    private fun addVersion(medium: ProjectMediaModel, content: ByteArray = png()): HistoryEntryModel =
        ProjectManager.addHistoryEntry(medium, "Negative", content, FilterEntryData(NegativeFilterSettings))

    private fun save(name: String): Path = directory.resolve(name).also { ProjectManager.saveAndWait(it) }

    // Does the background work until nothing is left and returns how many thumbnails were worked on.
    private fun finishWork(): Int = generateSequence { work.poll() }.onEach(Runnable::run).count()

    // Does the next background work, but holds its result back; the returned action hands it over.
    private fun workWithoutResult(): () -> Unit {
        val results = ArrayList<() -> Unit>()
        ProjectManager.fxDispatcher = { results += it }
        try {
            work.remove().run()
        } finally {
            ProjectManager.fxDispatcher = { it() }
        }
        return results.single()
    }

    private fun assertThumbnail(entry: HistoryEntryModel) {
        val thumbnail = ProjectManager.thumbnail(entry)!!
        assertEquals(ThumbnailType.IMAGE, thumbnail.type)
        val image = ImageIO.read(thumbnail.content.inputStream())
        assertEquals(144, image.width)
        assertEquals(72, image.height)
    }

    /**
     * Use case: the user imports a picture. Nobody asks for its thumbnail, still it is pending at once and is there, in
     * its small size, when the background work is done.
     */
    @Test
    fun `an imported picture gets its thumbnail`() {
        val entry = addMedium("Sunset").historyModels[0]
        assertEquals(listOf(entry), pending)
        assertNull(ProjectManager.thumbnail(entry))

        finishWork()

        assertThumbnail(entry)
        assertTrue(pending.isEmpty())
        assertTrue(missing.isEmpty())
    }

    /**
     * Use case: the user applies a filter. The new version gets a thumbnail of its own the same way; the one of the
     * original is not created again.
     */
    @Test
    fun `a new version gets its thumbnail`() {
        val medium = addMedium("Sunset")
        finishWork()

        val edited = addVersion(medium)
        assertEquals(listOf(edited), pending)

        assertEquals(1, finishWork())
        assertThumbnail(edited)
        assertTrue(pending.isEmpty())
    }

    /**
     * Use case: a file without thumbnails is opened. It is open before the first of them is created; then every picture
     * gets one, and the project still counts as unchanged.
     */
    @Test
    fun `an old file gets all thumbnails after it was opened`() {
        val folder = ProjectManager.createFolder(root, "Folder")
        addVersion(addMedium("Sunset"))
        addMedium("Beach", folder)
        val file = save("old.hai")
        ProjectManager.reset()
        work.clear()

        ProjectManager.loadAndWait(file)

        val project = ProjectManager.projectProperty
        val entries = project.mediaModels[0].historyModels + project.folderModels[0].mediaModels[0].historyModels
        assertFalse(ProjectManager.loading)
        assertFalse(ProjectManager.isBusy)
        assertEquals(entries.toSet(), pending.toSet())
        entries.forEach { assertNull(ProjectManager.thumbnail(it)) }

        assertEquals(3, finishWork())
        entries.forEach(::assertThumbnail)
        assertTrue(pending.isEmpty())
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a project is saved with its thumbnails and opened again; none of them is created a second time.
     */
    @Test
    fun `stored thumbnails are not created again`() {
        addVersion(addMedium("Sunset"))
        assertEquals(2, finishWork())
        val file = save("project.hai")
        ProjectManager.reset()

        ProjectManager.loadAndWait(file)

        assertTrue(pending.isEmpty())
        assertEquals(0, finishWork())
        ProjectManager.projectProperty.mediaModels[0].historyModels.forEach(::assertThumbnail)
    }

    /**
     * Use case: the thumbnail in an opened file begins like a PNG but is cut off, so it could never be shown. It counts
     * as missing and is created again without the user noticing; after the next save the file holds the new one.
     */
    @Test
    fun `a broken thumbnail of a file is created again`() {
        val entry = addMedium("Sunset").historyModels[0]
        val cut = png(100, 50).let { it.copyOf(it.size / 2) }
        ProjectManager.thumbnails.store(entry, Thumbnail(ThumbnailType.IMAGE, cut))
        val file = save("broken.hai")
        ProjectManager.reset()
        work.clear()

        ProjectManager.loadAndWait(file)

        val loaded = ProjectManager.projectProperty.mediaModels[0].historyModels[0]
        assertEquals(listOf(loaded), pending)
        assertEquals(1, finishWork())
        assertThumbnail(loaded)
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.saveAndWait(file)
        ProjectManager.reset()
        ProjectManager.loadAndWait(file)
        assertTrue(pending.isEmpty())
        assertThumbnail(ProjectManager.projectProperty.mediaModels[0].historyModels[0])
    }

    /**
     * Use case: a version holds something no decoder understands. It stays without a thumbnail and is not pending any
     * more, is not tried again when the project changes, and does not keep the others from getting theirs.
     */
    @Test
    fun `an undecodable version is tried once`() {
        val medium = addMedium("Sunset")
        val broken = addVersion(medium, "no picture".toByteArray())
        val later = addVersion(medium)

        assertEquals(3, finishWork())

        assertThumbnail(medium.historyModels[0])
        assertThumbnail(later)
        assertNull(ProjectManager.thumbnail(broken))
        assertTrue(pending.isEmpty())
        assertEquals(listOf(broken), missing)

        addVersion(medium)
        assertEquals(1, finishWork())
        assertEquals(listOf(broken), missing)
    }

    /**
     * Use case: a project holds a video beside a picture. Nothing creates thumbnails of videos, so it is never pending,
     * while the picture gets its thumbnail.
     */
    @Test
    fun `a medium of another type is never pending`() {
        val time = Instant.parse("2026-01-01T10:00:00Z")
        val video = HistoryEntry(extension = "mp4", created = time)
        val picture = HistoryEntry(extension = "png", created = time)
        val project = Project(
            info = ProjectInfo(time, time),
            media = mutableListOf(
                ProjectMedia(name = "Waves", history = mutableListOf(video)),
                ProjectMedia(name = "Sunset", history = mutableListOf(picture)),
            ),
        )
        val file = directory.resolve("video.hai")
        EncryptedTempMediaStore(directory).use { store ->
            store.write(video.id, "video".toByteArray())
            store.write(picture.id, png())
            ProjectFileWriter().write(project, store, file, null)
        }

        ProjectManager.loadAndWait(file)

        val (waves, sunset) = ProjectManager.projectProperty.mediaModels.map { it.historyModels[0] }
        assertEquals(listOf(sunset), pending)
        assertEquals(1, finishWork())
        assertThumbnail(sunset)
        assertNull(ProjectManager.thumbnail(waves))
        assertEquals(listOf(waves), missing)
        assertTrue(pending.isEmpty())
    }

    /**
     * Use case: a tile shows an indicator while the thumbnail is on its way. The version stays pending while the thread
     * works and leaves the list only with the result on the FX thread.
     */
    @Test
    fun `a version is pending until its result arrives`() {
        val entry = addMedium("Sunset").historyModels[0]
        var reports = 0
        val listener = ListChangeListener<HistoryEntryModel> { reports++ }
        ProjectManager.entriesWithPendingThumbnail.addListener(listener)
        try {
            val result = workWithoutResult()
            assertEquals(listOf(entry), pending)
            assertEquals(0, reports)

            result()
            assertTrue(pending.isEmpty())
            assertEquals(1, reports)
        } finally {
            ProjectManager.entriesWithPendingThumbnail.removeListener(listener)
        }
    }

    /**
     * Use case: the pending versions are the business of the manager; a consumer cannot change them.
     */
    @Test
    fun `the pending versions cannot be changed from outside`() {
        addMedium("Sunset")

        assertThrows(UnsupportedOperationException::class.java) { ProjectManager.entriesWithPendingThumbnail.clear() }
        assertEquals(1, pending.size)
    }

    /**
     * Use case: "New" while thumbnails are being created. Nothing is pending any more, a result of the old project is
     * dropped, and the new project gets its own thumbnails without waiting for the old ones.
     */
    @Test
    fun `replacing the project ends the work of the old one`() {
        addMedium("Sunset")
        addMedium("Beach")
        val result = workWithoutResult()

        ProjectManager.reset()
        assertTrue(pending.isEmpty())
        result()
        finishWork()
        assertTrue(missing.isEmpty())

        val entry = addMedium("Forest").historyModels[0]
        assertEquals(1, finishWork())
        assertThumbnail(entry)
        assertFalse(pending.contains(entry))
    }

    /**
     * Use case: "New" before the thread got to a picture of the old project. The thread skips it and does not touch the
     * media store that is gone.
     */
    @Test
    fun `work that has not begun is skipped after the project was replaced`() {
        addMedium("Sunset")
        ProjectManager.reset()
        var results = 0
        ProjectManager.fxDispatcher = { results++ }

        finishWork()

        assertEquals(0, results)
    }

    /**
     * Use case: a picture is deleted while its thumbnail is being created. The result is dropped without an error and the
     * next picture has its turn.
     */
    @Test
    fun `a deleted picture does not stop the others`() {
        val deleted = addMedium("Sunset")
        val kept = addMedium("Beach").historyModels[0]
        val result = workWithoutResult()

        ProjectManager.delete(listOf(deleted))
        result()

        assertEquals(1, finishWork())
        assertNull(ProjectManager.thumbnail(deleted.historyModels[0]))
        assertThumbnail(kept)
        assertTrue(missing.isEmpty())
    }

    /**
     * Use case: a picture is moved into a folder while its thumbnail is being created. It gets that thumbnail; it is not
     * created a second time for the new place.
     */
    @Test
    fun `a moved picture keeps the thumbnail that is being created`() {
        val folder = ProjectManager.createFolder(root, "Folder")
        val medium = addMedium("Sunset")
        val result = workWithoutResult()

        val moved = ProjectManager.moveMediaAndWait(listOf(medium), folder).single()
        assertEquals(moved.historyModels.toList(), pending)
        result()

        assertEquals(0, finishWork())
        assertThumbnail(moved.historyModels[0])
        assertTrue(pending.isEmpty())
    }

    /**
     * Use case: the user saves and exits while thumbnails are being created. The creation is no running operation that
     * would refuse the save or be asked about, and after the abort at closing its result changes nothing.
     */
    @Test
    fun `the creation blocks nothing and ends with the application`() {
        val entry = addMedium("Sunset").historyModels[0]
        val result = workWithoutResult()

        assertFalse(ProjectManager.isBusy)
        save("project.hai")
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.abort()
        result()
        assertNull(ProjectManager.thumbnail(entry))
        assertTrue(work.isEmpty())
    }

    /**
     * Use case: in the application a daemon thread does the work, so it never keeps the process alive. It creates the
     * thumbnail and changes the project only through the FX thread.
     */
    @Test
    fun `a daemon thread creates the thumbnails`() {
        val medium = addMedium("Sunset")
        // Ends the collected work, so the real thread begins with both versions as soon as the second one is added.
        ProjectManager.abort()
        val results = LinkedBlockingQueue<Pair<Thread, () -> Unit>>()
        ProjectManager.fxDispatcher = { results.put(Thread.currentThread() to it) }
        ProjectManager.thumbnails.generator = NoThumbnailCreation.original

        addVersion(medium)
        repeat(2) {
            val (thread, result) = checkNotNull(results.poll(10, TimeUnit.SECONDS)) { "No thumbnail in time" }
            assertTrue(thread.isDaemon)
            assertNotSame(Thread.currentThread(), thread)
            result()
        }

        medium.historyModels.forEach(::assertThumbnail)
        assertTrue(pending.isEmpty())
    }

    /**
     * Use case: the user asks for an edit while thumbnails still wait. The edit goes first; the thumbnails are created
     * afterwards. They are not listed by a user interface.
     */
    @Test
    fun `an edit overtakes the waiting thumbnails`() {
        val medium = addMedium("Sunset")
        ProjectManager.abort()
        val results = LinkedBlockingQueue<() -> Unit>()
        ProjectManager.fxDispatcher = { results.put(it) }
        ProjectManager.thumbnails.generator = NoThumbnailCreation.original
        val gate = CountDownLatch(1)
        // An operation holds the place, so the thumbnails and the edit both wait.
        AsyncTasks.submit(asyncTask("operation", TaskPriority.HIGH) { asyncStep { gate.await() } })
        addVersion(medium)
        val thumbnailsBeforeTheEdit = LinkedBlockingQueue<Int>()
        AsyncTasks.submit(
            asyncTask(TaskKinds.FILTER, TaskPriority.MEDIUM) {
                asyncStep { thumbnailsBeforeTheEdit.put(results.size) }
            },
        )
        val waiting = mutableListOf<TaskInfo>()
        // Reads the tasks only, nothing is dropped.
        AsyncTasks.discard {
            waiting.add(it)
            false
        }
        val thumbnailTasks = waiting.filter { it.kind == TaskKinds.THUMBNAIL }
        assertTrue(thumbnailTasks.isNotEmpty())
        assertTrue(thumbnailTasks.none { it.visible })

        gate.countDown()

        assertEquals(0, thumbnailsBeforeTheEdit.poll(10, TimeUnit.SECONDS))
        repeat(2) { checkNotNull(results.poll(10, TimeUnit.SECONDS)) { "No thumbnail in time" }.invoke() }
        assertTrue(pending.isEmpty())
    }

    /**
     * Use case: a view follows the thumbnail of one version. It waits while the thumbnail is pending, is available when
     * the background work is done, and every further version has a state of its own.
     */
    @Test
    fun `the state of a version follows the creation`() {
        val medium = addMedium("Sunset")
        val original = medium.historyModels[0].thumbnailStateProperty
        assertEquals(ThumbnailState.PENDING, original.get())

        finishWork()
        assertEquals(ThumbnailState.AVAILABLE, original.get())

        val edited = addVersion(medium).thumbnailStateProperty
        assertEquals(ThumbnailState.PENDING, edited.get())
        assertEquals(ThumbnailState.AVAILABLE, original.get())

        finishWork()
        assertEquals(ThumbnailState.AVAILABLE, edited.get())
    }

    /**
     * Use case: a folder with a picture is copied and pasted. The copy brings its thumbnail along, so it is available at
     * once, although the lists of missing and pending thumbnails do not change.
     */
    @Test
    fun `a pasted copy has its thumbnail at once`() {
        val folder = ProjectManager.createFolder(root, "Folder")
        addMedium("Sunset", folder)
        finishWork()

        ProjectManager.copyFolder(folder)
        val copy = ProjectManager.pasteFolder(root)

        assertEquals(ThumbnailState.AVAILABLE, copy.mediaModels[0].historyModels[0].thumbnailState)
        assertEquals(0, finishWork())
    }

    /**
     * Use case: a saved project is opened again. The versions that come with their thumbnail are available at once.
     */
    @Test
    fun `the versions of an opened file are available`() {
        addVersion(addMedium("Sunset"))
        finishWork()
        val file = save("states.hai")
        ProjectManager.reset()

        ProjectManager.loadAndWait(file)

        val loaded = ProjectManager.projectProperty.mediaModels[0].historyModels
        assertEquals(List(2) { ThumbnailState.AVAILABLE }, loaded.map { it.thumbnailState })
    }

    /**
     * Use case: the thumbnail of a version cannot be created. Its state ends as missing, no longer pending.
     */
    @Test
    fun `the state of a failed version is missing`() {
        val medium = addMedium("Sunset")
        finishWork()
        val state = addVersion(medium, png().copyOf(40)).thumbnailStateProperty
        assertEquals(ThumbnailState.PENDING, state.get())

        finishWork()

        assertEquals(ThumbnailState.MISSING, state.get())
    }

    /**
     * Use case: a thumbnail that was read is kept in memory. Nothing of it stays there when the project is replaced, so
     * the content of a closed project does not remain.
     */
    @Test
    fun `the cache is emptied with the project`() {
        val entry = addMedium("Sunset").historyModels[0]
        finishWork()
        assertThumbnail(entry)
        assertTrue(ProjectManager.thumbnails.cache.size > 0)

        ProjectManager.reset()

        assertEquals(0L, ProjectManager.thumbnails.cache.size)
    }
}
