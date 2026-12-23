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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.fx.model.ExportItem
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
 * Tests of [MediaExport], the plan behind "Export" of the main window: which medium goes into which file. The files
 * themselves are written by the [ProjectManager] in the background, which its own tests cover. The project is the file
 * `fixtures/images.hai` of the test resources with the media "Picture" and "Broken", both with the extension `png`. The
 * choosers of the window are dialogs of the system that a test cannot operate, so the window is not part of this test and
 * the answer of the question about a collision is passed in as a value.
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
        ProjectManagerSupport.load(file)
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

    // The models belong to the FX thread, so everything that reads them runs there.
    private fun <T> onFx(action: () -> T): T = WaitForAsyncUtils.asyncFx(Callable { action() }).get()

    private fun planFolder(vararg media: ProjectMediaModel, answer: ExportCollision, asked: MutableList<List<String>> = ArrayList()): List<ExportItem>? =
        onFx { MediaExport.toFolder(media.toList(), folder) { asked.add(it); answer } }

    private fun names(plan: List<ExportItem>?): List<String> = plan!!.map { it.target.fileName.toString() }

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
     * Use case: one medium is exported into a chosen file; the plan names exactly that file for that medium, and planning
     * writes nothing and does not mark the project as having unsaved changes.
     */
    @Test
    fun oneMediumIsPlannedIntoTheChosenFile() {
        val target = folder.resolve("chosen.dat")

        val plan = MediaExport.toFile(picture, target)

        assertEquals(1, plan.size)
        assertSame(picture, plan[0].medium)
        assertEquals(target, plan[0].target)
        assertFalse(Files.exists(target))
        assertFalse(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: several media are exported into a folder, each under its stored name and extension; nothing is asked
     * without a collision.
     */
    @Test
    fun severalMediaAreFilesUnderTheirNames() {
        val asked = ArrayList<List<String>>()
        val plan = planFolder(picture, broken, answer = ExportCollision.CANCEL, asked = asked)

        assertEquals(listOf("Picture.png", "Broken.png"), names(plan))
        assertSame(picture, plan!![0].medium)
        assertSame(broken, plan[1].medium)
        assertEquals(folder, plan[0].target.parent)
        assertEquals(emptyList<List<String>>(), asked)
    }

    /**
     * Use case: a file of the name exists already and the user chooses "Rename": the question is asked ONCE with the
     * name of the file, and the exported file gets the lowest number in brackets in front of the extension that neither
     * exists nor is used.
     */
    @Test
    fun collisionRenameChoosesAFreeName() {
        Files.writeString(folder.resolve("Picture.png"), "old")
        Files.writeString(folder.resolve("Picture (2).png"), "older")
        val asked = ArrayList<List<String>>()

        val plan = planFolder(picture, broken, answer = ExportCollision.RENAME, asked = asked)

        assertEquals(listOf(listOf("Picture.png")), asked)
        assertEquals(listOf("Picture (3).png", "Broken.png"), names(plan))
    }

    /**
     * Use case: a file of the name exists already and the user chooses "Overwrite": the plan names the existing file.
     */
    @Test
    fun collisionOverwriteNamesTheExistingFile() {
        Files.writeString(folder.resolve("Picture.png"), "old")

        val plan = planFolder(picture, broken, answer = ExportCollision.OVERWRITE)

        assertEquals(listOf("Picture.png", "Broken.png"), names(plan))
    }

    /**
     * Use case: a file of the name exists already and the user chooses "Skip": that medium is left out of the plan, the
     * others stay in it.
     */
    @Test
    fun collisionSkipLeavesTheMediumOut() {
        Files.writeString(folder.resolve("Picture.png"), "old")

        val plan = planFolder(picture, broken, answer = ExportCollision.SKIP)

        assertEquals(listOf("Broken.png"), names(plan))
    }

    /**
     * Use case: a file of the name exists already and the user cancels: there is no plan at all, so not even the media
     * without a collision are written.
     */
    @Test
    fun collisionCancelGivesNoPlan() {
        Files.writeString(folder.resolve("Picture.png"), "old")

        assertNull(planFolder(picture, broken, answer = ExportCollision.CANCEL))
    }

    /**
     * Use case: two media of the same name (without regard to case) in one export cannot share a file; the second gets a
     * number even though no file of that name exists yet.
     */
    @Test
    fun mediaOfTheSameNameGetDifferentFiles() {
        val project = ProjectManager.projectProperty
        fx { project.media = project.media + medium(720, "picture", "png") }
        val other = project.mediaModels.first { it.name == "picture" }

        val plan = planFolder(picture, other, answer = ExportCollision.RENAME)

        assertEquals(listOf("Picture.png", "picture (2).png"), names(plan))
    }
}
