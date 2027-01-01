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

import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.layout.FlowPane
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.DragSupport
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData
import org.pcsoft.app.hocal.app.ui.component.VideoPreview
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.video.VideoTools
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Integration test of files dropped from outside onto the main window.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowDropIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first window is built. */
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

    private lateinit var window: MainWindow
    private lateinit var directory: Path

    /**
     * Shows the main window with a project of the folders "Images" and "Videos".
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset(listOf(FolderStructure("Images"), FolderStructure("Videos")))
        directory = Files.createTempDirectory("hocal-drop-it")
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.show()
    }

    /** Waits for the operations and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx {
            ProjectManager.videoTools = null
            ProjectManager.reset()
        }
    }

    private fun picture(name: String): Path {
        val file = directory.resolve("$name.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun folder(name: String): ProjectFolderModel =
        ProjectManager.projectProperty.folderModels.first { it.name == name }

    private fun media(name: String): List<String?> = folder(name).mediaModels.map { it.name }

    private fun gallery(): Gallery = DragSupport.componentOf(window.scene, "lblEmpty")

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun item(name: String): TreeItem<ProjectTreeNode> = tree().root.children.first { it.value.label.get() == name }

    private fun cell(name: String): TreeCell<*> =
        tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.treeItem === item(name) }

    private fun dropSource(): Label {
        val source = DragSupport.fileSource()
        fx {
            tree().selectionModel.select(item("Images"))
            gallery().top = source
            window.scene.root.applyCss()
            window.scene.root.layout()
        }
        return source
    }

    private fun waitForImport() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()
    }

    /**
     * Use case: an image and a text file are dropped onto the gallery; the image is imported into the shown folder and
     * the text file is named in the error of the import.
     */
    @Test
    fun dropOntoTheGalleryImportsTheImagesAndNamesTheRest() {
        val files = listOf(picture("one"), Files.createFile(directory.resolve("notes.txt")))

        DragSupport.dropFiles(dropSource(), files, gallery())

        val alert = AlertSupport.shown()
        assertTrue(alert.contentText.contains("notes.txt"), alert.contentText)
        AlertSupport.press(alert, ButtonType.OK)
        waitForImport()
        assertEquals(listOf("one"), media("Images"))
    }

    /**
     * Use case: an image is dropped onto a folder of the tree; it is imported there without a message, not into the
     * folder the gallery shows.
     */
    @Test
    fun dropOntoTheTreeImportsIntoThatFolder() {
        val files = listOf(picture("two"))
        val source = dropSource()

        DragSupport.dropFiles(source, files, cell("Videos"))
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { media("Videos").isNotEmpty() }
        waitForImport()

        assertEquals(listOf("two"), media("Videos"))
        assertEquals(emptyList<String?>(), media("Images"))
        assertFalse(AlertSupport.isShown())
    }

    /**
     * Use case: a video is dropped onto the gallery; it is imported into the shown folder and its tile shows the preview
     * of the video.
     */
    @Test
    fun droppedVideoBecomesATileWithItsPreview() {
        val programs = VideoSupport.programs()
        fx { ProjectManager.videoTools = VideoTools(programs) }
        val files = listOf(VideoSupport.video(programs, directory, "clip.mp4"))

        DragSupport.dropFiles(dropSource(), files, gallery())
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { media("Images").isNotEmpty() }
        waitForImport()
        ThumbnailTestData.awaitThumbnails()

        assertEquals(listOf("clip"), media("Images"))
        val tile = (window.scene.lookup("#flwMedia") as FlowPane).children.single()
        assertTrue((tile.lookup("#pnlContent") as StackPane).children.single() is VideoPreview)
        assertFalse(AlertSupport.isShown())
    }

    /**
     * Use case: without FFmpeg a dropped video is not imported; the error of the import names it with that reason.
     */
    @Test
    fun videoWithoutFfmpegIsNamedWithItsReason() {
        val files = listOf(Files.writeString(directory.resolve("clip.mp4"), "no video"))

        DragSupport.dropFiles(dropSource(), files, gallery())

        val alert = AlertSupport.shown()
        assertTrue(alert.contentText.contains("clip.mp4: Videos cannot be imported"), alert.contentText)
        AlertSupport.press(alert, ButtonType.OK)
        waitForImport()
        assertEquals(emptyList<String?>(), media("Images"))
    }
}
