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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.beans.Observable
import javafx.beans.binding.Bindings
import javafx.beans.property.DoubleProperty
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.control.MenuItem
import javafx.scene.control.SplitPane
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
import org.pcsoft.app.hocal.app.ui.dialog.CloseBusyChoice
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.UnsavedChoice
import org.pcsoft.app.hocal.app.ui.util.toErrorText
import org.pcsoft.app.hocal.app.ui.util.toExportErrorText
import org.pcsoft.app.hocal.app.ui.util.window
import org.pcsoft.app.hocal.app.util.displayName
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.InvalidProjectFileException
import org.pcsoft.app.hocal.model.storage.NewerProjectFileException
import org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException
import java.io.IOException
import java.net.URL
import java.nio.file.Path
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * View of the main window content; connects the components with the view model.
 *
 * Menu, toolbar (icons included) and all components are defined in the FXML. The components get their model and the
 * selection by bindings that this view sets up in [initialize]; the model is the one project of the [ProjectManager],
 * the selection starts at its root.
 *
 * The view carries out "New", "Open", "Save", "Save As", "Import", "Export" and "Delete". Saving, loading, importing and
 * exporting run in the background of the [ProjectManager]: the view starts them and handles the result, which arrives
 * on the FX thread, and the entries that would clash with a running operation are disabled by bindings. While a project
 * file is loaded a pop-up blocks the window. Before a project is discarded the user is asked what happens with unsaved
 * changes, see [confirmDiscard]; closing the window while an operation runs is asked about as well, see [requestClose].
 * The dialogs are those of [HocalDialog], with the window of the view as parent.
 */
class MainWindowView : FxmlView<MainWindowViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: BorderPane

    @FXML
    private lateinit var tree: ProjectTree

    @FXML
    private lateinit var gallery: Gallery

    @FXML
    private lateinit var statusBar: ProjectStatusBar

    @FXML
    private lateinit var splMain: SplitPane

    @FXML
    private lateinit var mniNew: MenuItem

    @FXML
    private lateinit var mniOpen: MenuItem

    @FXML
    private lateinit var btnOpen: Button

    @FXML
    private lateinit var mniSave: MenuItem

    @FXML
    private lateinit var btnSave: Button

    @FXML
    private lateinit var mniSaveAs: MenuItem

    @FXML
    private lateinit var btnSaveAs: Button

    @FXML
    private lateinit var mniImport: MenuItem

    @FXML
    private lateinit var btnImport: Button

    @FXML
    private lateinit var mniExport: MenuItem

    @FXML
    private lateinit var btnExport: Button

    @FXML
    private lateinit var mniDelete: MenuItem

    @InjectViewModel
    private lateinit var viewModel: MainWindowViewModel

    private lateinit var bundle: ResourceBundle

    // Whether the handling of a result showed an error since the wait for a running operation started; the window does not
    // close behind an operation that failed, because its error is what the user has to read.
    private var errorShown = false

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
        tree.projectProperty().bind(project)
        tree.projectNameProperty().bind(viewModel.projectName)
        tree.modifiedProperty().bind(viewModel.modified)
        statusBar.projectProperty().bind(project)
        statusBar.savingProperty().bind(viewModel.saving)
        statusBar.importingProperty().bind(viewModel.importing)
        statusBar.exportingProperty().bind(viewModel.exporting)
        // The tree owns the selection while the user works with it; the view model keeps the one selection of the
        // window, which the gallery shows and the status bar counts.
        tree.selectedFolderProperty().bindBidirectional(viewModel.selectedFolder)
        gallery.folderProperty().bind(viewModel.selectedFolder)
        // The gallery clears the selection when the folder changes and the view model writes it for "Select All"; both ways.
        gallery.selectedMediaProperty().bindContentBidirectional(viewModel.selectedMedia)
        gallery.exportDisabledProperty().bind(viewModel.exporting)
        gallery.deleteDisabledProperty().bind(viewModel.replaceBlocked)
        // Menu entry and toolbar button of an action bind to the same binding of the view model.
        mniNew.disableProperty().bind(viewModel.replaceBlocked)
        mniOpen.disableProperty().bind(viewModel.replaceBlocked)
        btnOpen.disableProperty().bind(viewModel.replaceBlocked)
        mniSave.disableProperty().bind(viewModel.saveDisabled)
        btnSave.disableProperty().bind(viewModel.saveDisabled)
        mniSaveAs.disableProperty().bind(viewModel.changingRunning)
        btnSaveAs.disableProperty().bind(viewModel.changingRunning)
        mniImport.disableProperty().bind(viewModel.changingRunning)
        btnImport.disableProperty().bind(viewModel.changingRunning)
        mniExport.disableProperty().bind(viewModel.exportDisabled)
        btnExport.disableProperty().bind(viewModel.exportDisabled)
        mniDelete.disableProperty().bind(viewModel.deleteDisabled)
        statusBar.selectedFolderProperty().bind(viewModel.selectedFolder)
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

    /**
     * Handles every request to close the window: the close button, Alt+F4 and "Exit". While no operation runs, unsaved
     * changes are asked about first, see [confirmDiscard], and the window closes. While an operation (save, import,
     * export) runs the user is asked what happens: "Wait and exit" blocks the window with a pop-up until the operation
     * has ended and then closes it - not behind an operation that failed -, "Exit now" aborts the operations and closes
     * the window, with the process staying alive in the background until a project file that is just being replaced is
     * complete, and "Cancel" leaves everything as it is. The window itself never closes on its own request; this
     * method does it.
     */
    internal fun requestClose() {
        if (!ProjectManager.isBusy) return confirmDiscard(this::closeWindow)
        when (HocalDialog.confirmCloseWhileBusy(pnlRoot.window)) {
            CloseBusyChoice.WAIT -> waitThenClose()
            CloseBusyChoice.EXIT_NOW -> {
                ProjectManager.abort()
                closeWindow()
            }
            CloseBusyChoice.CANCEL -> Unit
        }
    }

    // Blocks the window with a pop-up until no operation runs any more, then asks to close again. The result handlers of
    // the operations run right after their state was reset, so the decision follows in a later step of the FX thread.
    private fun waitThenClose() {
        errorShown = false
        if (!ProjectManager.isBusy) return requestClose()
        val popup = HocalDialog.showBusy(pnlRoot.window, "dialog.busy.closing")
        ProjectManager.busy.addListener(object : InvalidationListener {
            override fun invalidated(observable: Observable?) {
                if (ProjectManager.isBusy) return
                ProjectManager.busy.removeListener(this)
                Platform.runLater {
                    popup.finish()
                    if (!errorShown) requestClose()
                }
            }
        })
    }

    private fun closeWindow() {
        pnlRoot.window?.hide()
    }

    /**
     * Starts a new project through the [ProjectManager]: tree, gallery and counts follow the empty project, and the
     * project root is selected. Unsaved changes are asked about first, see [confirmDiscard]; the user can cancel.
     * Called by the menu entry.
     */
    @FXML
    fun newProject() {
        confirmDiscard {
            ProjectManager.reset()
            viewModel.selectedFolder.set(ProjectManager.projectProperty)
        }
    }

    /**
     * Opens a project file: the user chooses it, is asked for the password if the file needs one, and the file replaces
     * the open project. Cancelling either question leaves the project as it is; a file that cannot be read shows an
     * error and leaves it as it is as well. While the file is read a pop-up blocks the window. The project root is
     * selected afterwards. Unsaved changes are asked about first, see [confirmDiscard]; the user can cancel. Called by the
     * menu entry and the toolbar button.
     */
    @FXML
    fun open() {
        confirmDiscard(this::chooseAndLoad)
    }

    private fun chooseAndLoad() {
        val file = HocalDialog.openProjectFile(pnlRoot.window) ?: return
        val password = try {
            if (ProjectManager.requiresPassword(file)) {
                HocalDialog.passwordPrompt(pnlRoot.window, file.displayName()) ?: return
            } else {
                null
            }
        } catch (e: IOException) {
            return showError(errorText("window.main.error.open", file, reason(e, saving = false)))
        }
        val popup = HocalDialog.showBusy(pnlRoot.window, "dialog.busy.loading")
        ProjectManager.load(file, password) { result ->
            popup.finish()
            result
                .onSuccess { viewModel.selectedFolder.set(ProjectManager.projectProperty) }
                .onFailure { showFileError(it, "window.main.error.open", file, saving = false) }
        }
    }

    /**
     * Saves the project into the file it is held in, encrypted again if that file is; a project without a file is
     * saved like "Save As". The writing runs in the background, the status bar shows it, and an error is shown when it
     * ends. Called by the menu entry and the toolbar button.
     */
    @FXML
    fun save() {
        saveThen {}
    }

    /**
     * Saves the project into a file the user chooses, after asking whether it is protected by a password. Cancelling
     * either question saves nothing; a project that cannot be written shows an error and keeps the file it was held in.
     * The name of the file is the name of the project. Called by the menu entry and the toolbar button.
     */
    @FXML
    fun saveAs() {
        saveAsThen {}
    }

    // Saves to the held file, to a chosen one without it; runs [onSaved] only after the project was written.
    private fun saveThen(onSaved: () -> Unit) {
        val file = ProjectManager.projectFile ?: return saveAsThen(onSaved)
        ProjectManager.save { result ->
            result
                .onSuccess { onSaved() }
                .onFailure { showFileError(it, "window.main.error.save", file, saving = true) }
        }
    }

    private fun saveAsThen(onSaved: () -> Unit) {
        val file = HocalDialog.saveProjectFile(pnlRoot.window, ProjectManager.projectFile) ?: return
        val password = when (val choice = HocalDialog.passwordChoice(pnlRoot.window)) {
            is PasswordChoice.Cancelled -> return
            is PasswordChoice.Unprotected -> null
            is PasswordChoice.Protected -> choice.password
        }
        ProjectManager.save(file, password) { result ->
            result
                .onSuccess { onSaved() }
                .onFailure { showFileError(it, "window.main.error.save", file, saving = true) }
        }
    }

    /**
     * Lets the user choose image files and imports them as new media into the folder selected in the project tree, or
     * into the project root if none is selected. Cancelling the choice imports nothing. The import runs in the background;
     * files that cannot be imported are listed in one error when it has ended, after the others were imported. Called by
     * the menu entry and the toolbar button.
     */
    @FXML
    fun import() {
        val files = HocalDialog.openImageFiles(pnlRoot.window)
        if (files.isEmpty()) return
        val target = viewModel.selectedFolder.get() ?: ProjectManager.projectProperty
        ProjectManager.import(target, files) { result ->
            val failed = result.getOrThrow().failed
            if (failed.isNotEmpty()) showError(failed.toErrorText(bundle))
        }
    }

    /**
     * Exports the selected media: one medium into a file the user chooses, several into a folder the user chooses, each
     * under its stored name and extension. If files of these names exist in the folder already, the user is asked once
     * what happens with them. Cancelling a choice exports nothing. The files are written in the background; media that
     * cannot be written are listed in one error when it has ended, after the others were written. The project does not
     * change. Called by the menu entry, the entry of the context menu of the tiles and the toolbar button.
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
     * project as it is. Afterwards the project has unsaved changes. Called by the menu entry, the entry of the context menu of
     * the tiles and the Delete key.
     */
    @FXML
    fun delete() {
        val count = viewModel.selectedMedia.size
        if (count == 0 || !HocalDialog.confirmDeleteMedia(pnlRoot.window, count)) return
        viewModel.deleteSelected()
    }

    /** Selects all media of the selected folder. Called by the menu entry. */
    @FXML
    fun selectAll() {
        viewModel.selectAll()
    }

    /** Clears the selection of media. Called by the menu entry. */
    @FXML
    fun selectNone() {
        viewModel.selectNone()
    }

    /** Selects the media of the selected folder that are not selected, and no longer the others. Called by the menu entry. */
    @FXML
    fun invertSelection() {
        viewModel.invertSelection()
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

    @FXML
    private fun onExit() {
        viewModel.exit()
    }
}
