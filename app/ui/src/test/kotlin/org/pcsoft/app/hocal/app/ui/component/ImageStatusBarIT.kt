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

package org.pcsoft.app.hocal.app.ui.component

import javafx.event.EventHandler
import javafx.scene.Group
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.stage.Stage
import javafx.stage.Window
import org.controlsfx.control.PopOver
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.util.toFileSize
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.TaskState
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.awt.image.BufferedImage
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.imageio.ImageIO

/**
 * Integration test of the status bar of the image editor: shown in a real stage on the headless toolkit, bound to
 * imported media, so their versions have a size, and checked on the real labels, separators and the queue button.
 *
 * The component loads its bundle in the default language, so the default locale is fixed to English for the whole
 * class and restored afterwards; the result must not depend on the language of the machine.
 */
@ExtendWith(ApplicationExtension::class)
class ImageStatusBarIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first stage is built. */
        @JvmStatic
        @BeforeAll
        fun useEnglish() {
            previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
        }

        /** Restores the default locale of the machine. */
        @JvmStatic
        @AfterAll
        fun restoreLocale() {
            Locale.setDefault(previousLocale)
        }
    }

    private lateinit var bar: ImageStatusBar
    private lateinit var medium: ProjectMediaModel
    private lateinit var other: ProjectMediaModel
    private var fileSize = 0L
    private var otherSize = 0L
    private val cancelled = mutableListOf<Long>()

    /**
     * Imports the pictures "Sunset" and "Other" into an empty project and shows a bar bound to "Sunset" with a picture
     * of 4 x 2 pixels.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        ProjectManager.reset()
        val directory = Files.createTempDirectory("hocal-image-status-bar-it")
        val file = picture(directory.resolve("Sunset.png"), 4, 2)
        val second = picture(directory.resolve("Other.png"), 2, 2)
        fileSize = Files.size(file)
        otherSize = Files.size(second)
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(file, second))
        medium = ProjectManager.projectProperty.mediaModels[0]
        other = ProjectManager.projectProperty.mediaModels[1]

        bar = ImageStatusBar()
        bar.mediaProperty.set(medium)
        bar.imageProperty.set(WritableImage(4, 2))
        bar.onCancelTask = EventHandler { cancelled.add(it.taskId) }
        bar.setPrefSize(900.0, 30.0)
        bar.setMinSize(900.0, 30.0)
        bar.setMaxSize(900.0, 30.0)
        stage.scene = Scene(Group(bar), 1000.0, 300.0)
        stage.show()
    }

    /** Leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx {
            bar.tasks.clear()
            ProjectManager.reset()
        }
    }

    private fun picture(file: Path, width: Int, height: Int): Path {
        check(ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun node(id: String): Node = checkNotNull(bar.lookup("#$id")) { "No node $id" }

    private fun text(id: String): String = (node(id) as Label).text

    private fun queueButton(): Button = node("btnQueue") as Button

    private fun popup(): PopOver =
        Window.getWindows().filterIsInstance<PopOver>().first { it.id == "popQueue" && it.isShowing }

    private fun task(id: Long, tag: Any?) =
        TaskInfo(id, "filter", TaskPriority.MEDIUM, "Sunset", "Negative", false, tag, TaskState.WAITING, true, true)

    private fun addVersion(content: ByteArray) = fx {
        ProjectManager.addHistoryEntry(medium, "Negative", content, FilterEntryData(NegativeFilterSettings))
    }

    /**
     * Use case: the bar names resolution, size of the current version and zoom on the left, and the number and the size
     * of all versions on the right. Without tasks there is neither the queue button nor its separator.
     */
    @Test
    fun showsTheFactsOfTheMedium() {
        assertEquals("4 × 2", text("lblResolution"))
        assertEquals("$fileSize B", text("lblSize"))
        assertEquals("100%", text("lblZoom"))
        assertEquals("History: 1", text("lblHistory"))
        assertEquals("Total: $fileSize B", text("lblTotalSize"))
        assertFalse(queueButton().isVisible)
        assertFalse(node("sepTasks").isVisible)
        assertFalse(node("sepTasks").isManaged)
    }

    /**
     * Use case: a new version of the medium changes the size of the current version, the number of versions and the
     * size of all of them.
     */
    @Test
    fun followsNewVersions() {
        addVersion(ByteArray(2048))

        assertEquals("≈ 2.0 KB", text("lblSize"))
        assertEquals("History: 2", text("lblHistory"))
        assertEquals("Total: ${(fileSize + 2048).toFileSize(Locale.ENGLISH)}", text("lblTotalSize"))
    }

    /**
     * Use case: the zoom is named in whole percent, and the resolution follows the shown picture; a picture that could
     * not be read has none.
     */
    @Test
    fun followsZoomAndPicture() {
        fx { bar.zoomProperty.set(1.5) }
        assertEquals("150%", text("lblZoom"))
        fx { bar.zoomProperty.set(0.546) }
        assertEquals("55%", text("lblZoom"))

        fx { bar.imageProperty.set(WritableImage(30, 20)) }
        assertEquals("30 × 20", text("lblResolution"))
        fx { bar.imageProperty.set(Image(InputStream.nullInputStream())) }
        assertEquals("–", text("lblResolution"))
    }

    /**
     * Use case: the bar is given another medium: it shows its numbers and no longer follows the one it had before.
     */
    @Test
    fun followsTheMedium() {
        addVersion(ByteArray(2048))

        fx { bar.mediaProperty.set(other) }
        addVersion(ByteArray(10))

        assertEquals("$otherSize B", text("lblSize"))
        assertEquals("History: 1", text("lblHistory"))
        assertEquals("Total: $otherSize B", text("lblTotalSize"))
    }

    /**
     * Use case: without GPU acceleration the warning with icon, text and tooltip and its separator show; with it both
     * take no room.
     */
    @Test
    fun warningShowsOnlyWithoutGpuAcceleration() {
        val warning = node("lblGpuWarning") as Label
        assertFalse(warning.isVisible)
        assertFalse(node("sepGpu").isVisible)

        fx { bar.gpuAvailableProperty.set(false) }

        assertTrue(warning.isVisible && warning.isManaged)
        assertTrue(node("sepGpu").isVisible && node("sepGpu").isManaged)
        assertEquals("No GPU acceleration", warning.text)
        assertTrue(warning.tooltip.text.contains("OpenCL"))
        assertTrue(warning.graphic is HocalIcon)

        fx { bar.gpuAvailableProperty.set(true) }

        assertFalse(warning.isManaged)
        assertFalse(node("sepGpu").isManaged)
    }

    /**
     * Use case: of all tasks only those tagged with the id of the medium are listed; tasks of another medium and tasks
     * of no medium are left out. Another medium brings its own tasks.
     */
    @Test
    fun listsOnlyTheTasksOfTheMedium() {
        fx { bar.tasks.setAll(task(1, medium.id), task(2, other.id), task(3, null)) }
        assertTrue(queueButton().isVisible)
        assertTrue(node("sepTasks").isVisible)
        assertEquals("1", queueButton().text)
        fx { queueButton().fire() }
        assertTrue(popup().contentNode.lookup("#row-task-1") != null)
        assertNull(popup().contentNode.lookup("#row-task-2"))
        assertNull(popup().contentNode.lookup("#row-task-3"))

        fx { queueButton().fire() }
        fx { bar.mediaProperty.set(other) }
        fx { queueButton().fire() }
        assertTrue(popup().contentNode.lookup("#row-task-2") != null)
        assertNull(popup().contentNode.lookup("#row-task-1"))

        fx { bar.tasks.removeIf { it.id == 2L } }

        assertFalse(queueButton().isVisible)
        assertFalse(node("sepTasks").isVisible)
    }

    /**
     * Use case: the user opens the list and cancels an action of the medium; the caller hears its id.
     */
    @Test
    fun cancelReportsTheTask() {
        fx {
            bar.tasks.setAll(task(7, medium.id))
            queueButton().fire()
        }

        fx { ((popup().contentNode.lookup("#row-task-7") as Parent).lookup("#btnCancel") as Button).fire() }

        assertEquals(listOf(7L), cancelled)
    }
}
