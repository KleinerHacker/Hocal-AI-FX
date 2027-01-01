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
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.TaskState
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.video.VideoResolution
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.time.Duration
import java.util.Locale
import javax.imageio.ImageIO

/**
 * Integration test of the status bar of the video window: shown in a real stage on the headless toolkit, bound to an
 * imported medium, and checked on the real labels and the queue button. The values of the video are written from
 * outside, as the window does it, so a picture can stand for the medium.
 */
@ExtendWith(ApplicationExtension::class)
class VideoStatusBarIT {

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

    private lateinit var bar: VideoStatusBar
    private lateinit var medium: ProjectMediaModel
    private var fileSize = 0L
    private val cancelled = mutableListOf<Long>()

    /**
     * Imports a picture into an empty project and shows a bar bound to it.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        ProjectManager.reset()
        val file = Files.createTempDirectory("hocal-video-status-bar-it").resolve("Clip.png")
        check(ImageIO.write(BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        fileSize = Files.size(file)
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(file))
        medium = ProjectManager.projectProperty.mediaModels[0]

        bar = VideoStatusBar()
        bar.mediaProperty.set(medium)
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

    /**
     * Use case: the bar names resolution, frame rate and length of the video and the size of the current version on the
     * left, and the number and the size of all versions on the right. Without tasks there is no queue button.
     */
    @Test
    fun showsTheFactsOfTheVideo() {
        fx {
            bar.resolutionProperty.set(VideoResolution(1920, 1080))
            bar.frameRateProperty.set(30000.0 / 1001)
            bar.durationProperty.set(Duration.ofSeconds(65))
        }

        assertEquals("1920 × 1080", text("lblResolution"))
        assertEquals("29.97 fps", text("lblFrameRate"))
        assertEquals("1:05", text("lblDuration"))
        assertEquals("$fileSize B", text("lblSize"))
        assertEquals("History: 1", text("lblHistory"))
        assertEquals("Total: $fileSize B", text("lblTotalSize"))
        assertFalse(node("btnQueue").isVisible)
        assertFalse(node("sepTasks").isManaged)
    }

    /** Use case: a value of the video that is not known is shown as a dash. */
    @Test
    fun unknownValuesShowADash() {
        assertEquals("–", text("lblResolution"))
        assertEquals("–", text("lblFrameRate"))
        assertEquals("–", text("lblDuration"))
    }

    /** Use case: only the actions of the medium are listed, and the caller hears which one the user cancels. */
    @Test
    fun listsAndCancelsTheTasksOfTheMedium() {
        fx { bar.tasks.setAll(task(1, medium.id), task(2, null)) }
        assertTrue(node("btnQueue").isVisible)
        fx { (node("btnQueue") as Button).fire() }
        val content = Window.getWindows().filterIsInstance<PopOver>()
            .first { it.id == "popQueue" && it.isShowing }.contentNode
        assertNull(content.lookup("#row-task-2"))

        fx { ((content.lookup("#row-task-1") as Parent).lookup("#btnCancel") as Button).fire() }

        assertEquals(listOf(1L), cancelled)
    }

    private fun node(id: String): Node = checkNotNull(bar.lookup("#$id")) { "No node $id" }

    private fun text(id: String): String = (node(id) as Label).text

    private fun task(id: Long, tag: Any?) =
        TaskInfo(id, "filter", TaskPriority.MEDIUM, "Clip", "Trim", false, tag, TaskState.WAITING, true, true)
}
