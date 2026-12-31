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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.application.Platform
import javafx.beans.property.DoubleProperty
import javafx.stage.Stage
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.MainWindowDividers
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.ProjectTemplateStore
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.ui.util.NormalBounds
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.TaskKinds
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
 * It opens the editor windows of its media, which remember their state in the same status file, see [EditorWindows].
 * Settings, state and templates are read while the application starts and handed over with [restore]. A window that is
 * shown without that reads them itself: it loads the settings into [AppSettings] and creates the folder of the project
 * templates of the user if it is missing.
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
    private val settingsFile: Path = AppHome.settingsFile,
    templatesDirectory: Path = AppHome.templatesDirectory,
    dragDirectory: Path = Path.of(System.getProperty("java.io.tmpdir")),
) : Stage() {
    /** The position of the divider between tree and gallery, which the view owns. */
    private val dividerPosition: DoubleProperty

    private val statusStore = StatusStore(statusFile)

    private val templateStore = ProjectTemplateStore(templatesDirectory)

    private val viewModel: MainWindowViewModel

    private val bundle = ResourceBundle.getBundle("messages/bundle")

    // The bounds of the window in its normal state; a maximized window comes back to them. Set by [restore].
    private lateinit var normalBounds: NormalBounds

    // The remembered position of the divider, set once the window is shown. Set by [restore].
    private var treeGalleryDivider = MainWindowStatus.DEFAULT.dividers.treeGallery

    private var restored = false

    init {
        val tuple = FluentViewLoader.fxmlView(MainWindowView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        val view = tuple.codeBehind
        addEventHandler(WindowEvent.WINDOW_SHOWING) { if (!restored) readAndRestore() }
        // The frame of PaneliumFX draws the window itself (caption bar, border, shadow); this has to happen before the
        // window is shown.
        view.registerShortcuts(useChromeFrame(tuple.view))
        dividerPosition = view.dividerPosition
        val dragExport = DragExport(dragDirectory)
        view.dragExport = dragExport
        view.editorWindows = EditorWindows(statusFile)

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

        // The split pane keeps the pixel width of the tree while it is resized, so its first layout at the size the
        // scene starts with changes the position of the divider; the remembered position is set once the window is
        // shown with its final size.
        setOnShown {
            Platform.runLater { dividerPosition.set(treeGalleryDivider) }
            // Files of runs that ended without removing them; nothing has to wait for that.
            AsyncTasks.submit(
                asyncTask(TaskKinds.CLEANUP, TaskPriority.VERY_LOW) { asyncStep { dragExport.deleteLeftovers() } },
            )
        }
        // What another application copied meanwhile can be pasted when the window gets the focus again.
        focusedProperty().addListener { _, _, focused -> if (focused) view.readSystemClipboard() }
        setOnHidden {
            statusStore.save(currentStatus())
            view.releaseSystemClipboard()
            dragExport.close()
        }
    }

    /**
     * Takes over what was read for the window before it is shown, so it does not read its files itself. Only the first
     * call before the window is shown is allowed.
     *
     * @param settings the settings, read from the settings file of the window
     * @param status the state of the window
     * @param templates the project templates
     */
    fun restore(settings: Settings, status: MainWindowStatus, templates: List<ProjectTemplate>) {
        check(!restored) { "The window was restored already" }
        restored = true
        AppSettings.load(settingsFile, settings)
        // The base bundle names no language and is English.
        viewModel.readTemplatesFrom(templateStore, bundle.locale.language.ifEmpty { "en" }, templates)
        treeGalleryDivider = status.dividers.treeGallery
        normalBounds = NormalBounds(
            this,
            status.bounds,
            status.maximized,
            MainWindowStatus.MIN_WIDTH,
            MainWindowStatus.MIN_HEIGHT,
        )
    }

    // A window shown without [restore] reads its files itself.
    private fun readAndRestore() {
        templateStore.createDirectory()
        restore(SettingsStore(settingsFile).load(), statusStore.load(), templateStore.load())
    }

    private fun currentStatus() = MainWindowStatus(
        bounds = normalBounds.current(),
        maximized = isMaximized,
        dividers = MainWindowDividers(treeGallery = dividerPosition.get()),
    )
}
