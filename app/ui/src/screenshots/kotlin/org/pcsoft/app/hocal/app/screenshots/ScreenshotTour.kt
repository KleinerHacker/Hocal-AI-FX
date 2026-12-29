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

package org.pcsoft.app.hocal.app.screenshots

import javafx.beans.property.SimpleBooleanProperty
import javafx.event.Event
import javafx.event.EventType
import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.ListView
import javafx.scene.control.TabPane
import javafx.scene.control.ToggleButton
import javafx.scene.control.TreeCell
import javafx.scene.control.TreeView
import javafx.scene.image.ImageView
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.Pane
import javafx.stage.Stage
import javafx.stage.Window
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.component.ZoomImageView
import org.pcsoft.app.hocal.app.ui.window.FolderPropertiesWindow
import org.pcsoft.app.hocal.app.ui.window.ImageEditorWindow
import org.pcsoft.app.hocal.app.ui.window.MainWindow
import org.pcsoft.app.hocal.app.ui.window.SettingsWindow
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.resources.AppClock
import org.pcsoft.framework.panelium.menupane.FXBackstageMenuPane
import org.pcsoft.framework.panelium.menupane.FXMenuPane
import java.nio.file.Files
import java.text.MessageFormat
import java.time.Clock
import java.time.Duration
import java.util.ResourceBundle

/**
 * Walks through the application the way a user does and takes a picture of every view: the main window, the context menus
 * of the tiles and of the folder tree, the pages of the "File" tab, the settings window, the folder properties and the dialogs,
 * and the image editor window.
 *
 * @property fx the way to the FX thread
 * @property data the content the views show
 */
internal class ScreenshotTour(private val fx: Fx, private val data: SampleData) {
    private lateinit var main: MainWindow

    /** Takes all pictures. */
    fun run() {
        data.create(fx)
        mainWindow()
        tileMenu()
        folderMenu()
        filePages()
        settingsWindow()
        folderProperties()
        dialogs()
        imageEditor()
        fx.run { main.hide() }
    }

    private fun mainWindow() {
        main = fx.run { MainWindow(data.statusFile, data.settingsFile, data.templatesDirectory).also { it.show() } }
        fx.settle()
        // The second row of the tree is the folder "Images", which holds the imported pictures.
        val tree = fx.node(main.scene, "treProject") as TreeView<*>
        fx.run {
            tree.root.isExpanded = true
            tree.selectionModel.select(1)
        }
        fx.settle()
        val tiles = fx.node(main.scene, "flwMedia") as Pane
        fx.run {
            press(tiles.children[0], control = false)
            press(tiles.children[2], control = true)
        }
        fx.picture(main, "main-window")
    }

    // A tile is selected by the press of the mouse button.
    private fun press(tile: Node, control: Boolean) {
        Event.fireEvent(
            tile,
            MouseEvent(
                MouseEvent.MOUSE_PRESSED, 5.0, 5.0, 5.0, 5.0, MouseButton.PRIMARY, 1, false, control, false, false,
                true, false, false, true, false, true, null,
            ),
        )
    }

    // The context menu of the first tile, after its medium was copied, so "Paste" is offered.
    private fun tileMenu() {
        fx.run { ProjectManager.copyMedia(listOf(ProjectManager.projectProperty.folderModels[0].mediaModels[0])) }
        val tile = (fx.node(main.scene, "flwMedia") as Pane).children[0]
        val menu = fx.openWindow {
            val position = tile.localToScreen(tile.boundsInLocal.width / 2, tile.boundsInLocal.height / 2)
            Event.fireEvent(
                tile,
                ContextMenuEvent(
                    ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, position.x, position.y, false, null,
                ),
            )
        }
        fx.picture(menu, "tile-menu")
        fx.run { menu.hide() }
        fx.settle()
    }

    // The context menu of the folder "Images", a window of its own.
    private fun folderMenu() {
        val tree = fx.node(main.scene, "treProject") as TreeView<*>
        val cell = fx.run {
            tree.lookupAll(".tree-cell").filterIsInstance<TreeCell<*>>().first { it.treeItem === tree.getTreeItem(1) }
        }
        val menu = fx.openWindow {
            val position = cell.localToScreen(cell.width / 2, cell.height)
            Event.fireEvent(
                cell,
                ContextMenuEvent(
                    ContextMenuEvent.CONTEXT_MENU_REQUESTED, 5.0, 5.0, position.x, position.y, false, null,
                ),
            )
        }
        fx.picture(menu, "folder-menu")
        fx.run { menu.hide() }
        fx.settle()
    }

    // The properties of the folder "Images", one picture per tab.
    private fun folderProperties() {
        val window = fx.openWindow {
            val images = ProjectManager.projectProperty.folderModels[0]
            FolderPropertiesWindow().apply {
                initOwner(main)
                nameProperty.set(images.name)
                statisticsProperty.set(ProjectManager.folderStatistics(images))
            }.show()
        }
        val tabs = fx.node(window.scene, "pnlTabs") as TabPane
        listOf("folder-properties-current", "folder-properties-versions").forEachIndexed { index, name ->
            fx.run { tabs.selectionModel.select(index) }
            fx.picture(window, name)
        }
        val close = fx.node(window.scene, "btnClose") as Button
        fx.run { close.fire() }
    }

    private fun filePages() {
        // The ribbon sets the id "root" for itself.
        val ribbon = fx.run { main.scene.root.lookupAll("#root").filterIsInstance<FXMenuPane>().first() }
        fx.run { ribbon.isFileTabActive = true }
        fx.settle()
        val backstage = fx.run { ribbon.backstageContent as FXBackstageMenuPane }
        listOf("file-new", "file-open", "file-save").forEachIndexed { index, name ->
            fx.run { backstage.selectedItem = backstage.items[index] }
            fx.picture(main, name)
        }
        fx.run { ribbon.isFileTabActive = false }
        fx.settle()
    }

    private fun settingsWindow() {
        val window = fx.openWindow { SettingsWindow().apply { initOwner(main) }.show() }
        val categories = fx.node(window.scene, "lstCategory") as ListView<*>
        listOf("settings-general", "settings-appearance").forEachIndexed { index, name ->
            fx.run { categories.selectionModel.select(index) }
            fx.picture(window, name)
        }
        val cancel = fx.node(window.scene, "btnCancel") as Button
        fx.run { cancel.fire() }
    }

    private fun dialogs() {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        dialog("dialog-password-prompt") { HocalDialog.passwordPrompt(main, "holiday.hai") }
        dialog("dialog-password-choice") { HocalDialog.passwordChoice(main) }
        dialog("dialog-export-collision") {
            HocalDialog.confirmExportCollision(main, listOf("Mountain lake.png", "Sunset.png", "Forest.png"))
        }
        dialog("dialog-busy") { HocalDialog.showBusy(main, "dialog.busy.loading") }
        dialog("dialog-unsaved-changes") { HocalDialog.confirmUnsavedChanges(main) }
        dialog("dialog-close-while-busy") { HocalDialog.confirmCloseWhileBusy(main) }
        dialog("dialog-delete-media") { HocalDialog.confirmDeleteMedia(main, 3) }
        dialog("dialog-folder-new") { HocalDialog.newFolderName(main, listOf("Images", "Videos")) }
        dialog("dialog-folder-rename") { HocalDialog.renameFolderName(main, "Images", listOf("Videos")) }
        dialog("dialog-media-rename") { HocalDialog.renameMediaName(main, "Sunset", listOf("Forest")) }
        dialog("dialog-delete-folder") { HocalDialog.confirmDeleteFolder(main, "Images", 2, 6) }
        val replaceDisabled = SimpleBooleanProperty(false)
        dialog("dialog-move-folder") { HocalDialog.confirmFolderConflict(main, "Videos", "Images", replaceDisabled) }
        dialog("dialog-move-media") { HocalDialog.confirmMediaConflict(main, 3, "Images", replaceDisabled) }
        dialog("dialog-replace-folder") { HocalDialog.confirmReplaceFolder(main, "Videos", 2, 6) }
        dialog("dialog-replace-media") { HocalDialog.confirmReplaceMedia(main, 3) }
        val error = MessageFormat.format(
            bundle.getString("window.main.error.open"),
            "holiday.hai",
            bundle.getString("window.main.error.reason.password"),
        )
        dialog("dialog-error") { HocalDialog.error(main, error) }
    }

    // The editor window of the first picture, after it was cropped and filtered: the filters with the chosen negative
    // filter, then a drag with the crop tool, then the AI tab at 200 %. The versions are made in the editor itself, with
    // the clock moved ahead in between, so that they show different ages in the window opened afterwards.
    private fun imageEditor() {
        val clock = AppClock.clock
        val later = Duration.ofDays(3)
        val medium = fx.run { ProjectManager.projectProperty.folderModels[0].mediaModels[0] }

        var window = openEditor(medium)
        fx.run { AppClock.clock = Clock.offset(clock, Duration.ofDays(1)) }
        val size = (fx.node(window.scene, "imgImage") as ImageView).image
        drag(window, Point2D(40.0, 30.0), Point2D(size.width - 40.0, size.height - 30.0), release = true)
        fx.run { AppClock.clock = Clock.offset(clock, later.minusMinutes(5)) }
        chooseNegative(window)
        val apply = fx.node(window.scene, "btnApply") as Button
        fx.run {
            apply.fire()
            window.hide()
            AppClock.clock = Clock.offset(clock, later)
        }
        fx.settle()

        window = openEditor(medium)
        chooseNegative(window)
        fx.picture(window, "image-editor")
        drag(window, Point2D(120.0, 80.0), Point2D(420.0, 300.0), release = false)
        fx.picture(window, "image-editor-crop")
        // Released where it was pressed, so nothing is cut off.
        mouse(window, MouseEvent.MOUSE_RELEASED, Point2D(120.0, 80.0))
        val bar = fx.node(window.scene, "barRightTop") as Parent
        fx.run { (bar.lookup("#tab-ai") as ToggleButton).fire() }
        val view = fx.node(window.scene, "imgView") as ZoomImageView
        fx.run { view.zoom = 2.0 }
        fx.picture(window, "image-editor-ai")
        fx.run {
            window.hide()
            AppClock.clock = clock
        }
        fx.settle()
    }

    private fun openEditor(medium: ProjectMediaModel): Stage {
        val window = fx.openWindow {
            ImageEditorWindow().apply {
                media = medium
                centerOver(main)
                show()
            }
        }
        fx.settle()
        return window as Stage
    }

    private fun chooseNegative(window: Stage) {
        val button = fx.node(window.scene, "operation-negative") as ToggleButton
        fx.run { button.fire() }
    }

    // Drags with the active tool from one pixel of the picture to another.
    private fun drag(window: Stage, from: Point2D, to: Point2D, release: Boolean) {
        mouse(window, MouseEvent.MOUSE_PRESSED, from)
        mouse(window, MouseEvent.MOUSE_DRAGGED, to)
        if (release) mouse(window, MouseEvent.MOUSE_RELEASED, to)
    }

    private fun mouse(window: Stage, type: EventType<MouseEvent>, pixel: Point2D) {
        val picture = fx.node(window.scene, "pnlImage")
        fx.run {
            val place = picture.localToScene(pixel)
            Event.fireEvent(
                picture,
                MouseEvent(
                    type, place.x, place.y, place.x, place.y, MouseButton.PRIMARY, 1, false, false, false, false,
                    true, false, false, false, false, false, null,
                ),
            )
        }
        fx.settle()
    }

    // Takes the picture of a dialog and closes its window, which answers it like cancelling does.
    private fun dialog(name: String, open: () -> Unit) {
        val window: Window = fx.openWindow(open)
        fx.picture(window, name)
        fx.run { window.hide() }
        fx.await("$name to close") { !window.isShowing }
        fx.settle()
    }
}
