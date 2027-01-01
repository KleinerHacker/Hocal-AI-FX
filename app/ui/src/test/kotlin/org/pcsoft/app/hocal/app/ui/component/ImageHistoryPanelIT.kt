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

import java.nio.file.Path
import javafx.fxml.FXMLLoader
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import javafx.util.Duration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.entry
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.id
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.project
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.Shown
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onImported
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.picture
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.pictureBytes
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.shown
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.resources.AppClock
import org.pcsoft.app.hocal.video.VideoTools
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.text.MessageFormat
import java.time.Clock
import java.time.ZoneOffset
import java.util.Locale
import java.util.ResourceBundle
import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit

/**
 * Integration test of the history list, shown in a real stage and operated on its real controls.
 */
@ExtendWith(ApplicationExtension::class)
class ImageHistoryPanelIT {

    private lateinit var stage: Stage
    private lateinit var panel: ImageHistoryPanel
    private lateinit var project: ProjectProperty
    private lateinit var medium: ProjectMediaModel

    private val bundle = ResourceBundle.getBundle("messages/bundle")
    private val original = bundle.getString("component.imageHistoryItem.kind.original")
    private val filter = bundle.getString("component.imageHistoryItem.kind.filter")
    private val crop = bundle.getString("component.imageHistoryItem.kind.crop")

    /**
     * Shows the panel with a medium of four versions: three without a name, one of every kind, and a named one.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        project = project(
            ProjectMedia(
                id(1),
                "Picture",
                mutableListOf(
                    entry(10, "png", OriginalEntryData),
                    entry(11, "png", FilterEntryData(NegativeFilterSettings)),
                    entry(12, "png", CropEntryData(0, 0, 4, 4)),
                    entry(13, "png", FilterEntryData(NegativeFilterSettings)).copy(name = "Sunset"),
                ),
            ),
        )
        medium = project.mediaModels[0]
        panel = ImageHistoryPanel()
        panel.media = medium
        stage.scene = Scene(StackPane(panel), 300.0, 500.0)
        stage.show()
    }

    /**
     * Use case: every version is listed, the newest one first, with the icon of its type; a stored name is shown, a
     * version without one is named after what produced it.
     */
    @Test
    fun listsEveryVersionNewestFirstWithIconAndName() {
        layout()

        assertEquals(listOf("Sunset", crop, filter, original), names())
        assertEquals(List(4) { "media-image" }, rows().map { ThumbnailTestData.icon(it.graphic) })
        assertNull(panel.selectedEntry)
    }

    /**
     * Use case: the user clicks a version; it is marked and reported, and nothing else happens.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun marksAndReportsTheSelectedVersion(robot: FxRobot) {
        layout()
        val reported = mutableListOf<HistoryEntryModel?>()
        fx { panel.selectedEntryProperty.addListener { _, _, selected -> reported.add(selected) } }

        robot.clickOn(rows()[3])
        WaitForAsyncUtils.waitForFxEvents()

        assertSame(medium.historyModels[0], panel.selectedEntry)
        assertEquals(listOf<HistoryEntryModel?>(medium.historyModels[0]), reported)
        assertEquals(listOf(3), list().selectionModel.selectedIndices.toList())
        assertEquals(4, medium.historyModels.size)
    }

    /**
     * Use case: a new version appears at the top without opening the panel again, and the selected version stays
     * selected.
     *
     * @param robot the robot that clicks
     */
    @Test
    fun showsANewVersionAndKeepsTheSelection(robot: FxRobot) {
        layout()
        robot.clickOn(rows()[3])
        WaitForAsyncUtils.waitForFxEvents()

        fx { medium.historyProperty.add(entry(14, "png", FilterEntryData(NegativeFilterSettings)).copy(name = "Negative")) }
        layout()

        assertEquals(listOf("Negative", "Sunset", crop, filter, original), names())
        assertSame(medium.historyModels[0], panel.selectedEntry)
        assertEquals(listOf(4), list().selectionModel.selectedIndices.toList())
    }

    /**
     * Use case: the interval set on the panel reaches its rows, which then bring the age up to date that often.
     */
    @Test
    fun handsTheIntervalToItsRows() {
        val previousClock = AppClock.clock
        try {
            val created = medium.historyModels[0].created!!
            AppClock.clock = Clock.fixed(created.plusSeconds(3600), ZoneOffset.UTC)
            fx { panel.refreshInterval = Duration.millis(20.0) }
            layout()

            AppClock.clock = Clock.fixed(created.plusSeconds(7200), ZoneOffset.UTC)

            val expected = MessageFormat(bundle.getString("component.imageHistoryItem.age.hours"), Locale.getDefault())
                .format(arrayOf<Any>(2L))
            val age = rows()[3].graphic.lookup("#lblAge") as Label
            // Read on the FX thread: reading beside the running timer breaks the listeners of the bound text.
            WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS) {
                WaitForAsyncUtils.asyncFx(Callable { age.text }).get(5, TimeUnit.SECONDS) == expected
            }
        } finally {
            AppClock.clock = previousClock
        }
    }

    /** Use case: a name written through the model, or past it followed by a refresh, is shown. */
    @Test
    fun followsAChangedName() {
        layout()

        fx { medium.historyModels[3].name = "Written through the model" }
        layout()
        assertEquals("Written through the model", names().first())

        fx {
            project.pojoOf(medium)!!.history.first().name = "Written past the model"
            medium.refresh()
        }
        layout()
        assertEquals("Written past the model", names().last())
    }

    /** Use case: an invisible panel does not follow the history; it takes it over when it is shown again. */
    @Test
    fun releasesTheHistoryWhileInvisible() {
        assertOffScreenIsIgnored({ panel.isVisible = false }, { panel.isVisible = true })
    }

    /** Use case: a panel taken out of the scene does not follow the history; it takes it over when it is back. */
    @Test
    fun releasesTheHistoryWhileOutOfTheScene() {
        val root = stage.scene.root as StackPane
        assertOffScreenIsIgnored({ root.children.remove(panel) }, { root.children.add(panel) })
    }

    /** Use case: a panel of a hidden window does not follow the history; it takes it over when the window is back. */
    @Test
    fun releasesTheHistoryWhileTheWindowIsHidden() {
        assertOffScreenIsIgnored({ stage.hide() }, { stage.show() })
    }

    /** Use case: an FXML file of a caller declares the panel without arguments; its fx:id becomes the id. */
    @Test
    fun canBeDeclaredInFxml() {
        val fxml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import org.pcsoft.app.hocal.app.ui.component.ImageHistoryPanel?>
            <ImageHistoryPanel xmlns:fx="http://javafx.com/fxml" fx:id="pnlHistory"/>
        """.trimIndent()
        lateinit var loaded: ImageHistoryPanel
        fx { loaded = FXMLLoader().load(fxml.byteInputStream()) }

        assertEquals("pnlHistory", loaded.id)
        assertNull(loaded.media)
    }

    private fun assertOffScreenIsIgnored(leave: () -> Unit, comeBack: () -> Unit) {
        layout()
        val list = list()

        fx { leave() }
        fx { medium.historyProperty.add(entry(14, "png", FilterEntryData(NegativeFilterSettings))) }
        assertEquals(4, list.items.size)

        fx { comeBack() }
        layout()
        assertEquals(5, list.items.size)

        // The registration is back: a further version is noticed.
        fx { medium.historyProperty.add(entry(15, "png", FilterEntryData(NegativeFilterSettings))) }
        assertEquals(6, list.items.size)
    }

    private fun layout() {
        fx {
            stage.scene.root.applyCss()
            stage.scene.root.layout()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun list(): ListView<HistoryEntryModel> = panel.lookup("#lstHistory") as ListView<HistoryEntryModel>

    private fun rows(): List<ListCell<*>> =
        panel.lookupAll(".list-cell").filterIsInstance<ListCell<*>>().filter { !it.isEmpty }.sortedBy { it.index }

    private fun names(): List<String> = rows().map { (it.graphic.lookup("#lblName") as Label).text }

    /** Leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        fx { ProjectManager.reset() }
    }

    /**
     * Use case: every version with a thumbnail shows it in its row. A version added later shows the icon and the
     * indicator until its thumbnail arrives.
     */
    @Test
    fun showsTheThumbnailsOfTheVersions() {
        val directory = Files.createTempDirectory("hocal-history-panel-it")
        try {
            val imported = onImported(picture(directory, "picture.png")) {
                ProjectManager.projectProperty.mediaModels.last().also { panel.media = it }
            }
            awaitThumbnails()
            layout()
            assertEquals(listOf(Shown(null, picture = true, indicator = false)), onFx { rows().map { shown(it.graphic) } })

            val pending = onFx {
                ProjectManager.addHistoryEntry(imported, "", pictureBytes(), FilterEntryData(NegativeFilterSettings))
                panel.applyCss()
                panel.layout()
                shown(rows()[0].graphic)
            }
            awaitThumbnails()
            layout()

            assertEquals(Shown("media-image", picture = false, indicator = true), pending)
            assertEquals(List(2) { Shown(null, picture = true, indicator = false) }, onFx { rows().map { shown(it.graphic) } })
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    /**
     * Use case: the row of a video version shows its preview, which moves as the mode of the history says: while the
     * mouse is over the row at first, never, or always.
     *
     * @param robot the robot that moves the mouse
     * @param directory where the video is made
     */
    @Test
    fun videoRowMovesAsTheModeSays(robot: FxRobot, @TempDir directory: Path) {
        val programs = VideoSupport.programs()
        val file = VideoSupport.video(programs, directory, "clip.mp4")
        ThumbnailTestData.onFx {
            ProjectManager.reset()
            ProjectManager.videoTools = VideoTools(programs)
        }
        try {
            ThumbnailTestData.onImported(file) {}
            ThumbnailTestData.awaitThumbnails()
            fx { panel.media = ProjectManager.projectProperty.mediaModels.single() }
            layout()
            val row = rows().single()
            fun animated(): Boolean = ThumbnailTestData.onFx {
                val content = row.graphic.lookup("#pnlContent") as StackPane
                (content.children.single() as VideoPreview).animated
            }
            robot.moveTo(stage.x + 150.0, stage.y + 450.0)
            WaitForAsyncUtils.waitForFxEvents()
            assertFalse(animated())

            robot.moveTo(row)
            WaitForAsyncUtils.waitForFxEvents()
            assertTrue(animated())

            fx { panel.videoPreviewModeProperty.set(VideoPreviewMode.NEVER) }
            assertFalse(animated())

            fx { panel.videoPreviewModeProperty.set(VideoPreviewMode.ALWAYS) }
            robot.moveTo(stage.x + 150.0, stage.y + 450.0)
            WaitForAsyncUtils.waitForFxEvents()
            assertTrue(animated())
        } finally {
            fx {
                panel.media = null
                ProjectManager.videoTools = null
                ProjectManager.reset()
            }
        }
    }
}
