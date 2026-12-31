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

import javafx.beans.binding.Bindings
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException
import org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries

/**
 * Tests of [ProjectManager]. The manager is a singleton, so every test starts and ends on a fresh empty project and
 * with a thread check that accepts the test thread, which is no FX thread.
 */
class ProjectManagerTest {

    private val oldTime = Instant.parse("2020-01-01T10:00:00Z")

    private val originalCheck = ProjectManager.threadCheck

    private val entryId = UUID.fromString("00000000-0000-4000-8000-000000000001")

    private val content = "content of the sunset".toByteArray()

    /** Directory of the test; the temporary files of the media stores are redirected into its `tmp` folder. */
    @TempDir
    lateinit var directory: Path

    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    private val tempFolder: Path
        get() = directory.resolve("tmp").also(Files::createDirectories)

    /** Number of temporary directories of media stores that exist right now. */
    private fun storeDirectories(): Int = tempFolder.listDirectoryEntries("hocal-media-*").size

    /** Redirects the temporary files of the media stores, so a test sees exactly its own. */
    private fun redirectTempFiles() {
        System.setProperty("java.io.tmpdir", tempFolder.toString())
    }

    /** A fixed, distinct modification time that tells the project of [label] from every other one. */
    private fun stamp(label: String): Instant = Instant.ofEpochSecond(1_700_000_000L + label.hashCode().toLong().and(0xFFFFFF))

    private val renamedTime = Instant.parse("2021-06-01T10:00:00Z")

    private fun mediaProject(name: String, id: UUID = entryId): Project {
        val entry = HistoryEntry(id, "png", oldTime)
        return Project(
            info = ProjectInfo(oldTime, stamp(name)),
            media = mutableListOf(ProjectMedia(UUID.fromString("00000000-0000-4000-8000-000000000002"), "Sunset", mutableListOf(entry))),
        )
    }

    /** Writes a project file with one medium of [content] named [name] into the directory of the test. */
    private fun projectFile(name: String, fileName: String = "$name.hai", password: String? = null): Path {
        val file = directory.resolve(fileName)
        EncryptedTempMediaStore(directory).use { store ->
            store.write(entryId, content)
            ProjectFileWriter().write(mediaProject(name), store, file, password?.toCharArray())
        }
        directory.listDirectoryEntries("hocal-media-*").forEach { it.toFile().deleteRecursively() }
        return file
    }

    private fun currentContent(): ByteArray {
        val entry = ProjectManager.projectProperty.mediaModels[0].historyModels[0]
        return ProjectManager.resolveContent(entry).use { it.readAllBytes() }
    }

    /** Lets the test thread pass as FX thread and starts on an empty project. */
    @BeforeEach
    fun allowTestThread() {
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
    }

    /** Leaves an empty project behind and restores the original check of the FX thread. */
    @AfterEach
    fun restoreThreadCheck() {
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        ProjectManager.threadCheck = originalCheck
    }

    private fun changedProject(): Project = Project(
        info = ProjectInfo(oldTime, oldTime),
        folders = mutableListOf(ProjectFolder(name = "Old folder")),
    )

    /**
     * Use case: a started application holds an empty project without a file.
     */
    @Test
    fun `manager starts with an empty project and no file`() {
        val project = ProjectManager.projectProperty.get()!!
        assertTrue(project.folders.isEmpty())
        assertTrue(project.media.isEmpty())
        assertNull(ProjectManager.projectFile)
        assertNull(ProjectManager.projectFileProperty.get())
    }

    /**
     * Use case: "New" replaces the project but the property stays the very same object, so no component has to be
     * bound again.
     */
    @Test
    fun `reset keeps the identity of the project property`() {
        val property = ProjectManager.projectProperty
        ProjectManager.reset()
        assertSame(property, ProjectManager.projectProperty)
    }

    /**
     * Use case: "New" discards a changed project; a new empty project with new times takes its place.
     */
    @Test
    fun `reset replaces a changed project by an empty one with new times`() {
        ProjectManager.projectProperty.set(changedProject())
        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)

        ProjectManager.reset()

        val project = ProjectManager.projectProperty.get()!!
        assertTrue(project.folders.isEmpty())
        assertTrue(project.media.isEmpty())
        assertTrue(ProjectManager.projectProperty.folderModels.isEmpty())
        assertNotEquals(oldTime, project.info.created)
        assertNotEquals(oldTime, project.info.modified)
    }

    /**
     * Use case: "New" is reported to everything that watches the project: the property itself and a binding on the
     * project modification time, which stays valid after the exchange.
     */
    @Test
    fun `reset fires the root and keeps existing bindings`() {
        ProjectManager.projectProperty.set(changedProject())
        val modified = Bindings.createObjectBinding(
            { ProjectManager.projectProperty.info?.modified },
            ProjectManager.projectProperty,
        )
        var rootChanges = 0
        ProjectManager.projectProperty.addListener { rootChanges++ }
        var modifiedChanges = 0
        modified.addListener { _, _, _ -> modifiedChanges++ }
        assertEquals(oldTime, modified.get())

        ProjectManager.reset()

        assertEquals(1, rootChanges)
        assertNotEquals(oldTime, modified.get())
        assertEquals(1, modifiedChanges)
    }

    /**
     * Use case: "New" from a template starts a project that holds the empty folders of the template in their order, with
     * the folders inside of them; they belong to the new project, so it has no unsaved changes.
     */
    @Test
    fun `reset with a folder structure creates the nested folders without unsaved changes`() {
        ProjectManager.markModified()

        ProjectManager.reset(
            listOf(
                FolderStructure("Scenes", listOf(FolderStructure("Drafts"), FolderStructure("Final"))),
                FolderStructure("Sound"),
            ),
        )

        val project = ProjectManager.projectProperty.get()!!
        assertEquals(listOf("Scenes", "Sound"), project.folders.map { it.name })
        assertEquals(listOf("Scenes", "Sound"), ProjectManager.projectProperty.folderModels.map { it.name })
        assertEquals(listOf("Drafts", "Final"), project.folders[0].folders.map { it.name })
        assertTrue(project.folders[1].folders.isEmpty())
        assertTrue(project.media.isEmpty())
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a folder name on any level that is invalid, or used twice among its siblings without regard to case, is
     * refused before anything is changed; the open project and its unsaved changes stay.
     */
    @Test
    fun `reset refuses invalid or duplicate folder names and keeps the project`() {
        ProjectManager.projectProperty.set(changedProject())
        ProjectManager.markModified()
        val project = ProjectManager.projectProperty.get()

        listOf(
            listOf(FolderStructure("")),
            listOf(FolderStructure("Images"), FolderStructure("a/b")),
            listOf(FolderStructure(" Images")),
            listOf(FolderStructure("Images"), FolderStructure("images")),
            listOf(FolderStructure("Images", listOf(FolderStructure("a:b")))),
            listOf(FolderStructure("Images", listOf(FolderStructure("Raw"), FolderStructure("raw")))),
        ).forEach {
            assertThrows(IllegalArgumentException::class.java, { ProjectManager.reset(it) }, "Structure $it")
        }

        assertSame(project, ProjectManager.projectProperty.get())
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a call from a thread that is no FX thread is rejected and does not touch the project.
     */
    @Test
    fun `reset is rejected outside of the FX thread`() {
        ProjectManager.projectProperty.set(changedProject())
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.reset() }

        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)
    }

    /**
     * Use case: loading a valid project file replaces the project, the held file and the media content at once.
     */
    @Test
    fun `load of a valid file replaces project, file and content`() {
        val file = projectFile("Loaded")

        ProjectManager.loadAndWait(file)

        assertEquals(stamp("Loaded"), ProjectManager.projectProperty.info!!.modified)
        assertEquals(1, ProjectManager.projectProperty.mediaModels.size)
        assertEquals(file, ProjectManager.projectFile)
        assertEquals(file, ProjectManager.projectFileProperty.get())
        assertArrayEquals(content, currentContent())
    }

    /**
     * Use case: loading an invalid file fails with a typed error and leaves the project, the held file and the media
     * content of the previously loaded project exactly as they were.
     */
    @Test
    fun `load of an invalid file keeps project, file and content`() {
        redirectTempFiles()
        val good = projectFile("Good")
        ProjectManager.loadAndWait(good)
        val broken = directory.resolve("broken.hai")
        Files.write(broken, "this is no project file".toByteArray())
        val project = ProjectManager.projectProperty.get()
        val directories = storeDirectories()

        assertThrows(InvalidProjectFileException::class.java) { ProjectManager.loadAndWait(broken) }

        assertSame(project, ProjectManager.projectProperty.get())
        assertEquals(stamp("Good"), ProjectManager.projectProperty.info!!.modified)
        assertEquals(good, ProjectManager.projectFile)
        assertArrayEquals(content, currentContent())
        assertEquals(directories, storeDirectories())
    }

    /**
     * Use case: a file that does not exist is a plain file system error, and nothing changes.
     */
    @Test
    fun `load of a missing file fails and keeps the project`() {
        ProjectManager.projectProperty.set(changedProject())

        assertThrows(java.io.IOException::class.java) { ProjectManager.loadAndWait(directory.resolve("missing.hai")) }

        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: every successful load discards the media store of the previous project, so no temporary directory
     * is left behind by repeated opening.
     */
    @Test
    fun `load discards the media store of the previous project`() {
        redirectTempFiles()
        val first = projectFile("First")
        val second = projectFile("Second")

        ProjectManager.loadAndWait(first)
        assertEquals(1, storeDirectories())
        ProjectManager.loadAndWait(second)

        assertEquals(1, storeDirectories())
        assertEquals(stamp("Second"), ProjectManager.projectProperty.info!!.modified)
        assertArrayEquals(content, currentContent())
    }

    /**
     * Use case: "Save" without a held file cannot know where to write; it is rejected and the caller has to choose a
     * file and use `save(file)`, which is the very same write.
     */
    @Test
    fun `save without a held file is rejected and writes nothing`() {
        ProjectManager.projectProperty.set(changedProject())

        assertThrows(IllegalStateException::class.java) { ProjectManager.saveAndWait() }

        assertNull(ProjectManager.projectFile)
        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)
        assertTrue(directory.listDirectoryEntries("*.hai").isEmpty())
    }

    /**
     * Use case: "Save As" writes the project to the chosen file and holds it from then on; reading the file again
     * gives the saved project.
     */
    @Test
    fun `save to a file writes it and holds it`() {
        ProjectManager.projectProperty.set(changedProject())
        val target = directory.resolve("target.hai")

        ProjectManager.saveAndWait(target)

        assertEquals(target, ProjectManager.projectFile)
        assertTrue(target.exists())
        ProjectManager.reset()
        ProjectManager.loadAndWait(target)
        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)
        assertEquals("Old folder", ProjectManager.projectProperty.folderModels[0].name)
    }

    /**
     * Use case: "Save" of a project that was loaded writes the changes back into the held file, together with the
     * media content the project carries.
     */
    @Test
    fun `save writes the changed project into the held file`() {
        val file = projectFile("Loaded")
        ProjectManager.loadAndWait(file)
        ProjectManager.projectProperty.info!!.modified = renamedTime

        ProjectManager.saveAndWait()

        ProjectManager.reset()
        ProjectManager.loadAndWait(file)
        assertEquals(renamedTime, ProjectManager.projectProperty.info!!.modified)
        assertArrayEquals(content, currentContent())
    }

    /**
     * Use case: a project that must not be written - its medium has no content - fails with a typed error; a held
     * file stays the previous one, the file that was asked for does not come into existence.
     */
    @Test
    fun `failed save keeps the held file`() {
        val file = projectFile("Loaded")
        ProjectManager.loadAndWait(file)
        ProjectManager.projectProperty.set(mediaProject("No content", UUID.fromString("00000000-0000-4000-8000-000000000003")))
        val target = directory.resolve("target.hai")

        assertThrows(InvalidProjectFileException::class.java) { ProjectManager.saveAndWait(target) }

        assertEquals(file, ProjectManager.projectFile)
        assertFalse(target.exists())
        assertEquals(stamp("No content"), ProjectManager.projectProperty.info!!.modified)
    }

    /**
     * Use case: a failed first save leaves a new project without a held file.
     */
    @Test
    fun `failed first save leaves no held file`() {
        ProjectManager.projectProperty.set(mediaProject("No content"))

        assertThrows(InvalidProjectFileException::class.java) { ProjectManager.saveAndWait(directory.resolve("target.hai")) }

        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: "New" after a load forgets the held file, discards the media content and deletes the temporary
     * directory of the discarded media store.
     */
    @Test
    fun `reset clears the held file and the media store`() {
        redirectTempFiles()
        ProjectManager.loadAndWait(projectFile("Loaded"))
        val entry = ProjectManager.projectProperty.mediaModels[0].historyModels[0]
        assertEquals(1, storeDirectories())

        ProjectManager.reset()

        assertNull(ProjectManager.projectFile)
        assertNull(ProjectManager.projectFileProperty.get())
        assertEquals(0, storeDirectories())
        assertThrows(NoSuchElementException::class.java) { ProjectManager.resolveContent(entry) }
    }

    /**
     * Use case: the content of a loaded project is resolved by the entry of its history, as a stream and never as a
     * path.
     */
    @Test
    fun `resolveContent gives the content of a loaded entry`() {
        ProjectManager.loadAndWait(projectFile("Loaded"))

        assertArrayEquals(content, currentContent())
    }

    /**
     * Use case: a newly created project holds no content yet; an entry that has none is reported, not answered with
     * something made up.
     */
    @Test
    fun `resolveContent reports an entry without content in a new project`() {
        ProjectManager.projectProperty.set(mediaProject("New"))
        val entry = ProjectManager.projectProperty.mediaModels[0].historyModels[0]

        assertThrows(NoSuchElementException::class.java) { ProjectManager.resolveContent(entry) }
    }

    /**
     * Use case: a call from a thread that is no FX thread is rejected by every operation and touches nothing.
     */
    @Test
    fun `file operations are rejected outside of the FX thread`() {
        val file = projectFile("Loaded")
        ProjectManager.loadAndWait(file)
        val entry = ProjectManager.projectProperty.mediaModels[0].historyModels[0]
        val target = directory.resolve("target.hai")
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.loadAndWait(projectFile("Other")) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.saveAndWait() }
        assertThrows(IllegalStateException::class.java) { ProjectManager.saveAndWait(target) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.resolveContent(entry) }

        assertEquals(stamp("Loaded"), ProjectManager.projectProperty.info!!.modified)
        assertEquals(file, ProjectManager.projectFile)
        assertFalse(target.exists())
    }

    /**
     * Use case: the check whether a file needs a password reads only the plain header; it tells an encrypted file
     * from a plain one without a password and without touching the open project.
     */
    @Test
    fun `requiresPassword tells an encrypted file from a plain one`() {
        val plain = projectFile("Plain")
        val secret = projectFile("Secret", password = "secret")
        ProjectManager.projectProperty.set(changedProject())

        assertFalse(ProjectManager.requiresPassword(plain))
        assertTrue(ProjectManager.requiresPassword(secret))

        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: a file that is no project file has no readable header; the check reports it with a typed error.
     */
    @Test
    fun `requiresPassword rejects a file without a header`() {
        val broken = directory.resolve("broken.hai")
        Files.write(broken, "this is no project file".toByteArray())

        assertThrows(InvalidProjectFileException::class.java) { ProjectManager.requiresPassword(broken) }
    }

    /**
     * Use case: an encrypted file opens with the right password; the password array is wiped afterwards.
     */
    @Test
    fun `load of an encrypted file with the right password`() {
        val file = projectFile("Secret", password = "secret")
        val password = "secret".toCharArray()

        ProjectManager.loadAndWait(file, password)

        assertEquals(stamp("Secret"), ProjectManager.projectProperty.info!!.modified)
        assertEquals(file, ProjectManager.projectFile)
        assertArrayEquals(content, currentContent())
        assertTrue(password.all { it == '\u0000' })
    }

    /**
     * Use case: a wrong password is refused with a typed error; the open project, the held file and the content stay
     * as they were, and the password array is wiped all the same.
     */
    @Test
    fun `load with a wrong password keeps project, file and content`() {
        redirectTempFiles()
        val good = projectFile("Good")
        ProjectManager.loadAndWait(good)
        val secret = projectFile("Secret", password = "secret")
        val password = "wrong".toCharArray()
        val directories = storeDirectories()

        assertThrows(WrongProjectPasswordException::class.java) { ProjectManager.loadAndWait(secret, password) }

        assertEquals(stamp("Good"), ProjectManager.projectProperty.info!!.modified)
        assertEquals(good, ProjectManager.projectFile)
        assertArrayEquals(content, currentContent())
        assertEquals(directories, storeDirectories())
        assertTrue(password.all { it == '\u0000' })
    }

    /**
     * Use case: an encrypted file opened without any password is refused with a typed error and changes nothing.
     */
    @Test
    fun `load of an encrypted file without a password is refused`() {
        ProjectManager.projectProperty.set(changedProject())

        assertThrows(ProjectPasswordRequiredException::class.java) {
            ProjectManager.loadAndWait(projectFile("Secret", password = "secret"))
        }

        assertEquals(oldTime, ProjectManager.projectProperty.info!!.modified)
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: a plain file given a password is simply opened; the password is not needed and wiped.
     */
    @Test
    fun `load of a plain file ignores a given password`() {
        val password = "unused".toCharArray()

        ProjectManager.loadAndWait(projectFile("Plain"), password)

        assertEquals(stamp("Plain"), ProjectManager.projectProperty.info!!.modified)
        assertTrue(password.all { it == '\u0000' })
    }

    /**
     * Use case: "Save As" with a password writes an encrypted file that opens again with this password, content
     * included, and the password array is wiped.
     */
    @Test
    fun `save with a password round trips`() {
        ProjectManager.loadAndWait(projectFile("Plain"))
        val target = directory.resolve("secret.hai")
        val password = "secret".toCharArray()

        ProjectManager.saveAndWait(target, password)

        assertTrue(password.all { it == '\u0000' })
        assertEquals(target, ProjectManager.projectFile)
        assertTrue(ProjectManager.requiresPassword(target))
        ProjectManager.reset()
        ProjectManager.loadAndWait(target, "secret".toCharArray())
        assertEquals(stamp("Plain"), ProjectManager.projectProperty.info!!.modified)
        assertArrayEquals(content, currentContent())
    }

    /**
     * Use case: "Save" of a loaded encrypted file writes it encrypted with the same password again, without the caller
     * giving it; the file opens with that password afterwards and the changes are in it.
     */
    @Test
    fun `save into the held file keeps an encrypted file encrypted`() {
        val file = projectFile("Secret", password = "secret")
        ProjectManager.loadAndWait(file, "secret".toCharArray())
        assertTrue(ProjectManager.isFileEncrypted)
        ProjectManager.projectProperty.info!!.modified = renamedTime

        ProjectManager.saveAndWait()

        assertTrue(ProjectManager.requiresPassword(file))
        ProjectManager.loadAndWait(file, "secret".toCharArray())
        assertEquals(renamedTime, ProjectManager.projectProperty.info!!.modified)
        assertArrayEquals(content, currentContent())
    }

    /**
     * Use case: a file that was saved with a password remembers it, so the next "Save" into that file stays
     * encrypted.
     */
    @Test
    fun `save after save to a file with a password stays encrypted`() {
        val target = directory.resolve("secret.hai")
        ProjectManager.projectProperty.set(changedProject())
        ProjectManager.saveAndWait(target, "secret".toCharArray())
        ProjectManager.projectProperty.info!!.modified = renamedTime

        ProjectManager.saveAndWait()

        assertTrue(ProjectManager.isFileEncrypted)
        ProjectManager.reset()
        ProjectManager.loadAndWait(target, "secret".toCharArray())
        assertEquals(renamedTime, ProjectManager.projectProperty.info!!.modified)
    }

    /**
     * Use case: a plain file stays plain on "Save"; a password given to a plain file when it is loaded is not
     * remembered.
     */
    @Test
    fun `save into a plain file stays plain`() {
        val file = projectFile("Plain")
        ProjectManager.loadAndWait(file, "unused".toCharArray())
        assertFalse(ProjectManager.isFileEncrypted)

        ProjectManager.saveAndWait()

        assertFalse(ProjectManager.requiresPassword(file))
    }

    /**
     * Use case: "Save As" without a password into another file removes the protection, also for the following "Save".
     */
    @Test
    fun `save to a file without a password forgets the remembered password`() {
        ProjectManager.loadAndWait(projectFile("Secret", password = "secret"), "secret".toCharArray())
        val target = directory.resolve("plain.hai")

        ProjectManager.saveAndWait(target)
        ProjectManager.saveAndWait()

        assertFalse(ProjectManager.isFileEncrypted)
        assertFalse(ProjectManager.requiresPassword(target))
    }

    /**
     * Use case: "New" forgets the file and its password; the next first save has to choose both again.
     */
    @Test
    fun `reset forgets the remembered password`() {
        ProjectManager.loadAndWait(projectFile("Secret", password = "secret"), "secret".toCharArray())

        ProjectManager.reset()

        assertFalse(ProjectManager.isFileEncrypted)
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: a load that fails (wrong password) leaves the held file and its remembered password untouched, so the
     * following "Save" still writes the open project encrypted.
     */
    @Test
    fun `failed load keeps the remembered password`() {
        val file = projectFile("Secret", password = "secret")
        ProjectManager.loadAndWait(file, "secret".toCharArray())
        val other = projectFile("Other", password = "other")

        assertThrows(WrongProjectPasswordException::class.java) { ProjectManager.loadAndWait(other, "wrong".toCharArray()) }
        ProjectManager.saveAndWait()

        assertEquals(file, ProjectManager.projectFile)
        assertTrue(ProjectManager.isFileEncrypted)
        ProjectManager.loadAndWait(file, "secret".toCharArray())
        assertEquals(stamp("Secret"), ProjectManager.projectProperty.info!!.modified)
    }

    /**
     * Use case: a "Save As" that fails leaves the held file and its remembered password untouched.
     */
    @Test
    fun `failed save to a file keeps the remembered password`() {
        val file = projectFile("Secret", password = "secret")
        ProjectManager.loadAndWait(file, "secret".toCharArray())
        ProjectManager.projectProperty.set(mediaProject("No content", UUID.fromString("00000000-0000-4000-8000-000000000003")))

        assertThrows(InvalidProjectFileException::class.java) {
            ProjectManager.saveAndWait(directory.resolve("target.hai"), "other".toCharArray())
        }

        assertEquals(file, ProjectManager.projectFile)
        assertTrue(ProjectManager.isFileEncrypted)
    }

    /**
     * Use case: a save that fails still wipes the password array; the held file stays the previous one.
     */
    @Test
    fun `failed save with a password wipes it`() {
        val file = projectFile("Loaded")
        ProjectManager.loadAndWait(file)
        ProjectManager.projectProperty.set(mediaProject("No content", UUID.fromString("00000000-0000-4000-8000-000000000003")))
        val password = "secret".toCharArray()

        assertThrows(InvalidProjectFileException::class.java) { ProjectManager.saveAndWait(directory.resolve("target.hai"), password) }

        assertTrue(password.all { it == '\u0000' })
        assertEquals(file, ProjectManager.projectFile)
    }

    /**
     * Use case: a call from a thread that is no FX thread is rejected, and the password array is wiped all the same.
     */
    @Test
    fun `password operations are rejected outside of the FX thread and wipe the password`() {
        val file = projectFile("Secret", password = "secret")
        ProjectManager.threadCheck = { false }
        val loadPassword = "secret".toCharArray()
        val savePassword = "secret".toCharArray()

        assertThrows(IllegalStateException::class.java) { ProjectManager.requiresPassword(file) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.loadAndWait(file, loadPassword) }
        assertThrows(IllegalStateException::class.java) { ProjectManager.saveAndWait(directory.resolve("t.hai"), savePassword) }

        assertTrue(loadPassword.all { it == '\u0000' })
        assertTrue(savePassword.all { it == '\u0000' })
        assertNull(ProjectManager.projectFile)
    }

    /**
     * Use case: a new project has no unsaved changes; marking it modified sets the flag, and the property reports the
     * change to a listener exactly once.
     */
    @Test
    fun `markModified sets the unsaved changes`() {
        var changes = 0
        ProjectManager.hasUnsavedChangesProperty.addListener { _ -> changes++ }
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.markModified()
        ProjectManager.markModified()

        assertTrue(ProjectManager.hasUnsavedChanges)
        assertEquals(1, changes)
    }

    /**
     * Use case: "New" discards the project and with it its unsaved changes.
     */
    @Test
    fun `reset clears the unsaved changes`() {
        ProjectManager.markModified()

        ProjectManager.reset()

        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a loaded file replaces the project, so the loaded project is clean; a file that cannot be loaded
     * leaves the unsaved changes of the project that stays.
     */
    @Test
    fun `load clears the unsaved changes and a failed load keeps them`() {
        ProjectManager.markModified()
        val broken = directory.resolve("broken.hai")
        Files.writeString(broken, "this is not a project file")

        assertThrows(java.io.IOException::class.java) { ProjectManager.loadAndWait(broken) }
        assertTrue(ProjectManager.hasUnsavedChanges)

        ProjectManager.loadAndWait(projectFile("Plain"))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: "Save" and "Save As" write the project, so nothing is unsaved afterwards; a save that fails keeps the
     * unsaved changes.
     */
    @Test
    fun `save clears the unsaved changes and a failed save keeps them`() {
        ProjectManager.loadAndWait(projectFile("Loaded"))
        ProjectManager.markModified()
        ProjectManager.saveAndWait()
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.markModified()
        ProjectManager.saveAndWait(directory.resolve("target.hai"))
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.projectProperty.set(mediaProject("No content", UUID.fromString("00000000-0000-4000-8000-000000000003")))
        ProjectManager.markModified()
        assertThrows(InvalidProjectFileException::class.java) { ProjectManager.saveAndWait(directory.resolve("other.hai")) }
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: marking from a thread that is no FX thread is rejected and leaves the flag untouched.
     */
    @Test
    fun `markModified is rejected outside of the FX thread`() {
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.markModified() }

        assertFalse(ProjectManager.hasUnsavedChanges)
    }
}
