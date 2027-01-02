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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.util.baseName
import org.pcsoft.app.hocal.app.util.recentFolders as foldersToOffer
import org.pcsoft.app.hocal.async.TaskInfo
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ExportFailure
import org.pcsoft.app.hocal.fx.model.ExportItem
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import org.pcsoft.app.hocal.fx.model.ProjectClipboard
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.ReplacedContent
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
 * media and the recent files and folders of the backstage. It reads the project of the [ProjectManager] for that; every
 * action that changes the project, writes files or starts a background task is carried out by its
 * [MainWindowController], to which this view model hands on what is selected. The ribbon, the caption bar and the
 * backstage themselves, with their texts and enabled states, are defined in `MainWindowView.fxml`.
 *
 * The entries of the context menu of the folders act on [selectedFolder]; the view asks for names and before something
 * is deleted.
 */
class MainWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private val controller = MainWindowController()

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
        Bindings.createBooleanBinding({ tasks.any { it.priority == TaskPriority.MEDIUM } }, tasks)

    /** `true` while an operation runs or an edit is open, which the closing of the window has to ask about. */
    val occupied: BooleanBinding = Bindings.createBooleanBinding(
        { ProjectManager.isBusy || tasks.any { it.priority == TaskPriority.MEDIUM } },
        ProjectManager.busy,
        tasks,
    )

    /** The kind of the running task that must block the window, see `TaskKinds`; `null` while none does. */
    val blockingKind: ObjectBinding<String?> =
        Bindings.createObjectBinding({ tasks.firstOrNull { it.blocking }?.kind }, tasks)

    /** Drops the open edits of images. */
    fun discardEdits() = controller.discardEdits()

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) = controller.cancelTask(id)

    /** Aborts the running operation of the project, for the closing of the application. */
    fun abort() = controller.abort()

    /** Whether an operation of the project runs. */
    val busy: Boolean get() = ProjectManager.isBusy

    /** How many edits of images failed since the application started. */
    val failedEdits: Int get() = ImageEditorWindowController.failedEdits + VideoEditorWindowController.failedEdits

    /** Whether there is an FFmpeg for the video functions; shown in the status bar. */
    val videoAvailable: BooleanProperty = SimpleBooleanProperty(this, "videoAvailable", true)

    /** Whether the filters of the image editor compute on the GPU; shown in the status bar. */
    val gpuAvailable: ReadOnlyBooleanProperty get() = FilterRuntime.shared.gpuAvailableProperty

    /** Whether there is an FFmpeg that videos can be played with. */
    val videoPlayable: Boolean get() = ProjectManager.videoTools != null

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

    //region Files of the application, used by the window

    internal fun useFiles(statusFile: Path, settingsFile: Path, templatesDirectory: Path, dragDirectory: Path) {
        controller.useFiles(statusFile, settingsFile, templatesDirectory, dragDirectory)
    }

    internal fun loadSettings(): Settings = controller.loadSettings()

    internal fun loadStatus(): MainWindowStatus = controller.loadStatus()

    internal fun loadTemplates(): List<ProjectTemplate> = controller.loadTemplates()

    /** Takes over what was read before the window is shown: the [settings] and the templates in [language]. */
    internal fun restore(settings: Settings, language: String, read: List<ProjectTemplate>) {
        controller.applySettings(settings)
        templateLanguage = language
        templateList.setAll(read)
    }

    internal fun deleteLeftovers() = controller.deleteLeftovers()

    internal fun close(status: MainWindowStatus) = controller.close(status)

    //endregion

    //region Project

    /** Whether the project has unsaved changes. */
    val hasUnsavedChanges: Boolean get() = ProjectManager.hasUnsavedChanges

    /** The file the project is held in, `null` without one. */
    val heldFile: Path? get() = ProjectManager.projectFile

    /** Starts a new project of [template] and selects its root. */
    fun newProject(template: ProjectTemplate) {
        controller.newProject(template, templateLanguage)
        selectedFolder.set(ProjectManager.projectProperty)
    }

    /** Whether [file] needs a password. */
    fun requiresPassword(file: Path): Boolean = controller.requiresPassword(file)

    /** Loads [file] in the background and selects the root of the loaded project. */
    fun load(file: Path, password: CharArray?, onResult: (Result<Unit>) -> Unit) {
        controller.load(file, password) { result ->
            result.onSuccess { selectedFolder.set(ProjectManager.projectProperty) }
            onResult(result)
        }
    }

    /** Saves the project into the file it is held in. */
    fun save(onResult: (Result<Unit>) -> Unit) = controller.save(onResult)

    /** Saves the project into [file], protected by [password] if given. */
    fun saveAs(file: Path, password: CharArray?, onResult: (Result<Unit>) -> Unit) =
        controller.saveAs(file, password, onResult)

    //endregion

    //region Import and export

    /** Imports [files] into the selected container, without one into the project root. */
    internal fun importFiles(files: List<Path>, prompts: MainWindowPrompts) {
        controller.importFiles(selectedFolder.get() ?: ProjectManager.projectProperty, files, prompts)
    }

    /** Imports the files dropped from outside into [target]. */
    internal fun importDropped(target: ProjectContainerModel, files: List<Path>, prompts: MainWindowPrompts) {
        controller.importDropped(target, files, prompts)
    }

    /** The file name an export of [medium] proposes. */
    fun exportFileName(medium: ProjectMediaModel): String = MediaExport.fileName(medium)

    /** What an export of [medium] into the file [target] writes. */
    fun exportIntoFile(medium: ProjectMediaModel, target: Path): List<ExportItem> =
        controller.exportIntoFile(medium, target)

    /** What an export of [media] into [folder] writes, `null` if the user cancelled. */
    internal fun exportIntoFolder(
        media: List<ProjectMediaModel>,
        folder: Path,
        onCollision: (List<String>) -> ExportCollision,
    ): List<ExportItem>? = controller.exportIntoFolder(media, folder, onCollision)

    /** Writes [items] in the background; [onResult] gets the media that could not be written. */
    fun export(items: List<ExportItem>, onResult: (List<ExportFailure>) -> Unit) = controller.export(items, onResult)

    //endregion

    //region Media and folders

    /** The names of the other media beside [medium] in the selected container, `null` without one. */
    fun otherMediaNames(medium: ProjectMediaModel): List<String>? =
        selectedFolder.get()?.mediaModels?.filter { it !== medium }?.map { it.name.orEmpty() }

    /** Renames [medium]. */
    fun renameMedia(medium: ProjectMediaModel, name: String) = controller.renameMedia(medium, name)

    /** The names of the folders beside [folder], `null` if it is no part of the project. */
    fun siblingNames(folder: ProjectFolderModel): List<String>? =
        ProjectManager.parentOf(folder)?.folderModels?.filter { it !== folder }?.map { it.name.orEmpty() }

    /** Puts the selected media into the clipboard to be moved. */
    fun cutMedia() {
        if (selectedMedia.isEmpty()) return
        controller.cutMedia(selectedMedia.toList())
        readSystemClipboard()
    }

    /** Puts the selected media into the clipboard to be copied. */
    internal fun copyMedia(prompts: MainWindowPrompts) {
        if (selectedMedia.isEmpty()) return
        controller.copyMedia(selectedMedia.toList(), prompts)
        readSystemClipboard()
    }

    /** "Paste" of the media into the shown folder. */
    internal fun paste(prompts: MainWindowPrompts) {
        val target = selectedFolder.get() ?: return
        controller.paste(target, pictureName(), prompts)
    }

    /** "Paste" of the folder tree into the selected node; a pasted folder is selected. */
    internal fun pasteIntoSelected(prompts: MainWindowPrompts) {
        val target = selectedFolder.get() ?: return
        controller.pasteIntoFolder(target, pictureName(), prompts) { selectedFolder.set(it) }
    }

    // The name a pasted picture without a file gets.
    private fun pictureName(): String = resources.getString("window.main.paste.imageName")

    /** Creates a folder of the given name below the selected container and selects it. */
    fun createFolder(name: String) {
        val parent = selectedFolder.get() ?: return
        selectedFolder.set(controller.createFolder(parent, name))
    }

    /** Renames [folder]. */
    fun renameFolder(folder: ProjectFolderModel, name: String) = controller.renameFolder(folder, name)

    /** Puts the selected folder into the clipboard to be moved. */
    fun cutFolder() {
        val folder = selectedFolder.get() as? ProjectFolderModel ?: return
        controller.cutFolder(folder)
        readSystemClipboard()
    }

    /** Puts the selected folder into the clipboard to be copied. */
    internal fun copyFolder(prompts: MainWindowPrompts) {
        val folder = selectedFolder.get() as? ProjectFolderModel ?: return
        controller.copyFolder(folder, prompts)
        readSystemClipboard()
    }

    /** Deletes [folder] with everything in it and selects the container it lay in. The user was asked before. */
    fun deleteFolder(folder: ProjectFolderModel) {
        controller.deleteFolder(folder)?.let { selectedFolder.set(it) }
    }

    /** What lies in [container], everything below it included. */
    fun folderStatistics(container: ProjectContainerModel): FolderStatistics = ProjectManager.folderStatistics(container)

    /** What replacing the namesake of [folder] in [target] would remove. */
    fun replacedContent(folder: ProjectFolderModel, target: ProjectContainerModel): ReplacedContent =
        ProjectManager.replacedContent(folder, target)

    /** The media whose names clash if [folder] is merged into [into]. */
    fun mergeDuplicates(folder: ProjectFolderModel, into: ProjectFolderModel): List<ProjectMediaModel> =
        ProjectManager.mergeDuplicates(folder, into)

    //endregion

    //region Moving, clipboard of the system and dragging out

    /** Moves the selected media into [target]. */
    internal fun moveSelected(target: ProjectContainerModel, prompts: MainWindowPrompts) {
        controller.moveMedia(selectedMedia.toList(), target, prompts)
    }

    /** Moves [folder] into [target] and selects the folder it ended up in. */
    internal fun moveFolder(folder: ProjectFolderModel, target: ProjectContainerModel, prompts: MainWindowPrompts) {
        controller.moveFolder(folder, target, prompts) { selectedFolder.set(it) }
    }

    /** Reads whether the clipboard of the system holds something from outside, which "Paste" follows. */
    fun readSystemClipboard() {
        externalContent.set(controller.hasExternalContent())
    }

    /** Starts to drag [folder], or else [media], out of the window; returns the files of the drag, still empty. */
    fun dragOut(folder: ProjectFolderModel?, media: List<ProjectMediaModel>): List<Path> =
        controller.dragOut(folder, media)

    /** The drag was dropped inside the window. */
    fun droppedInside() = controller.droppedInside()

    /** The drag leaves the window; the content of the files is written now. */
    fun dragLeft() = controller.dragLeft()

    /** The drag has ended. */
    fun dragDone() = controller.dragDone()

    //endregion

    private val templateList = FXCollections.observableArrayList<ProjectTemplate>()

    /** The project templates the page "New" offers; read only. */
    val templates: ObservableList<ProjectTemplate> = FXCollections.unmodifiableObservableList(templateList)

    /** The language code the texts of the templates are chosen by. */
    var templateLanguage: String = "en"
        private set

    /** Reads the templates again, for instance when the "File" page is opened. */
    fun refreshTemplates() {
        templateList.setAll(controller.readTemplates())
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
     * Removes the selected media from the project, which also frees their content and marks the project as modified. The
     * user was asked before; the selection follows the project and is empty afterwards. Has to be called on the FX thread.
     *
     * @return how many media were removed
     */
    fun deleteSelected(): Int = controller.delete(selectedMedia.toList())

    /** Asks the window to close, through the handler the window registered; the window may ask about unsaved changes. */
    fun exit() {
        onExit()
    }
}
