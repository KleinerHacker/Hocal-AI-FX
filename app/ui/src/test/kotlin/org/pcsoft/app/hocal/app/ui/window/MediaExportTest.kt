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

package org.pcsoft.app.hocal.app.ui.window

import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.Callable

/**
 * Tests of [MediaExport], the work behind "Export" of the main window: the content of media of a loaded project is
 * written into files. The project is the file `fixtures/images.hai` of the test resources with the media "Picture" and
 * "Broken", both with stored content and the extension `png`; further media are added in memory, without stored content,
 * where a test needs a medium that cannot be written. The choosers of the window are dialogs of the system that a test
 * cannot operate, so the window is not part of this test and the answer of the question about a collision is passed in
 * as a value.
 */
@ExtendWith(ApplicationExtension::class)
class MediaExportTest {

    private lateinit var folder: Path
    private lateinit var picture: ProjectMediaModel
    private lateinit var broken: ProjectMediaModel

    /**
     * Loads the project file of the test resources through the project manager.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        val file = Files.createTempFile("hocal-export", ".hai")
        MediaExportTest::class.java.getResourceAsStream("/fixtures/images.hai")!!.use {
            Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
        }
        ProjectManager.load(file)
        Files.delete(file)
        picture = ProjectManager.projectProperty.mediaModels.first { it.name == "Picture" }
        broken = ProjectManager.projectProperty.mediaModels.first { it.name == "Broken" }
        folder = Files.createTempDirectory("hocal-export-folder")
    }

    /** Leaves an empty project behind and deletes the files of the test. */
    @AfterEach
    fun cleanUp() {
        fx { ProjectManager.reset() }
        folder.toFile().deleteRecursively()
    }

    // The project manager belongs to the FX thread, so everything that reads content or exports runs there.
    private fun <T> onFx(action: () -> T): T = WaitForAsyncUtils.asyncFx(Callable { action() }).get()

    private fun contentOf(medium: ProjectMediaModel): ByteArray =
        onFx { ProjectManager.resolveContent(medium.historyModels.last()).use { it.readAllBytes() } }

    private fun names(): List<String> = Files.list(folder).use { stream -> stream.map { it.fileName.toString() }.sorted().toList() }

    private fun exportToFolder(vararg media: ProjectMediaModel, answer: ExportCollision, asked: MutableList<List<String>> = ArrayList()) =
        onFx { MediaExport.toFolder(media.toList(), folder) { asked.add(it); answer } }

    /**
     * Use case: the file name an export proposes is the stored name plus the extension of the current version, which is
     * the last of the history; a medium without any version proposes its name only.
     */
    @Test
    fun proposedFileNameIsNameAndExtensionOfTheCurrentVersion() {
        assertEquals("Picture.png", MediaExport.fileName(picture))
        val project = ProjectManager.projectProperty
        fx { project.media = project.media + medium(700, "Two Versions", "png", "jpg") + medium(701, "Bare") }
        assertEquals("Two Versions.jpg", MediaExport.fileName(project.mediaModels.first { it.name == "Two Versions" }))
        assertEquals("Bare", MediaExport.fileName(project.mediaModels.first { it.name == "Bare" }))
    }

    /**
     * Use case: one medium is exported into a chosen file; the file holds exactly the stored content, and the project
     * is not marked as having unsaved changes.
     */
    @Test
    fun oneMediumIsWrittenIntoTheChosenFile() {
        val target = folder.resolve("chosen.dat")
        val failures = onFx { MediaExport.toFile(picture, target) }

        assertTrue(failures.isEmpty())
        assertArrayEquals(contentOf(picture), Files.readAllBytes(target))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: the user chose an existing file in the chooser, which asked before replacing it; the export replaces
     * its content completely.
     */
    @Test
    fun existingChosenFileIsReplaced() {
        val target = folder.resolve("chosen.dat")
        Files.writeString(target, "old content that is longer than nothing")
        onFx { MediaExport.toFile(picture, target) }

        assertArrayEquals(contentOf(picture), Files.readAllBytes(target))
    }

    /**
     * Use case: several media are exported into a folder, each under its stored name and extension; nothing is asked
     * without a collision and the project stays unmodified.
     */
    @Test
    fun severalMediaAreWrittenUnderTheirNames() {
        val asked = ArrayList<List<String>>()
        val failures = exportToFolder(picture, broken, answer = ExportCollision.CANCEL, asked = asked)

        assertTrue(failures.isEmpty())
        assertTrue(asked.isEmpty())
        assertEquals(listOf("Broken.png", "Picture.png"), names())
        assertArrayEquals(contentOf(picture), Files.readAllBytes(folder.resolve("Picture.png")))
        assertArrayEquals(contentOf(broken), Files.readAllBytes(folder.resolve("Broken.png")))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a file of the name exists already and the user chooses "Rename": the question is asked ONCE with the
     * name of the file, the existing file stays as it is and the exported one gets ` (2)` in front of the extension.
     */
    @Test
    fun collisionRenameKeepsTheExistingFile() {
        Files.writeString(folder.resolve("Picture.png"), "old")
        Files.writeString(folder.resolve("Picture (2).png"), "older")
        val asked = ArrayList<List<String>>()
        val failures = exportToFolder(picture, broken, answer = ExportCollision.RENAME, asked = asked)

        assertTrue(failures.isEmpty())
        assertEquals(listOf(listOf("Picture.png")), asked)
        assertEquals(listOf("Broken.png", "Picture (2).png", "Picture (3).png", "Picture.png"), names())
        assertEquals("old", Files.readString(folder.resolve("Picture.png")))
        assertEquals("older", Files.readString(folder.resolve("Picture (2).png")))
        assertArrayEquals(contentOf(picture), Files.readAllBytes(folder.resolve("Picture (3).png")))
    }

    /**
     * Use case: a file of the name exists already and the user chooses "Overwrite": the file gets the exported content.
     */
    @Test
    fun collisionOverwriteReplacesTheExistingFile() {
        Files.writeString(folder.resolve("Picture.png"), "old")
        val failures = exportToFolder(picture, broken, answer = ExportCollision.OVERWRITE)

        assertTrue(failures.isEmpty())
        assertEquals(listOf("Broken.png", "Picture.png"), names())
        assertArrayEquals(contentOf(picture), Files.readAllBytes(folder.resolve("Picture.png")))
    }

    /**
     * Use case: a file of the name exists already and the user chooses "Skip": that file stays, the medium is not
     * written, and the other media are.
     */
    @Test
    fun collisionSkipKeepsTheExistingFileAndWritesTheOthers() {
        Files.writeString(folder.resolve("Picture.png"), "old")
        val failures = exportToFolder(picture, broken, answer = ExportCollision.SKIP)

        assertTrue(failures.isEmpty())
        assertEquals(listOf("Broken.png", "Picture.png"), names())
        assertEquals("old", Files.readString(folder.resolve("Picture.png")))
        assertArrayEquals(contentOf(broken), Files.readAllBytes(folder.resolve("Broken.png")))
    }

    /**
     * Use case: a file of the name exists already and the user cancels: nothing is written, not even the media
     * without a collision.
     */
    @Test
    fun collisionCancelWritesNothing() {
        Files.writeString(folder.resolve("Picture.png"), "old")
        val failures = exportToFolder(picture, broken, answer = ExportCollision.CANCEL)

        assertTrue(failures.isEmpty())
        assertEquals(listOf("Picture.png"), names())
        assertEquals("old", Files.readString(folder.resolve("Picture.png")))
    }

    /**
     * Use case: a medium without stored content cannot be written; it is reported with its name, the others are
     * written, and an existing file of its name is not touched even though the user chose to overwrite.
     */
    @Test
    fun mediumWithoutContentIsReportedAndStopsNoOther() {
        val project = ProjectManager.projectProperty
        fx { project.media = project.media + medium(710, "Hollow", "png") + medium(711, "Bare") }
        val hollow = project.mediaModels.first { it.name == "Hollow" }
        val bare = project.mediaModels.first { it.name == "Bare" }
        Files.writeString(folder.resolve("Hollow.png"), "keep")

        val failures = exportToFolder(hollow, bare, picture, answer = ExportCollision.OVERWRITE)

        assertEquals(listOf("Hollow", "Bare"), failures.map { it.name })
        assertTrue(failures.all { it.cause is NoSuchElementException })
        assertEquals(listOf("Hollow.png", "Picture.png"), names())
        assertEquals("keep", Files.readString(folder.resolve("Hollow.png")))
    }

    /**
     * Use case: the target cannot be written because its folder does not exist; the error of the file system is
     * reported with the name of the medium, and no file is left behind.
     */
    @Test
    fun unwritableTargetIsReported() {
        val failures = onFx { MediaExport.toFile(picture, folder.resolve("missing").resolve("Picture.png")) }

        assertEquals(listOf("Picture"), failures.map { it.name })
        assertTrue(failures[0].cause is java.io.IOException)
        assertTrue(names().isEmpty())
    }
}
