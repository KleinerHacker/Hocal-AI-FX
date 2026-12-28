/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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

import javafx.beans.InvalidationListener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Tests of the background operations of the [ProjectManager]: the state properties, the lock matrix, the result on the FX
 * thread and the abort. The test thread plays the FX thread: the finish of every operation is queued instead of run, so
 * the test sees the state of a RUNNING operation and decides when the FX thread gets to the result, see [pump].
 */
class ProjectManagerAsyncTest {

    private val originalCheck = ProjectManager.threadCheck
    private val originalDispatcher = ProjectManager.fxDispatcher
    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the image files, the project files and the temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    // What the background threads handed to the FX thread and the test thread has not run yet.
    private val queue = LinkedBlockingQueue<() -> Unit>()

    private val root: ProjectContainerModel
        get() = ProjectManager.projectProperty

    /** Lets the test thread pass as FX thread, queues what is meant for it and starts on an empty project. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.fxDispatcher = { queue.put(it) }
        ProjectManager.reset()
        System.setProperty("java.io.tmpdir", directory.resolve("tmp").also(Files::createDirectories).toString())
    }

    /** Ends everything that still runs, leaves an empty project behind and restores the manager. */
    @AfterEach
    fun restore() {
        ProjectManager.threadCheck = { true }
        ProjectManager.abort()
        queue.clear()
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.fxDispatcher = { it() }
        ProjectManager.reset()
        ProjectManager.fxDispatcher = originalDispatcher
        ProjectManager.threadCheck = originalCheck
    }

    /** Runs what the background threads queued for the FX thread until [done] holds; fails after ten seconds. */
    private fun pump(done: () -> Boolean) {
        val limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!done()) {
            check(System.nanoTime() < limit) { "The operation did not end in time" }
            queue.poll(20, TimeUnit.MILLISECONDS)?.invoke()
        }
    }

    private class Done<T> {
        var result: Result<T>? = null
        val ended: Boolean
            get() = result != null
    }

    private fun <T> Done<T>.callback(): (Result<T>) -> Unit = { result = it }

    private fun image(name: String): Path {
        val file = directory.resolve(name)
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    // Puts media into the project and leaves the manager idle and without a held file.
    private fun addMedia(vararg names: String): List<ProjectMediaModel> {
        val done = Done<ImportResult>()
        ProjectManager.import(root, names.map { image("$it.png") }, done.callback())
        pump { done.ended }
        return done.result!!.getOrThrow().imported
    }

    // A saved project file with the given media, written through the manager; the project stays open and idle.
    private fun savedProject(name: String, password: String? = null, vararg media: String): Path {
        addMedia(*media)
        val file = directory.resolve(name)
        val done = Done<Unit>()
        ProjectManager.save(file, password?.toCharArray(), done.callback())
        pump { done.ended }
        done.result!!.getOrThrow()
        return file
    }

    private fun exportItems(media: List<ProjectMediaModel>, folder: Path): List<ExportItem> =
        media.map { ExportItem(it, folder.resolve("${it.name}.png")) }

    /**
     * Use case: "Save" returns at once. While the thread writes, the state is `true`, the file is not held yet and the
     * result has not arrived; when the FX thread gets to the result, the state is `false` again, the file is held, the
     * project has no unsaved changes and the caller is told about the success.
     */
    @Test
    fun `save returns at once and reports the run`() {
        addMedia("one")
        val file = directory.resolve("project.hai")
        val done = Done<Unit>()

        ProjectManager.save(file, null, done.callback())

        assertTrue(ProjectManager.saving)
        assertTrue(ProjectManager.isBusy)
        assertNull(ProjectManager.projectFile)
        assertFalse(done.ended)
        pump { done.ended }
        assertTrue(done.result!!.isSuccess)
        assertFalse(ProjectManager.saving)
        assertFalse(ProjectManager.isBusy)
        assertEquals(file, ProjectManager.projectFile)
        assertFalse(ProjectManager.hasUnsavedChanges)
        assertTrue(Files.size(file) > 0)
    }

    /**
     * Use case: a save that fails reports the error, resets the state, and leaves the held file, the unsaved changes and
     * the previous content of the held file untouched.
     */
    @Test
    fun `a failed save leaves the project and the file as they were`() {
        val file = savedProject("project.hai", null, "one")
        val before = Files.readAllBytes(file)
        ProjectManager.markModified()
        // A folder with content cannot be replaced by a file, so the writing fails at the very end.
        val blocked = Files.createDirectories(directory.resolve("blocked").resolve("inner")).parent
        val done = Done<Unit>()

        ProjectManager.save(blocked, null, done.callback())
        pump { done.ended }

        assertTrue(done.result!!.exceptionOrNull() is java.io.IOException)
        assertFalse(ProjectManager.saving)
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertEquals(file, ProjectManager.projectFile)
        assertArrayEquals(before, Files.readAllBytes(file))
    }

    /**
     * Use case: while a save runs, a second save, a load, a reset, an import and a delete are refused with the exception
     * and change nothing; the run itself is not disturbed. An export is allowed.
     */
    @Test
    fun `a running save refuses the other changing operations`() {
        val media = addMedia("one")
        val project = directory.resolve("other.hai")
        val done = Done<Unit>()
        ProjectManager.save(directory.resolve("project.hai"), null, done.callback())

        assertThrows(OperationInProgressException::class.java) { ProjectManager.save(directory.resolve("second.hai")) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.load(project) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.reset() }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.import(root, listOf(image("two.png"))) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.delete(media) }
        assertTrue(ProjectManager.saving)
        assertEquals(1, root.mediaModels.size)
        val export = Done<List<ExportFailure>>()
        ProjectManager.export(exportItems(media, directory), export.callback())
        assertTrue(ProjectManager.exporting)
        pump { done.ended && export.ended }
        assertTrue(done.result!!.isSuccess)
        assertTrue(export.result!!.getOrThrow().isEmpty())
        assertTrue(Files.exists(directory.resolve("one.png")))
    }

    /**
     * Use case: the open project counts as encrypted after it was saved or loaded with a password, and no longer after a
     * new start or a save without one.
     */
    @Test
    fun `password protection follows the held file`() {
        assertFalse(ProjectManager.passwordProtected)
        val file = savedProject("secret.hai", "secret", "one")
        assertTrue(ProjectManager.passwordProtected)

        ProjectManager.reset()
        assertFalse(ProjectManager.passwordProtected)

        val loaded = Done<Unit>()
        ProjectManager.load(file, "secret".toCharArray(), loaded.callback())
        pump { loaded.ended }
        assertTrue(ProjectManager.passwordProtected)

        val plain = Done<Unit>()
        ProjectManager.save(directory.resolve("plain.hai"), null, plain.callback())
        pump { plain.ended }
        assertFalse(ProjectManager.passwordProtected)
    }

    /**
     * Use case: a save without a held file is refused as before, and the password of a save that is refused is wiped.
     */
    @Test
    fun `a refused save wipes its password`() {
        val password = "secret".toCharArray()
        val done = Done<Unit>()
        ProjectManager.save(directory.resolve("first.hai"), null, done.callback())

        assertThrows(OperationInProgressException::class.java) { ProjectManager.save(directory.resolve("second.hai"), password) }

        assertTrue(password.all { it == '\u0000' })
        pump { done.ended }
    }

    /**
     * Use case: "Open" returns at once; while the thread reads, the state is `true` and the open project is untouched; the
     * file, the project and the unsaved changes are replaced together when the FX thread gets to the result.
     */
    @Test
    fun `load returns at once and replaces the project in one step`() {
        val file = savedProject("project.hai", null, "one", "two")
        ProjectManager.reset()
        ProjectManager.markModified()
        val done = Done<Unit>()
        var changes = 0
        val listener = InvalidationListener { changes++ }
        ProjectManager.projectProperty.addListener(listener)

        ProjectManager.load(file, null, done.callback())

        assertTrue(ProjectManager.loading)
        assertEquals(0, root.mediaModels.size)
        assertEquals(0, changes)
        pump { done.ended }
        ProjectManager.projectProperty.removeListener(listener)
        assertTrue(changes > 0)
        assertTrue(done.result!!.isSuccess)
        assertFalse(ProjectManager.loading)
        assertEquals(listOf("one", "two"), root.mediaModels.map { it.name })
        assertEquals(file, ProjectManager.projectFile)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a file that cannot be read reports the error, resets the state and leaves the open project, its file and
     * its unsaved changes as they were; the password of the failed load is wiped.
     */
    @Test
    fun `a failed load leaves the open project alone`() {
        addMedia("one")
        val broken = directory.resolve("broken.hai").also { Files.writeString(it, "no project") }
        val password = "secret".toCharArray()
        val done = Done<Unit>()
        // The project of the test is modified, so the manager would ask before; the lock does not care.
        ProjectManager.load(broken, password, done.callback())
        pump { done.ended }

        assertTrue(done.result!!.exceptionOrNull() is java.io.IOException)
        assertFalse(ProjectManager.loading)
        assertEquals(listOf("one"), root.mediaModels.map { it.name })
        assertNull(ProjectManager.projectFile)
        assertTrue(ProjectManager.hasUnsavedChanges)
        assertTrue(password.all { it == '\u0000' })
    }

    /**
     * Use case: a protected file loads with the right password and fails with a wrong one; the password array is wiped
     * after the background task, not before.
     */
    @Test
    fun `a protected file loads asynchronously with the right password only`() {
        val file = savedProject("secret.hai", "secret", "one")
        ProjectManager.reset()
        val wrong = "wrong".toCharArray()
        val failed = Done<Unit>()

        ProjectManager.load(file, wrong, failed.callback())
        pump { failed.ended }

        assertTrue(failed.result!!.exceptionOrNull() is WrongProjectPasswordException)
        assertTrue(wrong.all { it == '\u0000' })
        assertEquals(0, root.mediaModels.size)
        val right = "secret".toCharArray()
        val loaded = Done<Unit>()
        ProjectManager.load(file, right, loaded.callback())
        pump { loaded.ended }
        assertTrue(loaded.result!!.isSuccess)
        assertTrue(ProjectManager.isFileEncrypted)
        assertTrue(right.all { it == '\u0000' })
        assertEquals(1, root.mediaModels.size)
    }

    /**
     * Use case: while a load runs, every other operation is refused: load, save, reset, import, export and delete.
     */
    @Test
    fun `a running load refuses every other operation`() {
        val media = addMedia("one")
        val file = savedProject("project.hai", null)
        val done = Done<Unit>()
        ProjectManager.load(file, null, done.callback())

        assertThrows(OperationInProgressException::class.java) { ProjectManager.load(file) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.save(file) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.save() }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.reset() }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.import(root, listOf(image("two.png"))) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.export(exportItems(media, directory)) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.delete(media) }
        pump { done.ended }
        assertFalse(ProjectManager.isBusy)
    }

    /**
     * Use case: "Import" returns at once; the media appear in ONE step when the FX thread gets to the result, with the
     * names given then, and the project counts as modified; a file that fails does not stop the others.
     */
    @Test
    fun `import returns at once and inserts all media in one step`() {
        val text = directory.resolve("text.png").also { Files.writeString(it, "no picture") }
        val done = Done<ImportResult>()
        var changes = 0
        val listener = InvalidationListener { changes++ }
        root.mediaProperty.addListener(listener)

        ProjectManager.import(root, listOf(image("one.png"), text, image("two.png")), done.callback())

        assertTrue(ProjectManager.importing)
        assertEquals(0, root.mediaModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
        pump { done.ended }
        val result = done.result!!.getOrThrow()
        assertFalse(ProjectManager.importing)
        assertEquals(listOf("one", "two"), root.mediaModels.map { it.name })
        assertEquals(1, result.failed.size)
        assertEquals(ImportFailureReason.NOT_AN_IMAGE, result.failed[0].reason)
        assertTrue(ProjectManager.hasUnsavedChanges)
        root.mediaProperty.removeListener(listener)
        assertTrue(changes > 0)
    }

    /**
     * Use case: while an import runs, a second import, a save, a load, a reset and a delete are refused; an export
     * of the existing media is allowed.
     */
    @Test
    fun `a running import refuses the changing operations but not the export`() {
        val media = addMedia("one")
        val done = Done<ImportResult>()
        ProjectManager.import(root, listOf(image("two.png")), done.callback())

        assertThrows(OperationInProgressException::class.java) { ProjectManager.import(root, listOf(image("three.png"))) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.save(directory.resolve("p.hai")) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.load(directory.resolve("p.hai")) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.reset() }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.delete(media) }
        val export = Done<List<ExportFailure>>()
        ProjectManager.export(exportItems(media, directory), export.callback())
        pump { done.ended && export.ended }

        assertTrue(export.result!!.getOrThrow().isEmpty())
        assertEquals(2, root.mediaModels.size)
        assertFalse(ProjectManager.isBusy)
    }

    /**
     * Use case: the content stored for a file whose medium could not be inserted is dropped again, so a failed import
     * leaves nothing behind in the media store; the other files are imported.
     */
    @Test
    fun `an import does not store the content of a file that failed`() {
        val text = directory.resolve("text.png").also { Files.writeString(it, "no picture") }
        val done = Done<ImportResult>()

        ProjectManager.import(root, listOf(text), done.callback())
        pump { done.ended }

        assertEquals(1, done.result!!.getOrThrow().failed.size)
        assertEquals(0, root.mediaModels.size)
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: "Export" writes the content of every medium into its file, returns at once, reports the run and does NOT
     * mark the project as modified.
     */
    @Test
    fun `export writes the files and leaves the project unmodified`() {
        val media = addMedia("one", "two")
        ProjectManager.saveAndWait(directory.resolve("saved.hai"))
        val folder = Files.createDirectories(directory.resolve("out"))
        val done = Done<List<ExportFailure>>()

        ProjectManager.export(exportItems(media, folder), done.callback())

        assertTrue(ProjectManager.exporting)
        assertFalse(done.ended)
        pump { done.ended }
        assertTrue(done.result!!.getOrThrow().isEmpty())
        assertFalse(ProjectManager.exporting)
        assertArrayEquals(Files.readAllBytes(directory.resolve("one.png")), Files.readAllBytes(folder.resolve("one.png")))
        assertArrayEquals(Files.readAllBytes(directory.resolve("two.png")), Files.readAllBytes(folder.resolve("two.png")))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a medium that cannot be written is reported and does not stop the others; no half written file stays.
     */
    @Test
    fun `a failed medium does not stop the export of the others`() {
        val media = addMedia("one", "two")
        val folder = Files.createDirectories(directory.resolve("out"))
        // A directory where the file belongs makes the first medium fail.
        Files.createDirectories(folder.resolve("one.png").resolve("blocker"))
        val done = Done<List<ExportFailure>>()

        ProjectManager.export(exportItems(media, folder), done.callback())
        pump { done.ended }

        val failures = done.result!!.getOrThrow()
        assertEquals(listOf("one"), failures.map { it.name })
        assertTrue(Files.exists(folder.resolve("two.png")))
        assertFalse(ProjectManager.exporting)
    }

    /**
     * Use case: a medium without a version is reported as a medium without content and writes nothing.
     */
    @Test
    fun `a medium without a version is reported`() {
        val media = addMedia("one")
        ProjectManager.delete(media)
        val empty = ProjectMedia(name = "empty")
        root.mediaProperty.add(empty)
        val model = root.mediaModels.first { it.pojo === empty }
        val done = Done<List<ExportFailure>>()

        ProjectManager.export(listOf(ExportItem(model, directory.resolve("empty.png"))), done.callback())
        pump { done.ended }

        val failure = done.result!!.getOrThrow().single()
        assertEquals("empty", failure.name)
        assertTrue(failure.cause is NoSuchElementException)
        assertFalse(Files.exists(directory.resolve("empty.png")))
    }

    /**
     * Use case: a medium whose version has no stored content is reported as a medium without content, and a file of its
     * name that exists already is not touched.
     */
    @Test
    fun `a medium without stored content leaves an existing file untouched`() {
        val hollow = ProjectMedia(name = "hollow", history = mutableListOf(HistoryEntry(extension = "png")))
        root.mediaProperty.add(hollow)
        val model = root.mediaModels.first { it.pojo === hollow }
        val target = directory.resolve("hollow.png").also { Files.writeString(it, "keep") }
        val done = Done<List<ExportFailure>>()

        ProjectManager.export(listOf(ExportItem(model, target)), done.callback())
        pump { done.ended }

        val failure = done.result!!.getOrThrow().single()
        assertTrue(failure.cause is NoSuchElementException)
        assertEquals("keep", Files.readString(target))
    }

    /**
     * Use case: a target whose folder does not exist is reported with the error of the file system and the name of the
     * medium, and no file is left behind.
     */
    @Test
    fun `an unwritable target is reported`() {
        val media = addMedia("one")
        val target = directory.resolve("missing").resolve("one.png")
        val done = Done<List<ExportFailure>>()

        ProjectManager.export(listOf(ExportItem(media[0], target)), done.callback())
        pump { done.ended }

        val failure = done.result!!.getOrThrow().single()
        assertEquals("one", failure.name)
        assertTrue(failure.cause is java.io.IOException)
        assertFalse(Files.exists(target))
    }

    /**
     * Use case: while an export runs, a second export, a load, a reset and a delete are refused, because they take the
     * content away that the export reads; a save and an import are allowed.
     */
    @Test
    fun `a running export refuses only what takes its content away`() {
        val media = addMedia("one")
        val folder = Files.createDirectories(directory.resolve("out"))
        val done = Done<List<ExportFailure>>()
        ProjectManager.export(exportItems(media, folder), done.callback())

        assertThrows(OperationInProgressException::class.java) { ProjectManager.export(exportItems(media, folder)) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.load(directory.resolve("p.hai")) }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.reset() }
        assertThrows(OperationInProgressException::class.java) { ProjectManager.delete(media) }
        val saved = Done<Unit>()
        ProjectManager.save(directory.resolve("project.hai"), null, saved.callback())
        pump { done.ended && saved.ended }
        val imported = Done<ImportResult>()
        ProjectManager.import(root, listOf(image("two.png")), imported.callback())
        pump { imported.ended }

        assertTrue(saved.result!!.isSuccess)
        assertTrue(imported.result!!.isSuccess)
        assertFalse(ProjectManager.isBusy)
    }

    /**
     * Use case: an export and a save at the same time disturb each other not: both deliver a complete and correct result,
     * the saved file holds the content that is exported.
     */
    @Test
    fun `export and save at the same time both deliver the right result`() {
        val media = addMedia("one", "two", "three")
        val folder = Files.createDirectories(directory.resolve("out"))
        val file = directory.resolve("project.hai")
        val exported = Done<List<ExportFailure>>()
        val saved = Done<Unit>()

        ProjectManager.export(exportItems(media, folder), exported.callback())
        ProjectManager.save(file, null, saved.callback())
        pump { exported.ended && saved.ended }

        assertTrue(exported.result!!.getOrThrow().isEmpty())
        assertTrue(saved.result!!.isSuccess)
        listOf("one", "two", "three").forEach {
            assertArrayEquals(Files.readAllBytes(directory.resolve("$it.png")), Files.readAllBytes(folder.resolve("$it.png")))
        }
        ProjectManager.reset()
        val loaded = Done<Unit>()
        ProjectManager.load(file, null, loaded.callback())
        pump { loaded.ended }
        assertEquals(listOf("one", "two", "three"), root.mediaModels.map { it.name })
    }

    /**
     * Use case: an export and an import at the same time both deliver a complete result: the exported media are the old
     * ones, the imported ones arrive in the project.
     */
    @Test
    fun `export and import at the same time both deliver the right result`() {
        val media = addMedia("one", "two")
        val folder = Files.createDirectories(directory.resolve("out"))
        val exported = Done<List<ExportFailure>>()
        val imported = Done<ImportResult>()

        ProjectManager.export(exportItems(media, folder), exported.callback())
        ProjectManager.import(root, listOf(image("three.png"), image("four.png")), imported.callback())
        pump { exported.ended && imported.ended }

        assertTrue(exported.result!!.getOrThrow().isEmpty())
        assertEquals(2, imported.result!!.getOrThrow().imported.size)
        assertEquals(setOf("one.png", "two.png"), Files.list(folder).use { stream -> stream.map { it.fileName.toString() }.toList().toSet() })
        assertEquals(listOf("one", "two", "three", "four"), root.mediaModels.map { it.name })
        imported.result!!.getOrThrow().imported.forEach { medium ->
            ProjectManager.resolveContent(medium.historyModels[0]).use { assertTrue(it.readAllBytes().isNotEmpty()) }
        }
    }

    /**
     * Use case: a refused start changes no state: no property flips and no thread starts, so nothing is left to end.
     */
    @Test
    fun `a refused start leaves the state untouched`() {
        val media = addMedia("one")
        val done = Done<Unit>()
        ProjectManager.save(directory.resolve("project.hai"), null, done.callback())

        assertThrows(OperationInProgressException::class.java) { ProjectManager.import(root, listOf(image("two.png"))) }

        assertFalse(ProjectManager.importing)
        assertTrue(ProjectManager.saving)
        pump { done.ended }
        assertEquals(media, root.mediaModels.toList())
    }

    /**
     * Use case: "Abort" for the closing of the application stops the operations: all four states are `false` afterwards and
     * the result of an operation is never applied.
     */
    @Test
    fun `abort resets the states and drops the results`() {
        val media = addMedia("one")
        val saved = Done<Unit>()
        val exported = Done<List<ExportFailure>>()
        ProjectManager.save(directory.resolve("project.hai"), null, saved.callback())
        ProjectManager.export(exportItems(media, directory.resolve("out").also(Files::createDirectories)), exported.callback())

        ProjectManager.abort()

        assertFalse(ProjectManager.isBusy)
        // Whatever the threads queued is applied by nobody now.
        val limit = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(300)
        while (System.nanoTime() < limit) queue.poll(20, TimeUnit.MILLISECONDS)?.invoke()
        assertFalse(saved.ended)
        assertFalse(exported.ended)
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: after an abort the manager can start operations again, because the abort only ended what ran.
     */
    @Test
    fun `an operation can start after an abort`() {
        addMedia("one")
        ProjectManager.save(directory.resolve("project.hai"), null) {}
        ProjectManager.abort()
        val done = Done<Unit>()

        ProjectManager.save(directory.resolve("again.hai"), null, done.callback())
        pump { done.ended }

        assertTrue(done.result!!.isSuccess)
        assertEquals(directory.resolve("again.hai"), ProjectManager.projectFile)
    }

    /**
     * Use case: the operations belong to the FX thread and are refused on any other thread, also the new ones.
     */
    @Test
    fun `the operations are refused on another thread`() {
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.export(emptyList()) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.import(root, emptyList()) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.abort() }

        ProjectManager.threadCheck = { true }
        assertFalse(ProjectManager.isBusy)
    }

    /**
     * Use case: the exception of a refused start names the refused operation.
     */
    @Test
    fun `the refusal names the operation`() {
        val done = Done<Unit>()
        ProjectManager.save(directory.resolve("project.hai"), null, done.callback())

        val error = assertThrows(OperationInProgressException::class.java) { ProjectManager.reset() }

        assertTrue(error.message!!.contains("reset"))
        pump { done.ended }
    }

    /**
     * Use case: a project that must not be written - its medium has no content - fails the save with the exception type of
     * the library, as the synchronous call threw it, and the held file stays the previous one.
     */
    @Test
    fun `a project that must not be written fails the save with its exception`() {
        val file = savedProject("project.hai", null, "one")
        ProjectManager.projectProperty.set(
            Project(media = mutableListOf(ProjectMedia(name = "No content", history = mutableListOf(HistoryEntry(extension = "png"))))),
        )
        val done = Done<Unit>()

        ProjectManager.save(directory.resolve("target.hai"), null, done.callback())
        pump { done.ended }

        assertTrue(done.result!!.exceptionOrNull() is InvalidProjectFileException)
        assertFalse(ProjectManager.saving)
        assertEquals(file, ProjectManager.projectFile)
        assertFalse(Files.exists(directory.resolve("target.hai")))
    }
}
