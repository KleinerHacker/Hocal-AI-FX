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
import javafx.scene.control.TreeView
import javafx.scene.image.ImageView
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.Pane
import javafx.stage.Stage
import javafx.stage.Window
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.component.VideoView
import org.pcsoft.app.hocal.app.ui.component.ZoomImageView
import org.pcsoft.app.hocal.app.ui.window.FolderPropertiesWindow
import org.pcsoft.app.hocal.app.ui.window.ImageEditorWindow
import org.pcsoft.app.hocal.app.ui.window.MainWindow
import org.pcsoft.app.hocal.app.ui.window.SettingsWindow
import org.pcsoft.app.hocal.app.ui.window.SplashWindow
import org.pcsoft.app.hocal.app.ui.window.VideoEditorWindow
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.resources.AppClock
import org.pcsoft.framework.panelium.menupane.FXBackstageMenuPane
import org.pcsoft.framework.panelium.menupane.FXMenuPane
import java.text.MessageFormat
import java.time.Clock
import java.time.Duration
import java.util.ResourceBundle
import java.util.concurrent.CountDownLatch

/**
 * Walks through the application the way a user does and takes pictures of its windows and dialogs in their states: the
 * splash, the main window and the pages of its "File" tab, the settings window, the folder properties, the dialogs, the image
 * editor window and, with FFmpeg, the video window. A component or a menu gets no picture of its own.
 *
 * @property fx the way to the FX thread
 * @property data the content the views show
 */
internal class ScreenshotTour(private val fx: Fx, private val data: SampleData) {
    private lateinit var main: MainWindow

    /** Takes all pictures. */
    fun run() {
        data.create(fx)
        splashWindow()
        mainWindow()
        filePages()
        settingsWindow()
        folderProperties()
        dialogs()
        imageEditor()
        videoEditor()
        fx.run { main.hide() }
    }

    // Two pictures a moment apart, so the turning of the dots in the ear can be seen; then one of a step that can tell
    // how far it is.
    private fun splashWindow() {
        val window = fx.run {
            SplashWindow().also {
                it.messageProperty.set(ResourceBundle.getBundle("messages/bundle").getString("window.splash.step.templates"))
                it.show()
            }
        }
        fx.picture(window, "splash")
        fx.picture(window, "splash-turned")
        fx.run { window.progressProperty.set(0.5) }
        fx.picture(window, "splash-progress")
        fx.run { window.hide() }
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
        // The warning of the status bar without FFmpeg.
        fx.run { main.videoAvailable = false }
        fx.picture(main, "main-window-no-video")
        fx.run { main.videoAvailable = true }
        backgroundQueue()
    }

    // The button of the background actions and its list, while an edit is held open.
    private fun backgroundQueue() {
        val medium = fx.run { ProjectManager.projectProperty.folderModels[0].mediaModels[0] }
        holdingEdit(medium) {
            fx.picture(main, "main-window-queue")
            val button = fx.node(main.scene, "btnQueue") as Button
            val list = fx.openWindow { button.fire() }
            fx.picture(list, "main-window-queue-list")
            fx.run { list.hide() }
        }
    }

    // Runs [pictures] while an edit of [medium] is open; the edit changes nothing and ends afterwards.
    private fun holdingEdit(medium: ProjectMediaModel, pictures: () -> Unit) {
        val release = CountDownLatch(1)
        val name = ResourceBundle.getBundle("messages/bundle").getString("component.imageFilterPanel.filter.negative")
        fx.run {
            AsyncTasks.submit(
                asyncTask(
                    TaskKinds.FILTER, TaskPriority.MEDIUM,
                    subject = medium.name.orEmpty(), name = name, tag = medium.id,
                ) {
                    asyncStep { release.await() }
                },
            )
        }
        try {
            pictures()
        } finally {
            release.countDown()
        }
        awaitActions()
    }

    // Edits and automatic actions run behind the user interface; the next picture shows their result.
    private fun awaitActions() {
        fx.await("the background actions") { AsyncTasks.tasks.isEmpty() }
        fx.settle()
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
        listOf("settings-general", "settings-appearance", "settings-image-editor").forEachIndexed { index, name ->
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
        dialog("dialog-pending-edits") { HocalDialog.confirmPendingEdits(main) }
        dialog("dialog-delete-media") { HocalDialog.confirmDeleteMedia(main, 3, openInEditor = true) }
        dialog("dialog-close-editors") { HocalDialog.confirmCloseEditors(main, quitting = true) }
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

    // The editor window of the first picture, after it was cropped and filtered: the filters, the tool window of each
    // of them, then a drag with the crop tool, then the AI tab at 200 %. The versions are made in the editor itself, with
    // the clock moved ahead in between, so that they show different ages in the window opened afterwards.
    private fun imageEditor() {
        val clock = AppClock.clock
        val later = Duration.ofDays(3)
        val medium = fx.run { ProjectManager.projectProperty.folderModels[0].mediaModels[0] }

        var window = openEditor(medium)
        fx.run { AppClock.clock = Clock.offset(clock, Duration.ofDays(1)) }
        val size = (fx.node(window.scene, "imgImage") as ImageView).image
        drag(window, Point2D(40.0, 30.0), Point2D(size.width - 40.0, size.height - 30.0), release = true)
        // The version gets the time of the moment it is stored, so the clock moves on only afterwards.
        awaitActions()
        fx.run { AppClock.clock = Clock.offset(clock, later.minusMinutes(5)) }
        val negative = openFilter(window, "negative")
        val apply = fx.node(negative.scene, "btnApply") as Button
        fx.run {
            apply.fire()
            window.hide()
        }
        awaitActions()
        fx.run { AppClock.clock = Clock.offset(clock, later) }

        window = openEditor(medium)
        fx.picture(window, "image-editor")
        // The tool window of each filter, those with settings with their controls.
        listOf(
            "negative" to "image-filter-negative",
            "blackWhite" to "image-filter-black-white",
            "grayscale" to "image-filter-grayscale",
        ).forEach { (id, name) ->
            val filterWindow = openFilter(window, id)
            fx.picture(filterWindow, name)
            fx.run { filterWindow.hide() }
        }
        holdingEdit(medium) { fx.picture(window, "image-editor-editing") }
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

    // The window of the sample video, which only exists with FFmpeg; without it there is no picture.
    private fun videoEditor() {
        val medium = fx.run {
            ProjectManager.projectProperty.folderModels[0].mediaModels.firstOrNull { it.name == SampleData.VIDEO_NAME }
        }
        if (medium == null) {
            println("No FFmpeg: the picture of the video window is left out")
            return
        }
        val window = fx.openWindow {
            VideoEditorWindow(data.statusFile).apply {
                media = medium
                centerOver(main)
                show()
            }
        }
        fx.await("the video") {
            val view = window.scene.lookup("#vidView") as VideoView
            val play = window.scene.lookup("#btnPlay") as Button
            play.isDisabled.not() && (view.lookup("#imgFrame") as ImageView).image != null
        }
        fx.await("the thumbnails") { ProjectManager.entriesWithPendingThumbnail.isEmpty() }
        // A marked range of the video enables the tool to trim it.
        mark(window, 0.25)
        mark(window, 0.7)
        fx.await("the marked range") { (window.scene.lookup("#operation-trim") as Button).isDisabled.not() }
        fx.picture(window, "video-editor")
        // The button of the background actions is there only while one is open.
        holdingEdit(medium) { fx.picture(window, "video-editor-busy") }
        fx.run { window.hide() }
        fx.settle()
    }

    // Clicks with Ctrl on the timeline of the video window, at the given share of its width.
    private fun mark(window: Window, share: Double) {
        val slider = fx.node(window.scene, "sldPosition")
        fx.run {
            val place = slider.localToScene(slider.layoutBounds.width * share, slider.layoutBounds.height / 2)
            listOf(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED).forEach { type ->
                Event.fireEvent(
                    slider,
                    MouseEvent(
                        type, place.x, place.y, place.x, place.y, MouseButton.PRIMARY, 1, false, true, false, false,
                        type == MouseEvent.MOUSE_PRESSED, false, false, false, false, true, null,
                    ),
                )
            }
        }
        fx.settle()
    }

    private fun openEditor(medium: ProjectMediaModel): Stage {
        val window = fx.openWindow {
            ImageEditorWindow(data.statusFile).apply {
                media = medium
                centerOver(main)
                show()
            }
        }
        // The history of the editor shows the thumbnails of the versions.
        fx.await("the thumbnails") { ProjectManager.entriesWithPendingThumbnail.isEmpty() }
        fx.settle()
        return window as Stage
    }

    // Presses the button of the filter [id] and returns the tool window it opens.
    private fun openFilter(window: Stage, id: String): Stage {
        val button = (fx.node(window.scene, "operation-$id") as Parent).let { entry ->
            fx.run { entry.lookup("#btnFilter") as Button }
        }
        return fx.openWindow { button.fire() } as Stage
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
