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

package org.pcsoft.app.hocal.app.ui.window

import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.ImageEditorWindowStatus
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.medium
import org.pcsoft.app.hocal.app.ui.component.provider.editor.CropController
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageRegion
import org.pcsoft.app.hocal.app.ui.component.provider.editor.RectangleShape
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Tests of [ImageEditorWindowController]: the edits, pictures and state of the image editor, without the window. The
 * project is the file `fixtures/images.hai` of the test resources with the media "Picture" and "Broken".
 */
@ExtendWith(ApplicationExtension::class)
class ImageEditorWindowControllerTest {

    @TempDir
    private lateinit var directory: Path

    private val controller = ImageEditorWindowController()
    private val failures = LinkedBlockingQueue<ImageEditFailure>()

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
        val file = Files.createTempFile("hocal-editor", ".hai")
        ImageEditorWindowControllerTest::class.java.getResourceAsStream("/fixtures/images.hai")!!.use {
            Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING)
        }
        ProjectManagerSupport.load(file)
        Files.delete(file)
        picture = ProjectManager.projectProperty.mediaModels.first { it.name == "Picture" }
        broken = ProjectManager.projectProperty.mediaModels.first { it.name == "Broken" }
    }

    /** Leaves an empty project behind. */
    @AfterEach
    fun cleanUp() {
        onFx { ProjectManager.reset() }
    }

    /**
     * Use case: the picture of a version is read; content that is no image gives a picture in the state of an error.
     */
    @Test
    fun thePictureOfAVersionIsRead() {
        assertFalse(onFx { controller.image(picture.historyModels.last()).isError })
        assertTrue(onFx { controller.image(broken.historyModels.last()).isError })
    }

    /**
     * Use case: an edit is computed in the background and becomes the next version of the medium.
     */
    @Test
    fun anEditBecomesTheNextVersion() {
        val versions = onFx { picture.historyModels.size }

        onFx { controller.edit(picture, crop()) { failures.add(it) } }
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) {
            onFx { AsyncTasks.tasks.none { it.priority == TaskPriority.MEDIUM } }
        }

        assertEquals(versions + 1, onFx { picture.historyModels.size })
        assertEquals("Crop", onFx { picture.historyModels.last().name })
        assertEquals(CropEntryData(0, 0, 1, 1), onFx { picture.historyModels.last().data })
        assertTrue(failures.isEmpty())
    }

    /**
     * Use case: an edit of a version that cannot be read is reported and counted as failed; nothing is stored.
     */
    @Test
    fun aFailedEditIsReportedAndCounted() {
        val failed = ImageEditorWindowController.failedEdits

        onFx { controller.edit(broken, crop()) { failures.add(it) } }
        val failure = checkNotNull(failures.poll(30, TimeUnit.SECONDS)) { "The failure was not reported" }

        assertTrue(failure is ImageEditFailure.NotStored)
        assertEquals(failed + 1, ImageEditorWindowController.failedEdits)
        assertEquals(1, onFx { broken.historyModels.size })
    }

    /**
     * Use case: a medium with as many versions as allowed takes no further one; this is reported at once.
     */
    @Test
    fun aFullMediumTakesNoFurtherVersion() {
        val full = onFx {
            val project = ProjectManager.projectProperty
            project.media = project.media + medium(700, "Full", *Array(1000) { "png" })
            project.mediaModels.first { it.name == "Full" }
        }
        val failed = ImageEditorWindowController.failedEdits

        onFx { controller.edit(full, crop()) { failures.add(it) } }

        assertEquals(ImageEditFailure.Full, failures.poll())
        assertEquals(failed + 1, ImageEditorWindowController.failedEdits)
    }

    /**
     * Use case: an edit that waits for its turn is cancelled: it is never computed, nothing is stored and nothing is
     * reported as failed.
     */
    @Test
    fun aWaitingEditIsCancelled() {
        val versions = onFx { picture.historyModels.size }
        val release = CountDownLatch(1)
        try {
            val id = onFx {
                AsyncTasks.submit(asyncTask(TaskKinds.FILTER, TaskPriority.MEDIUM) { asyncStep { release.await() } })
                controller.edit(picture, crop()) { failures.add(it) }
                AsyncTasks.tasks.single { it.tag == picture.id }.id
            }

            onFx { controller.cancelTask(id) }

            assertTrue(onFx { AsyncTasks.tasks.none { it.id == id } })
        } finally {
            release.countDown()
        }
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) {
            onFx { AsyncTasks.tasks.none { it.priority == TaskPriority.MEDIUM } }
        }
        assertEquals(versions, onFx { picture.historyModels.size })
        assertTrue(failures.isEmpty())
    }

    /**
     * Use case: the state of the window is written into its file and read from it again.
     */
    @Test
    fun theStateOfTheWindowIsKeptInItsFile() {
        onFx { controller.useFiles(directory.resolve("status.yaml")) }

        onFx { controller.saveStatus(ImageEditorWindowStatus(maximized = true, zoom = 1.5)) }

        assertTrue(Files.exists(directory.resolve("status.yaml")))
        val read = onFx { controller.loadStatus() }
        assertTrue(read.maximized)
        assertEquals(1.5, read.zoom)
    }

    private fun crop() = CropController(RectangleShape).request(ImageRegion(0, 0, 1, 1), "Crop")

    // The project and its models belong to the FX thread.
    private fun <T> onFx(action: () -> T): T = WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)
}
