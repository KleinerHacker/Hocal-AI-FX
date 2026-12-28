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

import kotlin.concurrent.thread
import de.saxsys.mvvmfx.FluentViewLoader
import javafx.application.Platform
import javafx.beans.property.DoubleProperty
import javafx.stage.Screen
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.MainWindowDividers
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplateStore
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import java.nio.file.Path
import java.util.ResourceBundle

/**
 * The main window of Hocal AI (Component, View, ViewModel).
 *
 * The window is drawn by PaneliumFX: a transparent, undecorated stage whose scene root is a `MenuChromePane` (caption
 * bar with the window buttons, ribbon below it, body with the components).
 *
 * Resizable and not modal, with a minimum of 900 x 600. Position, size, maximized state and the position of the
 * divider between tree and gallery are remembered between two runs, see [MainWindowStatus]: the window reads them from
 * the status file before it is shown and writes them back when it is closed; nothing is written while it is in use.
 * Without a remembered state the window is 1280 x 800, centered on the primary screen, not maximized, with the divider
 * at one quarter.
 * The window loads the settings into [AppSettings] when it is built, and creates the folder of the project templates of
 * the user if it is missing.
 * Its content lives in `MainWindowView.fxml`; the integration happens via the `scene`.
 *
 * @param statusFile the file the state of the window is read from and written to; tests give a file of their own
 * @param settingsFile the file of the settings; tests give a file of their own
 * @param templatesDirectory the folder of the project templates of the user; tests give a folder of their own
 * @param dragDirectory the directory the files of what is dragged or copied out of the window are made in; tests give a
 * directory of their own
 */
class MainWindow(
    statusFile: Path = AppHome.statusFile,
    settingsFile: Path = AppHome.settingsFile,
    templatesDirectory: Path = AppHome.templatesDirectory,
    dragDirectory: Path = Path.of(System.getProperty("java.io.tmpdir")),
) : Stage() {
    /** The position of the divider between tree and gallery, which the view owns. */
    private val dividerPosition: DoubleProperty

    private val statusStore = StatusStore(statusFile)

    // The bounds of the window in its normal state; a maximized window comes back to them.
    private var normalX = 0.0
    private var normalY = 0.0
    private var normalWidth = MainWindowStatus.DEFAULT_WIDTH
    private var normalHeight = MainWindowStatus.DEFAULT_HEIGHT

    init {
        AppSettings.load(settingsFile)
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(MainWindowView::class.java).resourceBundle(bundle).load()
        val viewModel = tuple.viewModel
        val view = tuple.codeBehind
        val templateStore = ProjectTemplateStore(templatesDirectory).apply { createDirectory() }
        // The base bundle names no language and is English.
        viewModel.readTemplatesFrom(templateStore, bundle.locale.language.ifEmpty { "en" })
        // The frame of PaneliumFX draws the window itself (caption bar, border, shadow); this has to happen before the
        // window is shown.
        view.registerShortcuts(useChromeFrame(tuple.view))
        dividerPosition = view.dividerPosition
        val dragExport = DragExport(dragDirectory)
        view.dragExport = dragExport

        titleProperty().bind(viewModel.title)
        // "Exit", the close button and Alt+F4 all end in the close request. The view decides: it asks about unsaved changes and
        // about a running operation, and closes the window itself, so the request is always consumed.
        viewModel.onExit = { fireEvent(WindowEvent(this, WindowEvent.WINDOW_CLOSE_REQUEST)) }
        setOnCloseRequest { event ->
            event.consume()
            view.requestClose()
        }
        minWidth = MainWindowStatus.MIN_WIDTH
        minHeight = MainWindowStatus.MIN_HEIGHT
        isResizable = true
        icons.setAll(HocalIcons.application())

        val status = statusStore.load()
        applyStatus(status)
        trackBounds()
        // The split pane keeps the pixel width of the tree while it is resized, so its first layout at the size the
        // scene starts with changes the position of the divider; the remembered position is set once the window is
        // shown with its final size.
        setOnShown {
            Platform.runLater { dividerPosition.set(status.dividers.treeGallery) }
            // Files of runs that ended without removing them; nothing has to wait for that.
            thread(isDaemon = true, name = "hocal-drag-cleanup") { dragExport.deleteLeftovers() }
        }
        // What another application copied meanwhile can be pasted when the window gets the focus again.
        focusedProperty().addListener { _, _, focused -> if (focused) view.readSystemClipboard() }
        setOnHidden {
            statusStore.save(currentStatus())
            view.releaseSystemClipboard()
            dragExport.close()
        }
    }

    /** Gives the stage the remembered size, position and maximized state; without a usable position it centers. */
    private fun applyStatus(status: MainWindowStatus) {
        val screens = Screen.getScreens().map { it.visualBounds }
        val (limitedWidth, limitedHeight) = WindowPlacement.limitSize(
            status.bounds.width,
            status.bounds.height,
            MainWindowStatus.MIN_WIDTH,
            MainWindowStatus.MIN_HEIGHT,
            screens,
        )
        width = limitedWidth
        height = limitedHeight

        val left = status.bounds.x
        val top = status.bounds.y
        if (left != null && top != null && WindowPlacement.isReachable(left, top, limitedWidth, screens)) {
            x = left
            y = top
        } else {
            centerOnScreen()
        }
        isMaximized = status.maximized

        normalX = x
        normalY = y
        normalWidth = width
        normalHeight = height
    }

    /**
     * Follows the bounds of the stage, but only in the normal state: a maximized, minimized or full screen window does
     * not replace the bounds it comes back to.
     */
    private fun trackBounds() {
        fun isNormal() = !isMaximized && !isIconified && !isFullScreen
        xProperty().addListener { _, _, value -> if (isNormal()) normalX = value.toDouble() }
        yProperty().addListener { _, _, value -> if (isNormal()) normalY = value.toDouble() }
        widthProperty().addListener { _, _, value -> if (isNormal()) normalWidth = value.toDouble() }
        heightProperty().addListener { _, _, value -> if (isNormal()) normalHeight = value.toDouble() }
    }

    private fun currentStatus() = MainWindowStatus(
        bounds = WindowBounds(x = normalX, y = normalY, width = normalWidth, height = normalHeight),
        maximized = isMaximized,
        dividers = MainWindowDividers(treeGallery = dividerPosition.get()),
    )
}
