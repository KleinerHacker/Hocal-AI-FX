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
import javafx.beans.binding.Bindings
import javafx.beans.property.DoubleProperty
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Button
import javafx.scene.control.MenuItem
import javafx.scene.control.SplitPane
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.util.toErrorText
import org.pcsoft.app.hocal.app.ui.util.toExportErrorText
import org.pcsoft.app.hocal.app.ui.util.window
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.UnsavedChoice
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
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
 * The view carries out "New", "Open", "Save", "Save As", "Import", "Export" and "Delete", and asks what happens with unsaved changes before a
 * project is discarded, see [confirmDiscard]: it asks the user through the dialogs of [HocalDialog], with the
 * window of the view as parent.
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
    private lateinit var mniSave: MenuItem

    @FXML
    private lateinit var btnSave: Button

    @FXML
    private lateinit var mniExport: MenuItem

    @FXML
    private lateinit var btnExport: Button

    @FXML
    private lateinit var mniDelete: MenuItem

    @InjectViewModel
    private lateinit var viewModel: MainWindowViewModel

    private lateinit var bundle: ResourceBundle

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
        // The tree owns the selection while the user works with it; the view model keeps the one selection of the
        // window, which the gallery shows and the status bar counts.
        tree.selectedFolderProperty().bindBidirectional(viewModel.selectedFolder)
        gallery.folderProperty().bind(viewModel.selectedFolder)
        // The gallery clears the selection when the folder changes and the view model writes it for "Select All"; both ways.
        gallery.selectedMediaProperty().bindContentBidirectional(viewModel.selectedMedia)
        mniSave.disableProperty().bind(viewModel.saveDisabled)
        btnSave.disableProperty().bind(viewModel.saveDisabled)
        mniExport.disableProperty().bind(viewModel.selectionEmpty)
        btnExport.disableProperty().bind(viewModel.selectionEmpty)
        mniDelete.disableProperty().bind(viewModel.selectionEmpty)
        statusBar.selectedFolderProperty().bind(viewModel.selectedFolder)
    }

    /**
     * Tells whether the open project may be discarded now, which "New", "Open" and closing the window ask before they
     * do it. Without unsaved changes it may, without a question. Otherwise the user is asked: "Yes" saves first and
     * allows it only if the project was written, "No" allows it, "Cancel" does not.
     */
    internal fun confirmDiscard(): Boolean {
        if (!ProjectManager.hasUnsavedChanges) return true
        return when (HocalDialog.confirmUnsavedChanges(pnlRoot.window)) {
            UnsavedChoice.SAVE -> save()
            UnsavedChoice.DISCARD -> true
            UnsavedChoice.CANCEL -> false
        }
    }

    /**
     * Starts a new project through the [ProjectManager]: tree, gallery and counts follow the empty project, and the
     * project root is selected. Unsaved changes are asked about first, see [confirmDiscard]; the user can cancel.
     * Called by the menu entry and the toolbar button.
     */
    @FXML
    fun newProject() {
        if (!confirmDiscard()) return
        ProjectManager.reset()
        viewModel.selectedFolder.set(ProjectManager.projectProperty)
    }

    /**
     * Opens a project file: the user chooses it, is asked for the password if the file needs one, and the file replaces
     * the open project. Cancelling either question leaves the project as it is; a file that cannot be read shows an
     * error and leaves it as it is as well. The project root is selected afterwards. Unsaved changes are asked about
     * first, see [confirmDiscard]; the user can cancel. Called by the menu entry and the toolbar button.
     */
    @FXML
    fun open() {
        if (!confirmDiscard()) return
        val file = HocalDialog.openProjectFile(pnlRoot.window) ?: return
        try {
            val password = if (ProjectManager.requiresPassword(file)) {
                HocalDialog.passwordPrompt(pnlRoot.window, file.displayName()) ?: return
            } else {
                null
            }
            ProjectManager.load(file, password)
            viewModel.selectedFolder.set(ProjectManager.projectProperty)
        } catch (e: IOException) {
            HocalDialog.error(pnlRoot.window, errorText("window.main.error.open", file, reason(e, saving = false)))
        }
    }

    /**
     * Saves the project into the file it is held in, encrypted again if that file is; a project without a file is
     * saved like "Save As". Called by the menu entry and the toolbar button.
     *
     * @return whether the project was written; `false` if the user cancelled or the writing failed
     */
    @FXML
    fun save(): Boolean {
        val file = ProjectManager.projectFile ?: return saveAs()
        return try {
            ProjectManager.save()
            true
        } catch (e: IOException) {
            HocalDialog.error(pnlRoot.window, errorText("window.main.error.save", file, reason(e, saving = true)))
            false
        }
    }

    /**
     * Saves the project into a file the user chooses, after asking whether it is protected by a password. Cancelling
     * either question saves nothing; a project that cannot be written shows an error and keeps the file it was held in.
     * The name of the file is the name of the project. Called by the menu entry and the toolbar button.
     *
     * @return whether the project was written; `false` if the user cancelled or the writing failed
     */
    @FXML
    fun saveAs(): Boolean {
        val file = HocalDialog.saveProjectFile(pnlRoot.window, ProjectManager.projectFile) ?: return false
        val password = when (val choice = HocalDialog.passwordChoice(pnlRoot.window)) {
            is PasswordChoice.Cancelled -> return false
            is PasswordChoice.Unprotected -> null
            is PasswordChoice.Protected -> choice.password
        }
        return try {
            ProjectManager.save(file, password)
            true
        } catch (e: IOException) {
            HocalDialog.error(pnlRoot.window, errorText("window.main.error.save", file, reason(e, saving = true)))
            false
        }
    }

    /**
     * Lets the user choose image files and imports them as new media into the folder selected in the project tree, or
     * into the project root if none is selected. Cancelling the choice imports nothing. Files that cannot be imported
     * are listed in one error, after the others were imported. Called by the menu entry and the toolbar button.
     */
    @FXML
    fun import() {
        val files = HocalDialog.openImageFiles(pnlRoot.window)
        if (files.isEmpty()) return
        val target = viewModel.selectedFolder.get() ?: ProjectManager.projectProperty
        val result = ProjectManager.import(target, files)
        if (result.failed.isEmpty()) return
        HocalDialog.error(pnlRoot.window, result.failed.toErrorText(bundle))
    }

    /**
     * Exports the selected media: one medium into a file the user chooses, several into a folder the user chooses, each
     * under its stored name and extension. If files of these names exist in the folder already, the user is asked once
     * what happens with them. Cancelling a choice exports nothing; media that cannot be written are listed in one error,
     * after the others were written. The project does not change. Called by the menu entry and the toolbar button.
     */
    @FXML
    fun export() {
        val media = viewModel.selectedMedia.toList()
        val failures = when (media.size) {
            0 -> return
            1 -> {
                val target = HocalDialog.saveExportFile(pnlRoot.window, MediaExport.fileName(media[0])) ?: return
                MediaExport.toFile(media[0], target)
            }
            else -> {
                val folder = HocalDialog.chooseExportFolder(pnlRoot.window) ?: return
                MediaExport.toFolder(media, folder) { HocalDialog.confirmExportCollision(pnlRoot.window, it) }
            }
        }
        if (failures.isEmpty()) return
        HocalDialog.error(pnlRoot.window, failures.toExportErrorText(bundle))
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
