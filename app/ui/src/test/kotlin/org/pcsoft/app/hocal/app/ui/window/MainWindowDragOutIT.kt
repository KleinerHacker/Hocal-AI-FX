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

import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeView
import javafx.scene.layout.FlowPane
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
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile

/**
 * Integration test of media and folders dragged out of the main window.
 *
 * The headless toolkit delivers a drag to the window it started in only, so no second window can take the files: the
 * pointer is released beside the window, as over a file manager, and the files the application made for the drag are read
 * from its temporary directory.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowDragOutIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        // A point of the screen beside the window.
        private val OUTSIDE = Point2D(1000.0, 680.0)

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
     * Shows the main window at the upper left of the screen with a saved project whose folder "Images" holds the media
     * "one" and "two".
     *
     * @param stage the stage the test framework provides, not used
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

    private fun dragOut(source: Label, node: () -> Node) {
        DragSupport.clear(source)
        DragSupport.dragTo(node(), OUTSIDE)
    }

    // The files the drags left, each with its path below the directory of its drag.
    private fun exported(): List<Pair<String, Path>> {
        val root = directory.resolve("drag")
        return Files.walk(root).use { paths ->
            paths.filter { it.isRegularFile() && root.relativize(it).nameCount > 2 }
                .map { root.relativize(it).let { path -> path.subpath(2, path.nameCount).invariantSeparatorsPathString } to it }
                .sorted(compareBy<Pair<String, Path>> { it.first })
                .toList()
        }
    }

    /**
     * Use case: a tile is dragged out of the window; it leaves as a file named after the medium with its content, and the
     * project stays as it is.
     */
    @Test
    fun aMediumLeavesAsAFile() {
        val source = prepare()

        dragOut(source) { tile("one") }

        val (name, file) = exported().single()
        assertEquals("one.png", name)
        assertTrue(Files.size(file) > 0)
        assertEquals(listOf("one", "two"), folder().mediaModels.map { it.name })
    }

    /**
     * Use case: a folder is dragged out of the window; it leaves as a directory with its media.
     */
    @Test
    fun aFolderLeavesAsADirectory() {
        val source = prepare()

        dragOut(source) { cell() }

        val files = exported()
        assertEquals(listOf("Images/one.png", "Images/two.png"), files.map { it.first })
        assertTrue(files.all { Files.size(it.second) > 0 })
    }

    /**
     * Use case: a drag that ends inside the window leaves no file behind.
     */
    @Test
    fun aDragInsideTheWindowLeavesNoFile() {
        val source = prepare()
        DragSupport.clear(source)

        DragSupport.drag(tile("one"), tile("two"))

        assertEquals(emptyList<Pair<String, Path>>(), exported())
        assertEquals(listOf("one", "two"), folder().mediaModels.map { it.name })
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
        assertEquals(emptyList<Pair<String, Path>>(), exported())
        val first = AlertSupport.shown()
        assertTrue(first.contentText.contains("encrypted"), first.contentText)
        AlertSupport.press(first, ButtonType.OK)

        dragOut(source) { tile("one") }
        assertEquals(listOf("one.png"), exported().map { it.first })

        dragOut(source) { tile("one") }
        assertEquals(listOf("one.png"), exported().map { it.first })
        AlertSupport.press(AlertSupport.shown(), ButtonType.CANCEL)
    }
}
