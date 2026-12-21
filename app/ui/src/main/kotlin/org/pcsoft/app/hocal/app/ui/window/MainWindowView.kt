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
import javafx.scene.control.SplitPane
import javafx.scene.layout.BorderPane
import org.pcsoft.app.hocal.app.ui.HocalDialog
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.UnsavedChoice
import org.pcsoft.app.hocal.app.ui.component.Gallery
import org.pcsoft.app.hocal.app.ui.component.ProjectStatusBar
import org.pcsoft.app.hocal.app.ui.component.ProjectTree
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
 * The view carries out "New", "Open", "Save" and "Save As", and asks what happens with unsaved changes before a
 * project is discarded, see [confirmDiscard]: it asks the user through the handlers [chooseOpenFile],
 * [chooseSaveFile], [askPassword], [choosePassword], [confirmUnsavedChanges] and [showError], which show the real dialogs of [HocalDialog] with
 * the window of the view as parent; tests replace them.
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

    @InjectViewModel
    private lateinit var viewModel: MainWindowViewModel

    private lateinit var bundle: ResourceBundle

    /** Lets the user choose the project file to open; `null` when the user cancels. */
    internal var chooseOpenFile: () -> Path? = { HocalDialog.openProjectFile(pnlRoot.scene?.window) }

    /** Lets the user choose the file to save to, starting from the file the project is held in; `null` when cancelled. */
    internal var chooseSaveFile: (current: Path?) -> Path? =
        { current -> HocalDialog.saveProjectFile(pnlRoot.scene?.window, current) }

    /** Asks for the password of an encrypted project file, gets the file; `null` when the user cancels. */
    internal var askPassword: (file: Path) -> CharArray? =
        { file -> HocalDialog.passwordPrompt(pnlRoot.scene?.window, fileName(file)) }

    /** Asks whether the project is saved with a password and which; [PasswordChoice.Cancelled] aborts the saving. */
    internal var choosePassword: () -> PasswordChoice = { HocalDialog.passwordChoice(pnlRoot.scene?.window) }

    /** Asks what happens with the unsaved changes of the project: save, discard or cancel what was started. */
    internal var confirmUnsavedChanges: () -> UnsavedChoice = { HocalDialog.confirmUnsavedChanges(pnlRoot.scene?.window) }

    /** Shows the text of an error to the user and returns when it is acknowledged. */
    internal var showError: (message: String) -> Unit = { message -> HocalDialog.error(pnlRoot.scene?.window, message) }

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
        statusBar.projectProperty().bind(project)
        // The tree owns the selection while the user works with it; the view model keeps the one selection of the
        // window, which the gallery shows and the status bar counts.
        tree.selectedFolderProperty().bindBidirectional(viewModel.selectedFolder)
        gallery.folderProperty().bind(viewModel.selectedFolder)
        statusBar.selectedFolderProperty().bind(viewModel.selectedFolder)
    }

    @FXML
    private fun onNew() {
        newProject()
    }

    @FXML
    private fun onOpen() {
        open()
    }

    @FXML
    private fun onSave() {
        save()
    }

    @FXML
    private fun onSaveAs() {
        saveAs()
    }

    /**
     * Tells whether the open project may be discarded now, which "New", "Open" and closing the window ask before they
     * do it. Without unsaved changes it may, without a question. Otherwise the user is asked: "Yes" saves first and
     * allows it only if the project was written, "No" allows it, "Cancel" does not.
     */
    internal fun confirmDiscard(): Boolean {
        if (!ProjectManager.hasUnsavedChanges) return true
        return when (confirmUnsavedChanges()) {
            UnsavedChoice.SAVE -> save()
            UnsavedChoice.DISCARD -> true
            UnsavedChoice.CANCEL -> false
        }
    }

    /**
     * Starts a new project through the [ProjectManager]: tree, gallery and counts follow the empty project, and the
     * project root is selected. Unsaved changes are asked about first, see [confirmDiscard]; the user can cancel.
     */
    internal fun newProject() {
        if (!confirmDiscard()) return
        ProjectManager.reset()
        viewModel.selectedFolder.set(ProjectManager.projectProperty)
    }

    /**
     * Opens a project file: the user chooses it, is asked for the password if the file needs one, and the file replaces
     * the open project. Cancelling either question leaves the project as it is; a file that cannot be read shows an
     * error and leaves it as it is as well. The project root is selected afterwards. Unsaved changes are asked about
     * first, see [confirmDiscard]; the user can cancel.
     */
    internal fun open() {
        if (!confirmDiscard()) return
        val file = chooseOpenFile() ?: return
        try {
            val password = if (ProjectManager.requiresPassword(file)) askPassword(file) ?: return else null
            ProjectManager.load(file, password)
            viewModel.selectedFolder.set(ProjectManager.projectProperty)
        } catch (e: IOException) {
            showError(errorText("window.main.error.open", file, reason(e, saving = false)))
        }
    }

    /**
     * Saves the project into the file it is held in, encrypted again if that file is; a project without a file is
     * saved like "Save As".
     *
     * @return whether the project was written; `false` if the user cancelled or the writing failed
     */
    internal fun save(): Boolean {
        val file = ProjectManager.projectFile ?: return saveAs()
        return try {
            ProjectManager.save()
            true
        } catch (e: IOException) {
            showError(errorText("window.main.error.save", file, reason(e, saving = true)))
            false
        }
    }

    /**
     * Saves the project into a file the user chooses, after asking whether it is protected by a password. Cancelling
     * either question saves nothing; a project that cannot be written shows an error and keeps the file it was held in.
     * A project without a name gets the default name first, because a project file needs one.
     *
     * @return whether the project was written; `false` if the user cancelled or the writing failed
     */
    internal fun saveAs(): Boolean {
        val file = chooseSaveFile(ProjectManager.projectFile) ?: return false
        val password = when (val choice = choosePassword()) {
            is PasswordChoice.Cancelled -> return false
            is PasswordChoice.Unprotected -> null
            is PasswordChoice.Protected -> choice.password
        }
        // A new project has no name until a later feature lets the user choose it.
        val info = ProjectManager.projectProperty.info
        if (info != null && info.name.isNullOrBlank()) {
            info.name = bundle.getString("window.main.project.untitled")
        }
        return try {
            ProjectManager.save(file, password)
            true
        } catch (e: IOException) {
            showError(errorText("window.main.error.save", file, reason(e, saving = true)))
            false
        }
    }

    private fun fileName(file: Path): String = file.fileName?.toString() ?: file.toString()

    private fun errorText(key: String, file: Path, reason: String): String =
        MessageFormat.format(bundle.getString(key), fileName(file), reason)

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
