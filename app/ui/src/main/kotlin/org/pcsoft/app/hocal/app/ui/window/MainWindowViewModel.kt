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

import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.BooleanProperty
import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.ProjectTemplateStore
import org.pcsoft.app.hocal.app.util.baseName
import org.pcsoft.app.hocal.app.util.recentFolders as foldersToOffer
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.FolderConflict
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import org.pcsoft.app.hocal.fx.model.MediaConflict
import org.pcsoft.app.hocal.fx.model.ProjectClipboard
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Path
import java.util.ResourceBundle

/**
 * View model of the main window.
 *
 * The enabled state of the entries that depend on a running operation are bindings over the state properties of the
 * [ProjectManager], see [changingRunning] and [replaceBlocked].
 *
 * Holds what the controls of the main window are bound to: the window title, the selected container, the selected
 * media and the recent files and folders of the backstage, and offers what the buttons that work do. The project itself belongs to the
 * [ProjectManager]; this view model reaches it directly. The ribbon, the caption bar and the backstage themselves, with their texts and
 * enabled states, are defined in `MainWindowView.fxml`.
 *
 * The entries of the context menu of the folders act on [selectedFolder]; the view asks for names and before a folder
 * is deleted.
 *
 * "New", "Open", "Save", "Save As" and "Export" are carried out by the view of the window, see [MainWindowView]; the view
 * asks before media are deleted and the view model removes them, see [deleteSelected].
 */
class MainWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /**
     * The selected container, the project root or a folder; the tree writes it, the gallery and the status bar read
     * it. It is empty until the view sets the project root, which is the selection whenever no folder is chosen.
     */
    val selectedFolder: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "selectedFolder")

    /**
     * The selected media of the selected container; the gallery writes it when the user selects tiles, and the
     * selection commands below write it from outside. The view keeps it in step with the gallery.
     */
    val selectedMedia: ListProperty<ProjectMediaModel> =
        SimpleListProperty(this, "selectedMedia", FXCollections.observableArrayList())

    /** `true` while no medium is selected, which disables "Export", "Delete", "Cut" and "Copy". */
    val selectionEmpty: ReadOnlyBooleanProperty = selectedMedia.emptyProperty()

    /**
     * The file of the project; the view binds it to the file state of the [ProjectManager], the title follows it.
     */
    val projectFile: ObjectProperty<Path?> = SimpleObjectProperty(this, "projectFile")

    /**
     * The name of the project: the name of its file without the extension, `null` as long as the project has no file.
     * The project has no name of its own.
     */
    val projectName: ObservableValue<String?> = projectFile.map { it?.baseName() }

    /** Whether the project has unsaved changes; the state of the [ProjectManager], shown by an asterisk in the title and the tree. */
    val modified: ReadOnlyBooleanProperty = ProjectManager.hasUnsavedChangesProperty

    /** `true` while a save runs; the state of the [ProjectManager], shown in the status bar. */
    val saving: ReadOnlyBooleanProperty = ProjectManager.savingProperty

    /** `true` while an import runs; the state of the [ProjectManager], shown in the status bar. */
    val importing: ReadOnlyBooleanProperty = ProjectManager.importingProperty

    /** `true` while an export runs; the state of the [ProjectManager], shown in the status bar. */
    val exporting: ReadOnlyBooleanProperty = ProjectManager.exportingProperty

    /** `true` while a project file is loaded; the state of the [ProjectManager], which the pop-up of the view shows. */
    val loading: ReadOnlyBooleanProperty = ProjectManager.loadingProperty

    /** `true` while folders or media are moved; the state of the [ProjectManager], which the pop-up of the view shows. */
    val moving: ReadOnlyBooleanProperty = ProjectManager.movingProperty

    /** The unfinished background tasks; the status bar lists those below the high priority. */
    val tasks: ObservableList<TaskInfo> = AsyncTasks.tasks

    /**
     * `true` while a CHANGING operation (save, import, load, move) runs, which disables what changes the project at once,
     * such as "New folder" and "Rename"; one binding for all of them, derived from the states of the [ProjectManager].
     */
    val changingRunning: BooleanBinding = Bindings.or(Bindings.or(saving, importing), Bindings.or(loading, moving))

    /**
     * `true` while any operation of the [ProjectManager] runs, of which there is only one at a time. It disables every
     * entry that starts another one, such as "Save", "Import" and every moving.
     */
    val operationRunning: BooleanBinding = Bindings.or(changingRunning, exporting)

    /**
     * `true` while an entry that replaces the project or removes media from it must not be used: any operation runs, an
     * export included, which reads the media the entry would take away; it disables "New", "Open" and "Delete".
     */
    val replaceBlocked: BooleanBinding = operationRunning

    /** `true` while an edit of an image waits or runs. */
    val editsPending: BooleanBinding =
        Bindings.createBooleanBinding({ tasks.any { it.priority == TaskPriority.LOW } }, tasks)

    /** `true` while an operation runs or an edit is open, which the closing of the window has to ask about. */
    val occupied: BooleanBinding = Bindings.createBooleanBinding(
        { ProjectManager.isBusy || tasks.any { it.priority == TaskPriority.LOW } },
        ProjectManager.busy,
        tasks,
    )

    /** The kind of the running task that must block the window, see `TaskKinds`; `null` while none does. */
    val blockingKind: ObjectBinding<String?> =
        Bindings.createObjectBinding({ tasks.firstOrNull { it.blocking }?.kind }, tasks)

    /** Drops the open edits of images. */
    fun discardEdits() = AsyncTasks.discard { it.priority == TaskPriority.LOW }

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) {
        AsyncTasks.cancel(id)
    }

    /** `true` while "Save" must not be used: without unsaved changes or while an operation runs. */
    val saveDisabled: BooleanBinding = Bindings.or(modified.not(), operationRunning)

    /** `true` while "Export" must not be used: without a selected medium or while an operation runs. */
    val exportDisabled: BooleanBinding = Bindings.or(selectionEmpty, operationRunning)

    /** `true` while "Delete" must not be used: without a selected medium or while the project must not lose media. */
    val deleteDisabled: BooleanBinding = Bindings.or(selectionEmpty, replaceBlocked)

    /**
     * Whether another application put something onto the clipboard of the system that can be pasted; the view reads it.
     */
    val externalContent: BooleanProperty = SimpleBooleanProperty(this, "externalContent", false)

    /**
     * `true` while "Paste" of the folder tree must not be used: while a changing operation runs, or neither clipboard
     * holds something the selected folder can take.
     */
    val pasteDisabled: BooleanBinding = pasteBlocked { it != null }

    /** `true` while "Paste" of the media must not be used: like [pasteDisabled], but only media can be pasted. */
    val mediaPasteDisabled: BooleanBinding = pasteBlocked { it is ProjectClipboard.Media }

    // The project is a dependency as well: what lies where decides about a cut folder.
    private fun pasteBlocked(accepts: (ProjectClipboard?) -> Boolean): BooleanBinding = Bindings.createBooleanBinding(
        {
            val target = selectedFolder.get()
            val clipboard = ProjectManager.clipboardProperty.get()
            // Only the paste of a copied folder happens at once; every other one starts an operation.
            val pastesFolderCopy =
                !externalContent.get() && clipboard is ProjectClipboard.Folder && !clipboard.isCut
            changingRunning.get() || (exporting.get() && !pastesFolderCopy) || target == null ||
                !(externalContent.get() || accepts(clipboard) && ProjectManager.canPaste(target))
        },
        changingRunning,
        exporting,
        selectedFolder,
        ProjectManager.clipboardProperty,
        ProjectManager.projectProperty,
        externalContent,
    )

    /** `true` while "Rename" of the media must not be used: unless exactly one is selected, and while a change runs. */
    val renameMediaDisabled: BooleanBinding = Bindings.or(changingRunning, Bindings.size(selectedMedia).isNotEqualTo(1))

    /** Renames [medium]. */
    fun renameMedia(medium: ProjectMediaModel, name: String) {
        ProjectManager.renameMedia(medium, name)
    }

    /** Puts the selected media into the clipboard to be moved. */
    fun cutMedia() {
        if (selectedMedia.isNotEmpty()) ProjectManager.cutMedia(selectedMedia.toList())
    }

    /** Puts the selected media into the clipboard to be copied. */
    fun copyMedia() {
        if (selectedMedia.isNotEmpty()) ProjectManager.copyMedia(selectedMedia.toList())
    }

    /** Pastes copies of the copied media into [target] through the manager. */
    fun pasteMedia(
        target: ProjectContainerModel,
        conflict: MediaConflict?,
        onResult: (Result<List<ProjectMediaModel>>) -> Unit,
    ) {
        ProjectManager.pasteMedia(target, conflict, onResult)
    }

    /** Creates a folder of the given name below the selected container and selects it. */
    fun createFolder(name: String) {
        val parent = selectedFolder.get() ?: return
        selectedFolder.set(ProjectManager.createFolder(parent, name))
    }

    /** Renames [folder]. */
    fun renameFolder(folder: ProjectFolderModel, name: String) {
        ProjectManager.renameFolder(folder, name)
    }

    /** Puts the selected folder into the clipboard to be moved. */
    fun cutFolder() {
        (selectedFolder.get() as? ProjectFolderModel)?.let(ProjectManager::cutFolder)
    }

    /** Puts the selected folder into the clipboard to be copied. */
    fun copyFolder() {
        (selectedFolder.get() as? ProjectFolderModel)?.let(ProjectManager::copyFolder)
    }

    /** Pastes the folder of the clipboard into the selected container and selects it. */
    fun pasteFolder() {
        val target = selectedFolder.get() ?: return
        selectedFolder.set(ProjectManager.pasteFolder(target))
    }

    /**
     * Moves [folder] into [target] through the manager and selects the folder it ended up in. The user was asked about a
     * conflict before, which is [conflict].
     */
    fun moveFolder(
        folder: ProjectFolderModel,
        target: ProjectContainerModel,
        conflict: FolderConflict?,
        onResult: (Result<ProjectFolderModel>) -> Unit,
    ) {
        ProjectManager.moveFolder(folder, target, conflict) { result ->
            result.onSuccess { selectedFolder.set(it) }
            onResult(result)
        }
    }

    /** Moves [media] into [target] through the manager; the shown folder stays selected. */
    fun moveMedia(
        media: List<ProjectMediaModel>,
        target: ProjectContainerModel,
        conflict: MediaConflict?,
        onResult: (Result<List<ProjectMediaModel>>) -> Unit,
    ) {
        ProjectManager.moveMedia(media, target, conflict, onResult)
    }

    /** Deletes [folder] with everything in it and selects the container it lay in. The user was asked before. */
    fun deleteFolder(folder: ProjectFolderModel) {
        val parent = ProjectManager.parentOf(folder) ?: return
        ProjectManager.deleteFolder(folder)
        selectedFolder.set(parent)
    }

    /** What lies in [container], everything below it included. */
    fun folderStatistics(container: ProjectContainerModel): FolderStatistics = ProjectManager.folderStatistics(container)

    private var templateStore = ProjectTemplateStore()

    private val templateList = FXCollections.observableArrayList<ProjectTemplate>()

    /** The project templates the page "New" offers; read only. */
    val templates: ObservableList<ProjectTemplate> = FXCollections.unmodifiableObservableList(templateList)

    /** The language code the texts of the templates are chosen by. */
    var templateLanguage: String = "en"
        private set

    /**
     * Takes the templates from [store] from now on and reads them; set by the window.
     *
     * @param store where the templates are read from
     * @param language the language code of the user interface
     * @param read what [store] holds, if it was read before
     */
    fun readTemplatesFrom(
        store: ProjectTemplateStore,
        language: String,
        read: List<ProjectTemplate> = store.load(),
    ) {
        templateStore = store
        templateLanguage = language
        templateList.setAll(read)
    }

    /** Reads the templates again, for instance when the "File" page is opened. */
    fun refreshTemplates() {
        templateList.setAll(templateStore.load())
    }

    /** The opened and saved project files, newest first; the view keeps it in step with the settings. */
    val openRecent: ObservableList<Path> = FXCollections.observableArrayList()

    /** The saved project files, newest first; the view keeps it in step with the settings. */
    val recentlySaved: ObservableList<Path> = FXCollections.observableArrayList()

    private val folders = FXCollections.observableArrayList<Path>()

    /** The folders the page "Save" offers, derived from [recentlySaved] and [openRecent]; read only. */
    val recentFolders: ObservableList<Path> = FXCollections.unmodifiableObservableList(folders)

    init {
        val listener = InvalidationListener { refreshRecentFolders() }
        openRecent.addListener(listener)
        recentlySaved.addListener(listener)
    }

    /** Looks again which of the recent folders exist, for instance when the "File" page is opened. */
    fun refreshRecentFolders() {
        folders.setAll(foldersToOffer(recentlySaved, openRecent))
    }

    /**
     * What the window does when the user chooses "Exit"; set by the window, which owns the stage: it asks to close,
     * like the close button does. It does nothing until then.
     */
    var onExit: () -> Unit = {}

    /**
     * The localized window title; a binding on the message bundle (bundle key `window.main.title`) and on the project.
     * Without a file of the project it is the product name only; with a file it is the name of the project (the name
     * of the file without its extension) in front of it. Unsaved changes are shown by an asterisk behind the name of the
     * project, or behind the product name if there is none. It is built on first use, because the bundle is injected
     * after the view model was created.
     */
    val title: StringBinding by lazy {
        Bindings.createStringBinding(
            {
                val product = resources.getString("window.main.title")
                val name = projectName.value
                val star = if (modified.get()) "*" else ""
                if (name == null) product + star else "$name$star - $product"
            },
            projectName,
            modified,
        )
    }

    /** Selects every medium of the selected container; selects nothing without a container. */
    fun selectAll() {
        selectedMedia.setAll(containerMedia())
    }

    /** Clears the selection of media. */
    fun selectNone() {
        selectedMedia.clear()
    }

    private fun containerMedia(): List<ProjectMediaModel> = selectedFolder.get()?.mediaModels?.toList() ?: emptyList()

    /**
     * Removes the selected media from the project through the [ProjectManager], which also frees their content and marks
     * the project as modified. The user was asked before; the selection follows the project and is empty afterwards. Has to be
     * called on the FX thread.
     *
     * @return how many media were removed
     */
    fun deleteSelected(): Int = ProjectManager.delete(selectedMedia.toList())

    /** Asks the window to close, through the handler the window registered; the window may ask about unsaved changes. */
    fun exit() {
        onExit()
    }
}
