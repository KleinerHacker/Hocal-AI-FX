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
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.awt.image.BufferedImage
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.writeText

/**
 * Tests of [ProjectManager.import]. The manager is a singleton, so every test starts and ends on a fresh empty project
 * and with a thread check that accepts the test thread, which is no FX thread.
 */
class ProjectManagerImportTest {

    private val originalCheck = ProjectManager.threadCheck

    private val originalTempDir: String? = System.getProperty("java.io.tmpdir")

    /** Directory of the test; the image files and the temporary files of the media store live below it. */
    @TempDir
    lateinit var directory: Path

    private val tempFolder: Path
        get() = directory.resolve("tmp").also(Files::createDirectories)

    private val root: ProjectContainerModel
        get() = ProjectManager.projectProperty

    /** Lets the test thread pass as FX thread, redirects the temporary files and starts on an empty project. */
    @BeforeEach
    fun prepare() {
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        System.setProperty("java.io.tmpdir", tempFolder.toString())
    }

    /** Leaves an empty project behind and restores the original check of the FX thread and the temporary directory. */
    @AfterEach
    fun restore() {
        System.setProperty("java.io.tmpdir", originalTempDir!!)
        ProjectManager.threadCheck = { true }
        ProjectManager.reset()
        ProjectManager.threadCheck = originalCheck
    }

    /**
     * Writes a picture of [size] pixels in the format [format] into the file [name] of the test directory. The picture
     * has no transparency, because the JPEG writer cannot write it.
     */
    private fun image(name: String, format: String = "png", size: Int = 2): Path {
        val file = directory.resolve(name)
        check(ImageIO.write(BufferedImage(size, size, BufferedImage.TYPE_INT_RGB), format, file.toFile()))
        return file
    }

    private fun mediaNames(target: ProjectContainerModel = root): List<String?> = target.mediaModels.map { it.name }

    private fun content(medium: ProjectMediaModel): ByteArray =
        ProjectManager.resolveContent(medium.historyModels[0]).use { it.readAllBytes() }

    /**
     * Use case: importing one image file adds one medium, named like the file without its extension, with exactly one
     * `original` history entry that carries the extension in lower case, and its content is the content of the file.
     */
    @Test
    fun `import of one file adds a medium with an original entry`() {
        val file = image("Sunset.PNG")

        val result = ProjectManager.importAndWait(root, listOf(file))

        assertTrue(result.failed.isEmpty())
        assertEquals(1, result.imported.size)
        val medium = result.imported[0]
        assertSame(root.mediaModels[0], medium)
        assertEquals("Sunset", medium.name)
        assertEquals(1, medium.historyModels.size)
        assertEquals("png", medium.historyModels[0].extension)
        assertSame(OriginalEntryData, medium.historyModels[0].data)
        assertArrayEquals(Files.readAllBytes(file), content(medium))
    }

    /**
     * Use case: importing several files adds one medium per file, in the order of the files, and the formats of the
     * image reader are all accepted.
     */
    @Test
    fun `import of several files adds one medium per file`() {
        val files = listOf(image("one.png"), image("two.jpg", "jpg"), image("three.gif", "gif"))

        val result = ProjectManager.importAndWait(root, files)

        assertTrue(result.failed.isEmpty())
        assertEquals(listOf("one", "two", "three"), mediaNames())
        assertEquals(root.mediaModels.toList(), result.imported)
        assertEquals(listOf("png", "jpg", "gif"), root.mediaModels.map { it.historyModels[0].extension })
    }

    /**
     * Use case: an import marks the project as having unsaved changes; an import that imports nothing does not.
     */
    @Test
    fun `import marks the project as modified only if something was imported`() {
        val text = directory.resolve("text.png").also { it.writeText("no picture") }

        ProjectManager.importAndWait(root, listOf(text))
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.importAndWait(root, emptyList())
        assertFalse(ProjectManager.hasUnsavedChanges)

        ProjectManager.importAndWait(root, listOf(image("picture.png")))
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a file that cannot be imported does not stop the others; every failure is reported with its file and
     * its reason - text with an image name, a name without an extension, a missing file, a folder and a file that is
     * too large.
     */
    @Test
    fun `files that cannot be imported are reported and the others are imported`() {
        val broken = directory.resolve("broken.png").also { it.writeText("this is not an image") }
        val noExtension = image("noextension.png").let { Files.move(it, directory.resolve("noextension")) }
        val missing = directory.resolve("missing.png")
        val folder = Files.createDirectory(directory.resolve("folder.png"))
        val huge = directory.resolve("huge.png")
        RandomAccessFile(huge.toFile(), "rw").use { it.setLength(512L * 1024 * 1024 + 1) }
        val good = image("good.png")

        val result = ProjectManager.importAndWait(root, listOf(broken, good, noExtension, missing, folder, huge))

        assertEquals(listOf("good"), mediaNames())
        assertEquals(
            listOf(
                ImportFailure(broken, ImportFailureReason.NOT_SUPPORTED),
                ImportFailure(noExtension, ImportFailureReason.NOT_SUPPORTED),
                ImportFailure(missing, ImportFailureReason.UNREADABLE),
                ImportFailure(folder, ImportFailureReason.UNREADABLE),
                ImportFailure(huge, ImportFailureReason.TOO_LARGE),
            ),
            result.failed,
        )
        assertEquals(1, result.imported.size)
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the media go into the container that is given - a folder gets them, the root and the other folders do
     * not.
     */
    @Test
    fun `import adds the media into the given folder`() {
        root.foldersProperty.add(ProjectFolder(name = "Folder"))
        root.foldersProperty.add(ProjectFolder(name = "Other"))
        val folder = root.folderModels[0]

        val result = ProjectManager.importAndWait(folder, listOf(image("inside.png")))

        assertEquals(listOf("inside"), mediaNames(folder))
        assertSame(folder.mediaModels[0], result.imported[0])
        assertTrue(mediaNames().isEmpty())
        assertTrue(mediaNames(root.folderModels[1]).isEmpty())
    }

    /**
     * Use case: a name that a medium of the target has already - in any case of letters - gets a number in brackets,
     * counted up; the same name in another container stays as it is.
     */
    @Test
    fun `import numbers a name that the target has already`() {
        root.foldersProperty.add(ProjectFolder(name = "Folder"))
        val one = image("Photo.png")
        val two = image("PHOTO.jpg", "jpg")

        ProjectManager.importAndWait(root, listOf(one, two))
        ProjectManager.importAndWait(root, listOf(one))
        ProjectManager.importAndWait(root.folderModels[0], listOf(one))

        assertEquals(listOf("Photo", "PHOTO (2)", "Photo (3)"), mediaNames())
        assertEquals(listOf("Photo"), mediaNames(root.folderModels[0]))
    }

    /**
     * Use case: a file name that is no valid medium name becomes one - a line break character becomes `_`, white space
     * at the ends goes, a name that is nothing but an extension stays whole, and a name of only white space becomes
     * `_`.
     */
    @Test
    fun `import turns the file name into a valid name`() {
        val files = listOf(image("a\u2028b.png"), image(" c .png"), image(".png"), image(" .png"))

        ProjectManager.importAndWait(root, files)

        assertEquals(listOf("a_b", "c", ".png", "_"), mediaNames())
    }

    /**
     * Use case: a number does not make the name longer than a name may be; a name at the limit is shortened by what the
     * number needs.
     */
    @Test
    fun `import keeps a numbered name within the length limit`() {
        val file = image("a".repeat(253) + ".p")

        ProjectManager.importAndWait(root, listOf(file, file))

        assertEquals(listOf("a".repeat(253), "a".repeat(251) + " (2)"), mediaNames())
        assertEquals(255, root.mediaModels[1].name!!.length)
    }

    /**
     * Use case: an imported medium is a medium like a loaded one - saved into a file, it comes back with its content.
     */
    @Test
    fun `an imported medium survives saving and loading`() {
        val file = image("Picture.png")
        ProjectManager.importAndWait(root, listOf(file))
        ProjectManager.projectProperty.info!!.modified = java.time.Instant.parse("2026-01-01T10:00:00Z")
        val saved = directory.resolve("imported.hai")

        ProjectManager.saveAndWait(saved)
        ProjectManager.loadAndWait(saved)

        assertEquals(listOf("Picture"), mediaNames())
        assertArrayEquals(Files.readAllBytes(file), content(root.mediaModels[0]))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the check of the content never lets a cache file of the image reader write the picture to the
     * temporary directory in the clear; only the directory of the media store is there.
     */
    @Test
    fun `import leaves no cache file of the image reader behind`() {
        ProjectManager.importAndWait(root, listOf(image("Picture.png", size = 64)))

        val entries = tempFolder.listDirectoryEntries().map { it.name }
        assertEquals(1, entries.size)
        assertTrue(entries[0].startsWith("hocal-media-"))
    }

    /**
     * Use case: a file whose content cannot be stored - the media store lost its directory - is reported as unreadable,
     * and the other files are still tried.
     */
    @Test
    fun `a file whose content cannot be stored is reported`() {
        ProjectManager.importAndWait(root, listOf(image("first.png")))
        tempFolder.listDirectoryEntries("hocal-media-*").forEach { it.toFile().deleteRecursively() }
        val second = image("second.png")

        val result = ProjectManager.importAndWait(root, listOf(second))

        assertEquals(listOf(ImportFailure(second, ImportFailureReason.UNREADABLE)), result.failed)
        assertEquals(listOf("first"), mediaNames())
    }

    /**
     * Use case: importing from a thread that is no FX thread is rejected and changes nothing.
     */
    @Test
    fun `import is rejected outside of the FX thread`() {
        val file = image("picture.png")
        ProjectManager.threadCheck = { false }

        assertThrows(IllegalStateException::class.java) { ProjectManager.importAndWait(root, listOf(file)) }

        ProjectManager.threadCheck = { true }
        assertTrue(mediaNames().isEmpty())
        assertFalse(ProjectManager.hasUnsavedChanges)
    }
}
