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

import javafx.scene.Scene
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeView
import javafx.scene.layout.FlowPane
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.DragSupport
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.GalleryItem
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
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
 * Integration test of media and folders dragged out of the main window. A second window stands for the file manager.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowDragOutIT {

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
    private lateinit var target: Label

    /**
     * Shows the main window at the upper left of the screen with a saved project whose folder "Images" holds the media
     * "one" and "two", and beside it the window that takes the files.
     *
     * @param stage the stage the test framework provides, used as the file manager
     */
    @Start
    fun start(stage: Stage) {
        ProjectManager.reset(listOf(FolderStructure("Images")))
        directory = Files.createTempDirectory("hocal-dragout-it")
        ProjectManagerSupport.import(folder(), listOf(picture("one"), picture("two")))
        ProjectManagerSupport.save(directory.resolve("project.hai"))
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
            Files.createDirectory(directory.resolve("drag")),
        )
        window.show()
        window.x = 0.0
        window.y = 0.0
        window.width = 900.0
        window.height = 600.0
        target = DragSupport.fileTarget()
        stage.scene = Scene(StackPane(target), 200.0, 100.0)
        stage.x = 950.0
        stage.y = 650.0
        stage.show()
    }

    /** Waits for the operations, closes the window and leaves an empty project behind. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx {
            window.hide()
            ProjectManager.reset()
        }
    }

    private fun picture(name: String): Path {
        val file = directory.resolve("$name.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun folder() = ProjectManager.projectProperty.folderModels.first { it.name == "Images" }

    private fun gallery(): Gallery = DragSupport.componentOf(window.scene, "lblEmpty")

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun cell(): TreeCell<*> = tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>()
        .first { it.treeItem === tree().root.children.first() }

    private fun tile(name: String): GalleryItem = (window.scene.lookup("#flwMedia") as FlowPane).children
        .filterIsInstance<GalleryItem>().first { it.mediaProperty().get()?.name == name }

    // The node in the window that the toolkit state is cleared with before every drag.
    private fun prepare(): Label {
        val source = DragSupport.fileSource()
        fx {
            tree().selectionModel.select(tree().root.children.first())
            gallery().top = source
            window.scene.root.applyCss()
            window.scene.root.layout()
        }
        return source
    }

    private fun dragOut(source: Label, node: () -> javafx.scene.Node) {
        DragSupport.clear(source)
        fx { target.userData = null }
        DragSupport.drag(node(), target)
    }

    /**
     * Use case: a tile is dragged into the file manager; it arrives as a file named after the medium with its content, and
     * the project stays as it is.
     */
    @Test
    fun aMediumArrivesAsAFile() {
        val source = prepare()

        dragOut(source) { tile("one") }

        val file = DragSupport.taken(target).single()
        assertEquals("one.png", file.fileName.toString())
        assertTrue(Files.size(file) > 0)
        assertEquals(listOf("one", "two"), folder().mediaModels.map { it.name })
    }

    /**
     * Use case: a folder is dragged into the file manager; it arrives as a directory with its media.
     */
    @Test
    fun aFolderArrivesAsADirectory() {
        val source = prepare()

        dragOut(source) { cell() }

        val result = DragSupport.taken(target).single()
        assertEquals("Images", result.fileName.toString())
        assertTrue(Files.size(result.resolve("one.png")) > 0)
        assertTrue(Files.size(result.resolve("two.png")) > 0)
    }

    /**
     * Use case: the project is encrypted. A drag takes nothing and shows a box; after it was confirmed exactly one drag
     * takes the files, and the next one asks again.
     */
    @Test
    fun anEncryptedProjectAsksBeforeEveryDrag() {
        ProjectManagerSupport.save(directory.resolve("secret.hai"), "secret".toCharArray())
        val source = prepare()

        dragOut(source) { tile("one") }
        assertEquals(emptyList<Path>(), DragSupport.taken(target))
        val first = AlertSupport.shown()
        assertTrue(first.contentText.contains("encrypted"), first.contentText)
        AlertSupport.press(first, ButtonType.OK)

        dragOut(source) { tile("one") }
        assertEquals(listOf("one.png"), DragSupport.taken(target).map { it.fileName.toString() })

        dragOut(source) { tile("one") }
        assertEquals(emptyList<Path>(), DragSupport.taken(target))
        AlertSupport.press(AlertSupport.shown(), ButtonType.CANCEL)
    }
}
