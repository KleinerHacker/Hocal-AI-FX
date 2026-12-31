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

import javafx.scene.image.Image
import javafx.scene.input.ContextMenuEvent
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseEvent
import javafx.scene.input.DragEvent
import org.pcsoft.app.hocal.app.ui.component.TaskCancelEvent
import org.pcsoft.app.hocal.app.ui.dialog.BusyDialog
import org.pcsoft.app.hocal.app.ui.dialog.PendingEditsChoice
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.app.ui.component.DragOutEvent
import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.beans.Observable
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.DoubleProperty
import javafx.beans.value.ObservableBooleanValue
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.SplitPane
import javafx.scene.control.Tooltip
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.app.util.ImageFormat
import org.pcsoft.app.hocal.app.ui.component.FilesDropEvent
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.app.ui.component.EntryButton
import org.pcsoft.app.hocal.app.ui.component.FolderMoveEvent
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.MediaActivateEvent
import org.pcsoft.app.hocal.app.ui.component.MediaMoveEvent
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.dialog.CloseBusyChoice
import org.pcsoft.app.hocal.app.ui.dialog.FolderConflictChoice
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.UnsavedChoice
import org.pcsoft.app.hocal.app.ui.util.toErrorText
import org.pcsoft.app.hocal.app.ui.util.mediaBelow
import org.pcsoft.app.hocal.app.ui.util.toExportErrorText
import org.pcsoft.app.hocal.app.ui.util.window
import org.pcsoft.app.hocal.app.util.displayName
import org.pcsoft.app.hocal.fx.model.FolderConflict
import org.pcsoft.app.hocal.fx.model.MediaConflict
import org.pcsoft.app.hocal.fx.model.ProjectClipboard
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.NewerProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException
import org.pcsoft.framework.panelium.chrome.MenuChromePane
import org.pcsoft.framework.panelium.menupane.FXBackstageMenuItem
import org.pcsoft.framework.panelium.menupane.FXBackstageMenuPane
import org.pcsoft.framework.panelium.menupane.FXBackstageQuickAction
import org.pcsoft.framework.panelium.menupane.FXMenuPane
import org.pcsoft.framework.panelium.menupane.FXMenuTab
import java.io.IOException
import java.net.URL
import java.nio.file.Files
import java.nio.file.Path
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * View of the main window content; connects the components with the view model.
 *
 * The root is the [MenuChromePane] of PaneliumFX: the frame of the window with its caption bar, the ribbon below it and
 * the body with the components. The ribbon (tab "Start" with the groups "Media" and "Selection"), the buttons "Open" and
 * "Save" of the caption bar, which shows the title behind them, and the backstage of the "File" tab (icons included) and all components are defined in the FXML.
 *
 * The backstage has the pages "New" (project templates), "Open" and "Save" (both with the recent entries of the
 * settings) and the icon only actions "Settings" and "Exit" at its bottom; "New" is selected whenever it is opened. The
 * components get their model and the selection by bindings that this view sets up in [initialize]; the model is the
 * one project of the [ProjectManager], the selection starts at its root.
 *
 * The ribbon knows no shortcuts, so the view registers them at the scene, see [registerShortcuts]; a shortcut presses
 * the button of its action and so follows its enabled state.
 *
 * The view carries out "New", "Open", "Save", "Save As", "Import", "Export" and "Delete" ("Delete" through the context
 * menu of the tiles and the Delete key). Folders and media dropped onto the tree, and a cut folder that is pasted, are
 * moved: the view asks about names that are taken first and blocks the window with a pop-up while the manager moves.
 * Media are cut, copied and pasted with the ribbon, the context menu of the tiles and Ctrl+X, Ctrl+C and Ctrl+V, and
 * renamed with the context menu of the tiles and F2. While the folder tree has the focus, the tree takes these keys.
 * A copy also puts the media or the folder as files onto the clipboard of the system, and "Paste" imports what another
 * application put there, image files or a picture, see [SystemClipboard].
 * Image files dropped from outside are imported. Dragged media and folders can be dropped outside of the window, see
 * [DragExport]. What leaves the application this way is not encrypted, also for an encrypted project.
 * Saving, loading, importing and
 * exporting run in the background of the [ProjectManager]: the view starts them and handles the result, which arrives
 * on the FX thread, and the entries that would clash with a running operation are disabled by bindings. Only one of
 * them runs at a time; while one that changes what is shown runs, a pop-up blocks the window. Before a project is
 * replaced the user is asked what happens with open edits of images and with unsaved changes, see [confirmDiscard];
 * closing the window while an operation runs or an edit is open is asked about as well, see [requestClose].
 * A double click on an image tile opens its editor window, see [EditorWindows]. While editor windows are open, "New",
 * "Open" and closing the window ask first whether they may be closed, and a question about removing media says when one
 * of them is open.
 * A project file that was opened or saved successfully is remembered in [AppSettings], and the size and the zoom of
 * the tiles of the gallery follow the settings.
 * The dialogs are those of [HocalDialog], with the window of the view as parent.
 */
class MainWindowView : FxmlView<MainWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: MenuChromePane

    @FXML
    private lateinit var menuPane: FXMenuPane

    // The tab that is shown from the start, and the entry of the backstage that is selected from the start.
    @FXML
    private lateinit var tabStart: FXMenuTab

    @FXML
    private lateinit var backstage: FXBackstageMenuPane

    @FXML
    private lateinit var itemNew: FXBackstageMenuItem

    // The icon only actions at the bottom of the backstage, their icons and tooltips.
    @FXML
    private lateinit var actSettings: FXBackstageQuickAction

    @FXML
    private lateinit var actExit: FXBackstageQuickAction

    @FXML
    private lateinit var icnSettings: HocalIcon

    @FXML
    private lateinit var icnExit: HocalIcon

    @FXML
    private lateinit var tipSettings: Tooltip

    @FXML
    private lateinit var tipExit: Tooltip

    @FXML
    private lateinit var tree: ProjectTree

    @FXML
    private lateinit var gallery: Gallery

    @FXML
    private lateinit var statusBar: ProjectStatusBar

    @FXML
    private lateinit var splMain: SplitPane

    // The buttons of the caption bar.
    @FXML
    private lateinit var btnOpen: Button

    @FXML
    private lateinit var btnSave: Button

    // The list of the project templates on the page "New".
    @FXML
    private lateinit var boxTemplates: VBox

    // The buttons of the backstage of the "File" tab.

    @FXML
    private lateinit var btnFileOpen: Button

    @FXML
    private lateinit var btnFileSave: Button

    @FXML
    private lateinit var btnFileSaveAs: Button

    // The lists of the pages "Open" and "Save", and the notes shown while they are empty.
    @FXML
    private lateinit var boxRecentFiles: VBox

    @FXML
    private lateinit var boxRecentFolders: VBox

    @FXML
    private lateinit var lblNoRecentFiles: Label

    @FXML
    private lateinit var lblNoRecentFolders: Label

    // The buttons of the tab "Start".
    @FXML
    private lateinit var btnImport: Button

    @FXML
    private lateinit var btnExport: Button

    @FXML
    private lateinit var btnCut: Button

    @FXML
    private lateinit var btnCopy: Button

    @FXML
    private lateinit var btnPaste: Button

    @FXML
    private lateinit var btnSelectAll: Button

    @InjectViewModel
    private lateinit var viewModel: MainWindowViewModel

    private lateinit var bundle: ResourceBundle

    // Whether the handling of a result showed an error since the wait for a running operation started; the window does not
    // close behind an operation that failed, because its error is what the user has to read.
    private var errorShown = false

    // The pop-up of the running task that blocks the window, `null` while none does.
    private var busyPopup: BusyDialog? = null

    /**
     * The position of the divider between the project tree and the gallery, from `0.0` to `1.0`; the window reads it to
     * remember it and sets it when it restores the remembered state.
     */
    internal val dividerPosition: DoubleProperty
        get() = splMain.dividers[0].positionProperty()

    /** Called by the FXML loader; binds the components to the model of the project and to the selection. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        bundle = resources!!
        viewModel.projectFile.bind(ProjectManager.projectFileProperty)
        // The selection starts at the project root, which is the selection whenever no folder is chosen.
        viewModel.selectedFolder.set(ProjectManager.projectProperty)
        // The project first: the tree is built when it gets its model, and its selection needs that tree. The project
        // of the manager is the same object for the whole run, so the binding has no dependencies.
        val project = Bindings.createObjectBinding<ProjectContainerModel?>({ ProjectManager.projectProperty })
        tree.projectProperty.bind(project)
        tree.projectNameProperty.bind(viewModel.projectName)
        tree.modifiedProperty.bind(viewModel.modified)
        statusBar.projectProperty.bind(project)
        statusBar.savingProperty.bind(viewModel.saving)
        statusBar.importingProperty.bind(viewModel.importing)
        statusBar.exportingProperty.bind(viewModel.exporting)
        statusBar.gpuAvailableProperty.bind(FilterRuntime.shared.gpuAvailableProperty)
        Bindings.bindContent(statusBar.tasks, viewModel.tasks)
        // One place blocks the window for every task that asks for it; it closes before the result is handled.
        viewModel.blockingKind.addListener { _, _, kind -> showBlocking(kind) }
        // The tree owns the selection while the user works with it; the view model keeps the one selection of the
        // window, which the gallery shows and the status bar counts.
        tree.selectedFolderProperty.bindBidirectional(viewModel.selectedFolder)
        // The context menu of the folders: it hands its entries over to the window, see the FXML.
        tree.changeDisabledProperty.bind(viewModel.changingRunning)
        tree.moveDisabledProperty.bind(viewModel.operationRunning)
        gallery.moveDisabledProperty.bind(viewModel.operationRunning)
        // Files from outside are an import, locked like the button of it.
        tree.importDisabledProperty.bind(viewModel.operationRunning)
        gallery.importDisabledProperty.bind(viewModel.operationRunning)
        followDragsOut()
        tree.pasteDisabledProperty.bind(viewModel.pasteDisabled)
        tree.deleteDisabledProperty.bind(viewModel.replaceBlocked)
        gallery.folderProperty.bind(viewModel.selectedFolder)
        // The gallery clears the selection when the folder changes and the view model writes it for "Select All"; both ways.
        gallery.selectedMediaProperty.bindContentBidirectional(viewModel.selectedMedia)
        gallery.exportDisabledProperty.bind(viewModel.operationRunning)
        gallery.deleteDisabledProperty.bind(viewModel.replaceBlocked)
        gallery.pasteDisabledProperty.bind(viewModel.mediaPasteDisabled)
        gallery.renameDisabledProperty.bind(viewModel.changingRunning)
        gallery.tileScaleProperty.bind(AppSettings.tileScaleProperty)
        gallery.hoverZoomProperty.bind(AppSettings.hoverZoomProperty)
        // Every button of an action binds to the same binding of the view model.
        btnOpen.disableProperty().bind(viewModel.replaceBlocked)
        btnFileOpen.disableProperty().bind(viewModel.replaceBlocked)
        btnSave.disableProperty().bind(viewModel.saveDisabled)
        btnFileSave.disableProperty().bind(viewModel.saveDisabled)
        btnFileSaveAs.disableProperty().bind(viewModel.operationRunning)
        btnImport.disableProperty().bind(viewModel.operationRunning)
        btnExport.disableProperty().bind(viewModel.exportDisabled)
        btnCut.disableProperty().bind(viewModel.selectionEmpty)
        btnCopy.disableProperty().bind(viewModel.selectionEmpty)
        btnPaste.disableProperty().bind(viewModel.mediaPasteDisabled)
        statusBar.selectedFolderProperty.bind(viewModel.selectedFolder)
        // The ribbon shows the groups of its active tab and the backstage the content of its selected entry only.
        menuPane.activate(tabStart)
        backstage.selectedItem = itemNew
        initializeBackstage()
    }

    // The templates follow the files, the lists follow the settings, the actions at the bottom get their handlers, and every opening starts on "New".
    private fun initializeBackstage() {
        lblNoRecentFiles.visibleProperty().bind(Bindings.isEmpty(viewModel.openRecent))
        lblNoRecentFiles.managedProperty().bind(lblNoRecentFiles.visibleProperty())
        lblNoRecentFolders.visibleProperty().bind(Bindings.isEmpty(viewModel.recentFolders))
        lblNoRecentFolders.managedProperty().bind(lblNoRecentFolders.visibleProperty())
        viewModel.templates.addListener(InvalidationListener { showTemplates() })
        viewModel.openRecent.addListener(InvalidationListener { showRecentFiles() })
        viewModel.recentFolders.addListener(InvalidationListener { showRecentFolders() })
        // A weak binding to the settings, which live as long as the application.
        Bindings.bindContent(viewModel.openRecent, AppSettings.openRecent)
        Bindings.bindContent(viewModel.recentlySaved, AppSettings.recentlySaved)
        viewModel.refreshRecentFolders()
        showTemplates()
        showRecentFiles()
        showRecentFolders()

        actSettings.onAction = { showSettings() }
        actExit.onAction = { exitFromBackstage() }
        Tooltip.install(icnSettings, tipSettings)
        Tooltip.install(icnExit, tipExit)

        menuPane.fileTabActiveProperty().addListener { _, _, active ->
            if (active) {
                backstage.selectedItem = itemNew
                viewModel.refreshRecentFolders()
                viewModel.refreshTemplates()
            }
        }
    }

    // One entry per template; which templates exist depends on the files, so they are not declared in the FXML.
    private fun showTemplates() {
        val language = viewModel.templateLanguage
        boxTemplates.children.setAll(
            viewModel.templates.mapIndexed { index, template ->
                EntryButton().also {
                    it.id = "btnTemplate$index"
                    it.icon = template.icon
                    it.title = template.displayName(language)
                    it.description = template.displayDescription(language)
                    it.hint = bundle.getString("window.main.tooltip.template")
                    it.disableProperty().bind(viewModel.replaceBlocked)
                    it.setOnAction { startFromTemplate(template) }
                }
            },
        )
    }

    private fun showRecentFiles() {
        boxRecentFiles.children.setAll(
            viewModel.openRecent.mapIndexed { index, file ->
                recentEntry("btnRecentFile$index", "project-file", file, viewModel.replaceBlocked) { openRecentFile(file) }
                    .also { it.hint = bundle.getString("window.main.tooltip.recentFile") }
            },
        )
    }

    private fun showRecentFolders() {
        boxRecentFolders.children.setAll(
            viewModel.recentFolders.mapIndexed { index, folder ->
                recentEntry("btnRecentFolder$index", "folder", folder, viewModel.operationRunning) { saveIntoFolder(folder) }
                    .also { it.hint = bundle.getString("window.main.tooltip.recentFolder") }
            },
        )
    }

    // One entry per recent file or folder; it exists once per entry of the data, so it is not declared in the FXML.
    private fun recentEntry(
        id: String,
        icon: String,
        path: Path,
        disabled: ObservableBooleanValue,
        action: () -> Unit,
    ): EntryButton = EntryButton().also {
        it.id = id
        it.icon = icon
        it.title = path.displayName()
        it.description = path.toString()
        it.disableProperty().bind(disabled)
        it.setOnAction { action() }
    }

    /**
     * Registers the shortcuts of the actions at [scene]: Ctrl+O "Open", Ctrl+S "Save", Ctrl+Shift+S "Save As", Ctrl+E
     * "Export", Ctrl+I "Import", Delete "Delete" and Ctrl+A "Select All". A shortcut presses the button of its action, so
     * an action that is disabled stays without effect; "Delete" has no button and asks the state of the view model. Alt+F4 is not registered: the system turns it into the close request
     * of the window, which [requestClose] handles.
     */
    internal fun registerShortcuts(scene: Scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED) { readSystemClipboard() }
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED) { readSystemClipboard() }
        scene.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED) { readSystemClipboard() }
        fun combination(code: KeyCode, vararg modifiers: KeyCombination.Modifier) = KeyCodeCombination(code, *modifiers)

        mapOf(
            combination(KeyCode.O, KeyCombination.CONTROL_DOWN) to btnOpen,
            combination(KeyCode.S, KeyCombination.CONTROL_DOWN) to btnSave,
            combination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN) to btnFileSaveAs,
            combination(KeyCode.E, KeyCombination.CONTROL_DOWN) to btnExport,
            combination(KeyCode.I, KeyCombination.CONTROL_DOWN) to btnImport,
            combination(KeyCode.A, KeyCombination.CONTROL_DOWN) to btnSelectAll,
            combination(KeyCode.X, KeyCombination.CONTROL_DOWN) to btnCut,
            combination(KeyCode.C, KeyCombination.CONTROL_DOWN) to btnCopy,
            combination(KeyCode.V, KeyCombination.CONTROL_DOWN) to btnPaste,
        ).forEach { (combination, button) -> scene.accelerators[combination] = Runnable { button.fire() } }
        scene.accelerators[combination(KeyCode.DELETE)] = Runnable { if (!viewModel.deleteDisabled.value) delete() }
        scene.accelerators[combination(KeyCode.F2)] = Runnable { if (!viewModel.renameMediaDisabled.value) renameMedia() }
    }

    /**
     * Carries out [proceed] once the open project may be discarded, which "New", "Open" and closing the window ask before
     * they do it. Without unsaved changes it runs at once, without a question. Otherwise the user is asked: "Yes" saves
     * first and runs it only after the project was written - the saving runs in the background, so that may be later -,
     * "No" runs it, "Cancel" does not.
     */
    internal fun confirmDiscard(proceed: () -> Unit) {
        if (!ProjectManager.hasUnsavedChanges) return proceed()
        when (HocalDialog.confirmUnsavedChanges(pnlRoot.window)) {
            UnsavedChoice.SAVE -> saveThen(proceed)
            UnsavedChoice.DISCARD -> proceed()
            UnsavedChoice.CANCEL -> Unit
        }
    }

    // Editor windows are closed by what follows, which the user agrees to first.
    private fun confirmEditors(quitting: Boolean, proceed: () -> Unit) {
        if (!editorWindows.any || HocalDialog.confirmCloseEditors(pnlRoot.window, quitting)) proceed()
    }

    /**
     * Handles every request to close the window: the close button, Alt+F4 and "Exit". While editor windows are open, the
     * user is asked first whether to quit; they are closed only when the window closes. While no operation runs and no
     * edit is open, unsaved changes are asked about then, see [confirmDiscard], and the window closes. Otherwise the user
     * is asked what happens: "Wait and exit" blocks the window with a pop-up until everything has ended and then closes
     * it - not behind an operation or edit that failed -, "Exit now" aborts the operation and closes the window, with the
     * process staying alive in the background until a project file that is just being replaced is complete; with open
     * edits only, it drops them and still asks about unsaved changes. "Cancel" leaves everything as it is. The window
     * itself never closes on its own request; this method does it.
     */
    internal fun requestClose() {
        confirmEditors(quitting = true, proceed = this::closeWhenReady)
    }

    private fun closeWhenReady() {
        if (!viewModel.occupied.get()) return confirmDiscard(this::closeWindow)
        when (HocalDialog.confirmCloseWhileBusy(pnlRoot.window)) {
            CloseBusyChoice.WAIT -> afterWaiting("dialog.busy.closing", viewModel.occupied, this::closeWhenReady)
            CloseBusyChoice.EXIT_NOW -> exitNow()
            CloseBusyChoice.CANCEL -> Unit
        }
    }

    // Open edits alone lose nothing that is stored already, so the unsaved changes are still asked about.
    private fun exitNow() {
        if (ProjectManager.isBusy) {
            ProjectManager.abort()
            closeWindow()
        } else {
            viewModel.discardEdits()
            confirmDiscard(this::closeWindow)
        }
    }

    // Blocks the window with a pop-up while [waiting] holds, then goes on - not behind an operation or an edit that
    // failed. The result handlers run right after the state was reset, so the decision follows in a later step of the
    // FX thread.
    private fun afterWaiting(busyKey: String, waiting: BooleanBinding, proceed: () -> Unit) {
        errorShown = false
        val failedEdits = ImageEditorWindowView.failedEdits
        if (!waiting.get()) return proceed()
        val popup = HocalDialog.showBusy(pnlRoot.window, busyKey)
        waiting.addListener(object : InvalidationListener {
            override fun invalidated(observable: Observable?) {
                if (waiting.get()) return
                waiting.removeListener(this)
                Platform.runLater {
                    popup.finish()
                    if (!errorShown && failedEdits == ImageEditorWindowView.failedEdits) proceed()
                }
            }
        })
    }

    // What replaces the project closes the editor windows, drops the open edits and the unsaved changes: the user agrees
    // to each of them first.
    private fun confirmReplace(proceed: () -> Unit) {
        confirmEditors(quitting = false) { confirmEdits { confirmDiscard(proceed) } }
    }

    // Open edits go with the project. A project that replaces it drops them itself, so "Discard" just goes on: a file
    // that cannot be read, or a cancelled question, loses nothing.
    private fun confirmEdits(proceed: () -> Unit) {
        if (!viewModel.editsPending.get()) return proceed()
        when (HocalDialog.confirmPendingEdits(pnlRoot.window)) {
            PendingEditsChoice.WAIT -> afterWaiting("dialog.busy.edits", viewModel.editsPending, proceed)
            PendingEditsChoice.DISCARD -> proceed()
            PendingEditsChoice.CANCEL -> Unit
        }
    }

    private fun showBlocking(kind: String?) {
        busyPopup?.finish()
        busyPopup = kind?.let {
            val key = when (it) {
                TaskKinds.LOAD -> "dialog.busy.loading"
                TaskKinds.PASTE -> "dialog.busy.pasting"
                else -> "dialog.busy.moving"
            }
            HocalDialog.showBusy(pnlRoot.window, key)
        }
    }

    @FXML
    private fun onCancelTask(event: TaskCancelEvent) = viewModel.cancelTask(event.taskId)

    private fun closeWindow() {
        editorWindows.closeAll()
        pnlRoot.window?.hide()
    }

    // The backstage covers the window; an action chosen in it closes it first, so its result is not hidden behind it.
    private fun closeBackstage() {
        menuPane.isFileTabActive = false
    }

    // Starts a new project of the template through the manager: tree, gallery and counts follow it, and the project root
    // is selected. Open editor windows and unsaved changes are asked about first; the user can cancel.
    private fun newProject(template: ProjectTemplate) {
        confirmReplace {
            ProjectManager.reset(template.folderStructure(viewModel.templateLanguage))
            viewModel.selectedFolder.set(ProjectManager.projectProperty)
        }
    }

    /**
     * Opens a project file: the user chooses it, is asked for the password if the file needs one, and the file replaces
     * the open project. Cancelling either question leaves the project as it is; a file that cannot be read shows an
     * error and leaves it as it is as well. While the file is read a pop-up blocks the window. The project root is
     * selected afterwards. Open editor windows and unsaved changes are asked about first, see [confirmDiscard]; the user
     * can cancel. The editor windows close once the file has replaced the project. Called by the button of the caption
     * bar and the entry of the backstage.
     */
    @FXML
    fun open() {
        confirmReplace(this::chooseAndLoad)
    }

    private fun chooseAndLoad() {
        val file = HocalDialog.openProjectFile(pnlRoot.window) ?: return
        load(file)
    }

    // The one way a project file is loaded, whether it was chosen in the chooser or in the recent files.
    private fun load(file: Path) {
        val password = try {
            if (ProjectManager.requiresPassword(file)) {
                HocalDialog.passwordPrompt(pnlRoot.window, file.displayName()) ?: return
            } else {
                null
            }
        } catch (e: IOException) {
            forgetIfMissing(file)
            return showError(errorText("window.main.error.open", file, reason(e, saving = false)))
        }
        ProjectManager.load(file, password) { result ->
            result
                .onSuccess {
                    AppSettings.recordOpened(file)
                    viewModel.selectedFolder.set(ProjectManager.projectProperty)
                }
                .onFailure {
                    forgetIfMissing(file)
                    showFileError(it, "window.main.error.open", file, saving = false)
                }
        }
    }

    // A recent file that does not exist any more is not offered again.
    private fun forgetIfMissing(file: Path) {
        if (Files.notExists(file)) AppSettings.removeRecent(file)
    }

    /**
     * Saves the project into the file it is held in, encrypted again if that file is; a project without a file is
     * saved like "Save As". The writing runs in the background, the status bar shows it, and an error is shown when it
     * ends. Called by the button of the caption bar and the entry of the backstage.
     */
    @FXML
    fun save() {
        saveThen {}
    }

    /**
     * Saves the project into a file the user chooses, after asking whether it is protected by a password. Cancelling
     * either question saves nothing; a project that cannot be written shows an error and keeps the file it was held in.
     * The name of the file is the name of the project. Called by the button "Browse" of the page "Save" and Ctrl+Shift+S.
     */
    @FXML
    fun saveAs() {
        saveAsThen {}
    }

    // Saves to the held file, to a chosen one without it; runs [onSaved] only after the project was written.
    private fun saveThen(onSaved: () -> Unit) {
        val file = ProjectManager.projectFile ?: return saveAsThen(onSaved = onSaved)
        ProjectManager.save { result ->
            result
                .onSuccess {
                    AppSettings.recordSaved(file)
                    onSaved()
                }
                .onFailure { showFileError(it, "window.main.error.save", file, saving = true) }
        }
    }

    // Saves to a chosen file; the chooser starts in the given folder, without one at the held file.
    private fun saveAsThen(directory: Path? = null, onSaved: () -> Unit) {
        val file = HocalDialog.saveProjectFile(pnlRoot.window, ProjectManager.projectFile, directory) ?: return
        val password = when (val choice = HocalDialog.passwordChoice(pnlRoot.window)) {
            is PasswordChoice.Cancelled -> return
            is PasswordChoice.Unprotected -> null
            is PasswordChoice.Protected -> choice.password
        }
        ProjectManager.save(file, password) { result ->
            result
                .onSuccess {
                    AppSettings.recordSaved(file)
                    onSaved()
                }
                .onFailure { showFileError(it, "window.main.error.save", file, saving = true) }
        }
    }

    /**
     * Lets the user choose image files and imports them as new media into the folder selected in the project tree, or
     * into the project root if none is selected. Cancelling the choice imports nothing. The import runs in the background;
     * files that cannot be imported are listed in one error when it has ended, after the others were imported. Called by
     * the ribbon button.
     */
    @FXML
    fun import() {
        val files = HocalDialog.openImageFiles(pnlRoot.window)
        if (files.isEmpty()) return
        importInto(viewModel.selectedFolder.get() ?: ProjectManager.projectProperty, files)
    }

    // What is dragged out of the window: the files to fill once the drag leaves it.
    private class OutwardDrag(val drag: DragExport.Drag) {
        var droppedInside = false
    }

    private var outwardDrag: OutwardDrag? = null

    private val systemClipboard = SystemClipboard()

    /** The open editor windows; the window sets them. */
    internal lateinit var editorWindows: EditorWindows

    /** The temporary files of what is dragged or copied out; the window sets its own and closes it. */
    internal var dragExport = DragExport()

    // The content of the dragged files is written only when the drag leaves the window, and removed again after a drag
    // that ended inside.
    private fun followDragsOut() {
        pnlRoot.addEventFilter(DragEvent.DRAG_DROPPED) { outwardDrag?.droppedInside = true }
        pnlRoot.addEventHandler(DragEvent.DRAG_EXITED) {
            outwardDrag?.takeUnless { it.droppedInside }?.drag?.fill(ProjectManager::resolveContent)
        }
        pnlRoot.addEventHandler(DragEvent.DRAG_DONE) { finishDragOut() }
    }

    @FXML
    private fun onDragOut(event: DragOutEvent) {
        val drag = event.folder?.let { dragExport.prepare(it) } ?: dragExport.prepare(event.media)
        outwardDrag = OutwardDrag(drag)
        event.files = drag.files
    }

    private fun finishDragOut() {
        val current = outwardDrag ?: return
        outwardDrag = null
        if (!current.drag.filled || current.droppedInside) current.drag.discard()
    }

    /**
     * Imports the files dropped from outside onto the tree or the gallery. What is no supported image is named in the
     * same error as the files the import could not take.
     */
    @FXML
    private fun onDropFiles(event: FilesDropEvent) {
        val (files, rejected) = ImageFiles.split(event.files)
        importInto(event.target, files, rejected)
    }

    private fun importInto(
        target: ProjectContainerModel,
        files: List<Path>,
        rejected: List<ImportFailure> = emptyList(),
        ended: () -> Unit = {},
    ) {
        ProjectManager.import(target, files) { result ->
            ended()
            val failed = result.getOrThrow().failed + rejected
            if (failed.isNotEmpty()) showError(failed.toErrorText(bundle))
        }
    }

    /**
     * Exports the selected media: one medium into a file the user chooses, several into a folder the user chooses, each
     * under its stored name and extension. If files of these names exist in the folder already, the user is asked once
     * what happens with them. Cancelling a choice exports nothing. The files are written in the background; media that
     * cannot be written are listed in one error when it has ended, after the others were written. The project does not
     * change. Called by the ribbon button and the entry of the context menu of the tiles.
     */
    @FXML
    fun export() {
        val media = viewModel.selectedMedia.toList()
        val items = when (media.size) {
            0 -> return
            1 -> {
                val target = HocalDialog.saveExportFile(pnlRoot.window, MediaExport.fileName(media[0])) ?: return
                MediaExport.toFile(media[0], target)
            }
            else -> {
                val folder = HocalDialog.chooseExportFolder(pnlRoot.window) ?: return
                MediaExport.toFolder(media, folder) { HocalDialog.confirmExportCollision(pnlRoot.window, it) } ?: return
            }
        }
        ProjectManager.export(items) { result ->
            val failures = result.getOrThrow()
            if (failures.isNotEmpty()) showError(failures.toExportErrorText(bundle))
        }
    }

    /**
     * Deletes the selected media from the project, but only after the user confirmed the question; cancelling leaves the
     * project as it is. Afterwards the project has unsaved changes. Called by the entry of the context menu of the tiles
     * and the Delete key.
     */
    @FXML
    fun delete() {
        val count = viewModel.selectedMedia.size
        val open = editorWindows.isOpen(viewModel.selectedMedia)
        if (count == 0 || !HocalDialog.confirmDeleteMedia(pnlRoot.window, count, open)) return
        viewModel.deleteSelected()
    }

    /** Selects all media of the selected folder. Called by the ribbon button. */
    @FXML
    fun selectAll() {
        viewModel.selectAll()
    }

    /** Clears the selection of media. Called by the ribbon button. */
    @FXML
    fun selectNone() {
        viewModel.selectNone()
    }

    // The error of a failed operation on a project file: an error of the file system is told in words, anything else is a bug.
    private fun showFileError(error: Throwable, key: String, file: Path, saving: Boolean) {
        if (error !is IOException) throw error
        showError(errorText(key, file, reason(error, saving)))
    }

    private fun showError(text: String) {
        errorShown = true
        HocalDialog.error(pnlRoot.window, text)
    }

    private fun errorText(key: String, file: Path, reason: String): String =
        MessageFormat.format(bundle.getString(key), file.displayName(), reason)

    // The reason is told in the words of the bundle; only an error of the file system is reported as the system words it.
    private fun reason(error: IOException, saving: Boolean): String {
        val key = when (error) {
            is WrongProjectPasswordException, is ProjectPasswordRequiredException -> "password"
            is NewerProjectFileException -> "newer"
            is DamagedProjectFileException, is TamperedProjectFileException -> "damaged"
            is InvalidProjectFileException -> if (saving) "incomplete" else "invalid"
            else -> return MessageFormat.format(
                bundle.getString("window.main.error.reason.io"),
                error.message ?: error.javaClass.simpleName,
            )
        }
        return bundle.getString("window.main.error.reason.$key")
    }

    private fun startFromTemplate(template: ProjectTemplate) {
        closeBackstage()
        newProject(template)
    }

    private fun openRecentFile(file: Path) {
        closeBackstage()
        confirmReplace { load(file) }
    }

    private fun saveIntoFolder(folder: Path) {
        closeBackstage()
        saveAsThen(folder) {}
    }

    private fun showSettings() {
        closeBackstage()
        SettingsWindow().apply { initOwner(pnlRoot.window) }.show()
    }

    // A double click on the tile of an image.
    @FXML
    private fun onActivateMedia(event: MediaActivateEvent) {
        editorWindows.open(event.medium, checkNotNull(pnlRoot.window) { "A tile is shown in a window" })
    }

    @FXML
    private fun openFromBackstage() {
        closeBackstage()
        open()
    }

    // The entries of the context menu of the folders; each acts on the selected node of the tree.
    @FXML
    private fun onNewFolder() {
        val parent = viewModel.selectedFolder.get() ?: return
        val siblings = parent.folderModels.map { it.name.orEmpty() }
        val name = HocalDialog.newFolderName(pnlRoot.window, siblings) ?: return
        viewModel.createFolder(name)
    }

    @FXML
    private fun onRenameFolder() {
        val folder = viewModel.selectedFolder.get() as? ProjectFolderModel ?: return
        val parent = ProjectManager.parentOf(folder) ?: return
        val siblings = parent.folderModels.filter { it !== folder }.map { it.name.orEmpty() }
        val name = HocalDialog.renameFolderName(pnlRoot.window, folder.name.orEmpty(), siblings) ?: return
        viewModel.renameFolder(folder, name)
    }

    @FXML
    private fun onCutFolder() {
        if (viewModel.selectedFolder.get() !is ProjectFolderModel) return
        viewModel.cutFolder()
        putOwn(null)
    }

    @FXML
    private fun onCopyFolder() {
        val folder = viewModel.selectedFolder.get() as? ProjectFolderModel ?: return
        viewModel.copyFolder()
        copyOut { dragExport.prepare(folder) }
    }

    // "Paste" of the tree: what the clipboard holds goes into the selected node. A cut folder or cut media are moved like
    // dragged ones. Copying the content writes files, which can fail; nothing is added to the project then.
    @FXML
    private fun onPaste() {
        val target = viewModel.selectedFolder.get() ?: return
        if (pasteFromOutside(target)) return
        if (ProjectManager.clipboardProperty.get() is ProjectClipboard.Media) return pasteMedia(target)
        val cut = ProjectManager.cutFolderInClipboard()
        if (cut != null) return move(cut, target)
        try {
            viewModel.pasteFolder()
        } catch (e: IOException) {
            showError(MessageFormat.format(bundle.getString("window.main.error.paste"), e.localizedMessage))
        }
    }

    /**
     * Asks for the new name of the selected medium, which must be free beside it, and renames it. Called by the entry of
     * the context menu of the tiles and F2.
     */
    @FXML
    fun renameMedia() {
        val medium = viewModel.selectedMedia.singleOrNull() ?: return
        val container = viewModel.selectedFolder.get() ?: return
        val others = container.mediaModels.filter { it !== medium }.map { it.name.orEmpty() }
        val name = HocalDialog.renameMediaName(pnlRoot.window, medium.name.orEmpty(), others) ?: return
        viewModel.renameMedia(medium, name)
    }

    /** Puts the selected media into the clipboard to be moved. Called by ribbon button, tile menu and Ctrl+X. */
    @FXML
    fun cut() {
        if (viewModel.selectedMedia.isEmpty()) return
        viewModel.cutMedia()
        putOwn(null)
    }

    /**
     * Puts the selected media into the clipboard to be copied, and as files onto the clipboard of the system. Called by
     * ribbon button, tile menu and Ctrl+C.
     */
    @FXML
    fun copy() {
        val media = viewModel.selectedMedia.toList()
        if (media.isEmpty()) return
        viewModel.copyMedia()
        copyOut { dragExport.prepare(media) }
    }

    /**
     * Pastes into the shown folder what another application put onto the clipboard of the system, or else the media of
     * the clipboard. Called by ribbon button, tile menu and Ctrl+V.
     */
    @FXML
    fun paste() {
        val target = viewModel.selectedFolder.get() ?: return
        if (!pasteFromOutside(target)) pasteMedia(target)
    }

    /** Reads whether the clipboard of the system holds something from outside, which "Paste" follows. */
    internal fun readSystemClipboard() {
        viewModel.externalContent.set(systemClipboard.hasExternalContent())
    }

    /** Takes the files of this run off the clipboard of the system, before they are removed. */
    internal fun releaseSystemClipboard() {
        systemClipboard.release()
    }

    private fun putOwn(files: DragExport.Drag?) {
        systemClipboard.putOwn(files)
        readSystemClipboard()
    }

    // Copies are files with their content at once, because nothing tells when they are pasted.
    private fun copyOut(prepare: () -> DragExport.Drag) {
        val files = try {
            prepare().also { it.fill(ProjectManager::resolveContent) }
        } catch (e: IOException) {
            showError(MessageFormat.format(bundle.getString("window.main.error.copyOut"), e.localizedMessage))
            null
        }
        putOwn(files)
    }

    // Imports the image files or the picture another application put onto the clipboard; false without any.
    private fun pasteFromOutside(target: ProjectContainerModel): Boolean {
        val files = systemClipboard.externalFiles()
        if (files.any(ImageFiles::isSupported)) {
            val (supported, rejected) = ImageFiles.split(files)
            importInto(target, supported, rejected)
            return true
        }
        val image = systemClipboard.externalImage() ?: return false
        pastePicture(target, image)
        return true
    }

    // A picture without a file is written into one, which is imported and removed again. Its name is numbered if taken.
    private fun pastePicture(target: ProjectContainerModel, image: Image) {
        val base = bundle.getString("window.main.paste.imageName")
        val taken = target.mediaModels.map { it.name.orEmpty().lowercase() }.toSet()
        val name = generateSequence(1) { it + 1 }
            .map { if (it == 1) base else "$base ($it)" }
            .first { it.lowercase() !in taken }
        val file = try {
            dragExport.emptyDirectory().resolve("$name.png").also { ImageFiles.write(image, it, ImageFormat.PNG) }
        } catch (e: IOException) {
            return showError(MessageFormat.format(bundle.getString("window.main.error.paste"), e.localizedMessage))
        }
        importInto(target, listOf(file)) {
            runCatching {
                Files.delete(file)
                Files.delete(file.parent)
            }
        }
    }

    // The media of the clipboard go into [target]: cut ones are moved, copied ones are copied.
    private fun pasteMedia(target: ProjectContainerModel) {
        val held = ProjectManager.clipboardProperty.get() as? ProjectClipboard.Media ?: return
        if (!ProjectManager.canPaste(target)) return
        if (held.isCut) return move(ProjectManager.mediaInClipboard(), target)
        val duplicates = ProjectManager.pasteDuplicates(target)
        val conflict = if (duplicates.isEmpty()) null else askMediaConflict(duplicates, target) ?: return
        viewModel.pasteMedia(target, conflict, reportError("window.main.error.paste"))
    }

    // Reports the error of an operation that changes the project.
    private fun <T> reportError(errorKey: String): (Result<T>) -> Unit = { result ->
        result.onFailure { showError(MessageFormat.format(bundle.getString(errorKey), it.localizedMessage)) }
    }

    @FXML
    private fun onDeleteFolder() {
        val folder = viewModel.selectedFolder.get() as? ProjectFolderModel ?: return
        val statistics = viewModel.folderStatistics(folder)
        val confirmed = HocalDialog.confirmDeleteFolder(
            pnlRoot.window,
            folder.name.orEmpty(),
            statistics.folderCount,
            statistics.mediaCount,
            editorWindows.isOpen(folder.mediaBelow()),
        )
        if (confirmed) viewModel.deleteFolder(folder)
    }

    // What was dragged onto a node of the tree.
    @FXML
    private fun onMoveFolder(event: FolderMoveEvent) {
        move(event.folder, event.target)
    }

    @FXML
    private fun onMoveMedia(event: MediaMoveEvent) {
        move(viewModel.selectedMedia.toList(), event.target)
    }

    // The one way media are moved, whether they were dragged or cut and pasted.
    private fun move(media: List<ProjectMediaModel>, target: ProjectContainerModel) {
        if (!ProjectManager.canMoveMedia(media, target)) return
        val duplicates = ProjectManager.mediaDuplicates(media, target)
        val conflict = if (duplicates.isEmpty()) null else askMediaConflict(duplicates, target) ?: return
        viewModel.moveMedia(media, target, conflict, reportError("window.main.error.move"))
    }

    // The one way a folder is moved, whether it was dragged or cut and pasted: the questions of a name conflict first,
    // then the manager moves it.
    private fun move(folder: ProjectFolderModel, target: ProjectContainerModel) {
        if (!ProjectManager.canMove(folder, target)) return
        val namesake = ProjectManager.namesakeOf(folder, target)
        val conflict = if (namesake == null) null else askFolderConflict(folder, target, namesake) ?: return
        viewModel.moveFolder(folder, target, conflict, reportError("window.main.error.move"))
    }

    // Asks until the user decided or cancelled; a cancelled follow-up question leads back to the choice.
    private fun askFolderConflict(
        folder: ProjectFolderModel,
        target: ProjectContainerModel,
        namesake: ProjectFolderModel,
    ): FolderConflict? {
        val name = folder.name.orEmpty()
        while (true) {
            val choice = HocalDialog.confirmFolderConflict(
                pnlRoot.window,
                name,
                nameOf(target),
                ProjectManager.exportingProperty,
            )
            when (choice) {
                FolderConflictChoice.CANCEL -> return null
                FolderConflictChoice.REPLACE -> {
                    val content = ProjectManager.replacedContent(folder, target)
                    // The moved folder may lie inside the replaced one; its own media stay.
                    val moved = folder.mediaBelow().toSet()
                    val confirmed = HocalDialog.confirmReplaceFolder(
                        pnlRoot.window,
                        namesake.name.orEmpty(),
                        content.folderCount,
                        content.mediaCount,
                        editorWindows.isOpen(namesake.mediaBelow().filter { it !in moved }),
                    )
                    if (confirmed) return FolderConflict.Replace
                }
                FolderConflictChoice.MERGE -> {
                    val duplicates = ProjectManager.mergeDuplicates(folder, namesake)
                    if (duplicates.isEmpty()) return FolderConflict.Merge()
                    askMediaConflict(duplicates, namesake)?.let { return FolderConflict.Merge(it) }
                }
                FolderConflictChoice.RENAME -> {
                    val siblings = target.folderModels.map { it.name.orEmpty() }
                    HocalDialog.renameFolderName(pnlRoot.window, name, siblings)?.let { return FolderConflict.Rename(it) }
                }
            }
        }
    }

    private fun askMediaConflict(duplicates: List<ProjectMediaModel>, target: ProjectContainerModel): MediaConflict? {
        while (true) {
            val choice = HocalDialog.confirmMediaConflict(
                pnlRoot.window,
                duplicates.size,
                nameOf(target),
                ProjectManager.exportingProperty,
            )
            if (choice != MediaConflict.REPLACE) return choice
            val open = editorWindows.isOpen(duplicates)
            if (HocalDialog.confirmReplaceMedia(pnlRoot.window, duplicates.size, open)) return choice
        }
    }

    // The name a folder or the project is shown with.
    private fun nameOf(container: ProjectContainerModel): String =
        (container as? ProjectFolderModel)?.name
            ?: viewModel.projectName.value
            ?: bundle.getString("component.projectTree.root")

    @FXML
    private fun onShowFolderProperties() {
        val container = viewModel.selectedFolder.get() ?: return
        FolderPropertiesWindow().apply {
            initOwner(pnlRoot.window)
            nameProperty.set(nameOf(container))
            statisticsProperty.set(viewModel.folderStatistics(container))
        }.show()
    }

    @FXML
    private fun saveFromBackstage() {
        closeBackstage()
        save()
    }

    @FXML
    private fun saveAsFromBackstage() {
        closeBackstage()
        saveAs()
    }

    private fun exitFromBackstage() {
        closeBackstage()
        viewModel.exit()
    }
}
