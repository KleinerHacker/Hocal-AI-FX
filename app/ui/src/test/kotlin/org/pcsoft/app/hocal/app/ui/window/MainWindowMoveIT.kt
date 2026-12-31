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

import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.DialogPane
import javafx.scene.control.TextField
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeItem
import javafx.scene.control.TreeView
import javafx.scene.layout.FlowPane
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.app.ui.component.ProjectTreeNode
import org.pcsoft.app.hocal.fx.model.FolderStructure
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.testfx.api.FxRobot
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
 * Integration test of moving folders and media in the main window, with real mouse gestures on the tree and the gallery:
 * drag and drop, the questions of a name conflict and the lock while an operation runs.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowMoveIT {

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
    private val robot = FxRobot()

    /**
     * Shows the main window with a saved project of the folders "Images", holding the media "one" and "two", and "Videos".
     *
     * @param stage the stage the test framework provides; unused, because the main window is a stage itself
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset(listOf(FolderStructure("Images"), FolderStructure("Videos")))
        directory = Files.createTempDirectory("hocal-move-it")
        ProjectManagerSupport.import(folder("Images"), listOf(picture("one"), picture("two")))
        ProjectManagerSupport.save(directory.resolve("project.hai"))
        window = MainWindow(
            directory.resolve("status.yaml"),
            directory.resolve("settings.yaml"),
            directory.resolve("templates"),
        )
        window.show()
    }

    /** Closes what is still open, waits for the operations and leaves an empty project behind. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        fx { ProjectManager.reset() }
    }

    private fun picture(name: String): Path {
        val file = Files.createTempDirectory(directory, "picture").resolve("$name.png")
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", file.toFile()))
        return file
    }

    private fun folder(name: String, parent: ProjectContainerModel = ProjectManager.projectProperty): ProjectFolderModel =
        parent.folderModels.first { it.name == name }

    private fun names(parent: ProjectContainerModel = ProjectManager.projectProperty): List<String?> =
        parent.folderModels.map { it.name }

    private fun media(container: ProjectContainerModel): List<String?> = container.mediaModels.map { it.name }

    private fun createFolder(name: String, parent: ProjectContainerModel = ProjectManager.projectProperty) =
        fx { ProjectManager.createFolder(parent, name) }

    @Suppress("UNCHECKED_CAST")
    private fun tree(): TreeView<ProjectTreeNode> = window.scene.lookup("#treProject") as TreeView<ProjectTreeNode>

    private fun selected(): String = tree().selectionModel.selectedItem.value.label.get()

    // The shown cell of the node at the path of folder names below the project root, the root without a path.
    private fun cell(vararg path: String): TreeCell<*> {
        var found: TreeCell<*>? = null
        fx {
            var node: TreeItem<ProjectTreeNode> = tree().root
            path.forEach { name ->
                node.isExpanded = true
                node = node.children.first { it.value.label.get() == name }
            }
            tree().scene.root.applyCss()
            tree().scene.root.layout()
            found = tree().lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.treeItem === node }
        }
        return found!!
    }

    private fun drag(source: TreeCell<*>, target: TreeCell<*>) {
        move(source, target)
    }

    // The drag starts with a small step inside of the source, as the headless toolkit needs it.
    private fun move(source: Node, target: Node) {
        robot.drag(source).moveBy(12.0, 0.0).dropTo(target)
        WaitForAsyncUtils.waitForFxEvents()
    }

    // The component around a part of it that has an fx:id.
    private inline fun <reified T : Node> around(id: String): T =
        generateSequence(window.scene.lookup(id)) { it.parent }.filterIsInstance<T>().first()

    private fun tiles(): List<Node> {
        var tiles: List<Node> = emptyList()
        fx {
            window.scene.root.applyCss()
            window.scene.root.layout()
            tiles = (window.scene.lookup("#flwMedia") as FlowPane).children.toList()
        }
        return tiles
    }

    private fun select(vararg path: String) {
        robot.clickOn(cell(*path))
        WaitForAsyncUtils.waitForFxEvents()
    }

    // The open alert with this title, waited for.
    private fun dialog(title: String): DialogPane {
        // A dialog that marks a wrong input has the pane below the root that draws the marker.
        fun find(): DialogPane? = Window.getWindows()
            .firstOrNull { it.isShowing && (it as? Stage)?.title == title }
            ?.scene?.root?.let { it as? DialogPane ?: it.lookup(".dialog-pane") as? DialogPane }
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS) { find() != null }
        return find()!!
    }

    private fun answer(pane: DialogPane, text: String) {
        AlertSupport.press(pane, pane.buttonTypes.first { it.text == text })
    }

    private fun answer(pane: DialogPane, type: ButtonType) = AlertSupport.press(pane, type)

    private fun settle() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        WaitForAsyncUtils.waitForFxEvents()
    }

    /**
     * Use case: a folder dragged onto another one moves there without a question; it stays selected and visible.
     */
    @Test
    fun draggingAFolderMovesIt() {
        drag(cell("Videos"), cell("Images"))
        settle()

        assertEquals(listOf("Images"), names())
        assertEquals(listOf("Videos"), names(folder("Images")))
        assertEquals("Videos", selected())
        assertTrue(ProjectManager.hasUnsavedChanges)
    }

    /**
     * Use case: a folder moves back to the project root.
     */
    @Test
    fun draggingOntoTheRootMovesThere() {
        createFolder("Nested", folder("Images"))

        drag(cell("Images", "Nested"), cell())
        settle()

        assertEquals(listOf("Images", "Videos", "Nested"), names())
    }

    /**
     * Use case: a folder cannot be dropped onto itself, below itself or where it lies, and the root cannot be dragged.
     */
    @Test
    fun impossibleTargetsAreRefused() {
        createFolder("Nested", folder("Images"))

        drag(cell("Images"), cell("Images"))
        drag(cell("Images"), cell("Images", "Nested"))
        drag(cell("Images"), cell())
        drag(cell(), cell("Videos"))
        settle()

        assertEquals(listOf("Images", "Videos"), names())
        assertEquals(listOf("Nested"), names(folder("Images")))
    }

    /**
     * Use case: a folder of the same name at the target asks; Cancel moves nothing.
     */
    @Test
    fun conflictCanBeCancelled() {
        createFolder("Videos", folder("Images"))

        drag(cell("Videos"), cell("Images"))
        val pane = dialog("Move folder")
        assertEquals("'Images' already contains a folder named 'Videos'. What do you want to do?", pane.contentText)
        answer(pane, ButtonType.CANCEL)
        settle()

        assertEquals(listOf("Images", "Videos"), names())
        assertEquals(listOf("Videos"), names(folder("Images")))
    }

    /**
     * Use case: "Merge" joins both folders.
     */
    @Test
    fun conflictCanBeMerged() {
        createFolder("Videos", folder("Images"))
        createFolder("Clips", folder("Videos"))

        drag(cell("Videos"), cell("Images"))
        answer(dialog("Move folder"), "Merge")
        settle()

        assertEquals(listOf("Images"), names())
        assertEquals(listOf("Clips"), names(folder("Videos", folder("Images"))))
    }

    /**
     * Use case: "Replace" asks a second time; declining leads back to the choice, confirming replaces the folder.
     */
    @Test
    fun replaceAsksASecondTime() {
        createFolder("Videos", folder("Images"))
        createFolder("Old", folder("Videos", folder("Images")))

        drag(cell("Videos"), cell("Images"))
        answer(dialog("Move folder"), "Replace")
        answer(dialog("Replace folder"), ButtonType.CANCEL)
        assertEquals(listOf("Images", "Videos"), names())
        answer(dialog("Move folder"), "Replace")
        answer(dialog("Replace folder"), ButtonType.YES)
        settle()

        assertEquals(listOf("Images"), names())
        assertEquals(emptyList<String>(), names(folder("Videos", folder("Images"))))
    }

    /**
     * Use case: "Rename" asks for another name, which must be free at the target.
     */
    @Test
    fun conflictCanBeRenamed() {
        createFolder("Videos", folder("Images"))

        drag(cell("Videos"), cell("Images"))
        answer(dialog("Move folder"), "Rename")
        val pane = dialog("Rename folder")
        assertTrue((pane.lookupButton(ButtonType.OK) as Button).isDisable)
        fx { (pane.lookup("#txtName") as TextField).text = "Films" }
        answer(pane, ButtonType.OK)
        settle()

        assertEquals(listOf("Videos", "Films"), names(folder("Images")))
        assertEquals("Films", selected())
    }

    /**
     * Use case: cut and paste behaves like dragging, the questions of a conflict included.
     */
    @Test
    fun cutAndPasteAsksLikeDragging() {
        createFolder("Videos", folder("Images"))
        fx { ProjectManager.cutFolder(folder("Videos")) }
        select("Images")

        val target = cell("Images")
        fx {
            javafx.event.Event.fireEvent(
                target,
                javafx.scene.input.ContextMenuEvent(
                    javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, 100.0, 100.0, false, null,
                ),
            )
        }
        val context = Window.getWindows().filterIsInstance<javafx.scene.control.ContextMenu>()
            .first { it.id == "mnuFolder" && it.isShowing }
        AlertSupport.start { context.items.first { it.id == "mniPaste" }.fire() }
        answer(dialog("Move folder"), "Merge")
        settle()

        assertEquals(listOf("Images"), names())
    }

    /**
     * Use case: the selected media are dragged onto a folder; the folder they came from stays shown.
     */
    @Test
    fun draggingMediaMovesThem() {
        select("Images")

        move(tiles()[0], cell("Videos"))
        settle()

        assertEquals(listOf("one"), media(folder("Videos")))
        assertEquals(listOf("two"), media(folder("Images")))
        assertEquals("Images", selected())
        assertTrue(around<Gallery>("#flwMedia").selectedMediaProperty.isEmpty())
    }

    /**
     * Use case: several selected media move together.
     */
    @Test
    fun draggingSeveralMediaMovesAll() {
        select("Images")
        fx { around<Gallery>("#flwMedia").selectedMediaProperty.setAll(folder("Images").mediaModels) }

        move(tiles()[0], cell("Videos"))
        settle()

        assertEquals(listOf("one", "two"), media(folder("Videos")))
    }

    /**
     * Use case: media of a used name ask once; Cancel moves nothing, "Rename" numbers them.
     */
    @Test
    fun mediaConflictCanBeCancelledOrRenamed() {
        ProjectManagerSupport.import(folder("Videos"), listOf(picture("one")))
        select("Images")

        move(tiles()[0], cell("Videos"))
        answer(dialog("Duplicate media"), ButtonType.CANCEL)
        settle()
        assertEquals(listOf("one", "two"), media(folder("Images")))

        move(tiles()[0], cell("Videos"))
        answer(dialog("Duplicate media"), "Rename")
        settle()
        assertEquals(listOf("one", "one (2)"), media(folder("Videos")))
    }

    /**
     * Use case: replacing media asks a second time.
     */
    @Test
    fun mediaConflictCanReplaceAfterAskingTwice() {
        ProjectManagerSupport.import(folder("Videos"), listOf(picture("one")))
        select("Images")

        move(tiles()[0], cell("Videos"))
        answer(dialog("Duplicate media"), "Replace")
        answer(dialog("Replace media"), ButtonType.YES)
        settle()

        assertEquals(listOf("one"), media(folder("Videos")))
        assertEquals(listOf("two"), media(folder("Images")))
    }

    /**
     * Use case: while a save, an import, a load or an export runs, neither folders nor media can be dragged, because a
     * move starts an operation of its own.
     */
    @Test
    fun runningOperationsForbidDragging() {
        val tree = around<ProjectTree>("#treProject")
        val gallery = around<Gallery>("#flwMedia")
        fun states(operation: () -> Unit): Pair<Boolean, Boolean> {
            var states = false to false
            fx {
                operation()
                states = tree.moveDisabledProperty.get() to gallery.moveDisabledProperty.get()
            }
            settle()
            return states
        }

        assertEquals(false to false, states {})
        assertEquals(true to true, states { ProjectManager.save(directory.resolve("other.hai")) })
        assertEquals(true to true, states { ProjectManager.import(ProjectManager.projectProperty, emptyList()) })
        assertEquals(true to true, states { ProjectManager.load(directory.resolve("project.hai")) })
        assertEquals(true to true, states { ProjectManager.export(emptyList()) })
    }
}
