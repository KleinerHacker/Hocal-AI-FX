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
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.MainWindowStatus
import org.pcsoft.app.hocal.app.data.ProjectTemplate
import org.pcsoft.app.hocal.app.data.ProjectTemplateStore
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.app.util.MediaFiles
import org.pcsoft.app.hocal.app.util.ImageFormat
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ExportFailure
import org.pcsoft.app.hocal.fx.model.ExportItem
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ProjectClipboard
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/**
 * Controller of the main window: everything the window does with the project, the files and the clipboards. It changes
 * the project through the [ProjectManager], starts the background actions, and keeps the recent files of [AppSettings].
 * It shows nothing: what it has to ask or tell the user goes through [MainWindowPrompts]. The view model owns it; view
 * and window reach it through the view model only.
 *
 * Has to be used on the FX thread.
 */
internal class MainWindowController {

    private var statusStore = StatusStore(AppHome.statusFile)

    private var settingsFile = AppHome.settingsFile

    private var templateStore = ProjectTemplateStore()

    // The temporary files of what is dragged or copied out.
    private var dragExport = DragExport()

    private val systemClipboard = SystemClipboard()

    // What is dragged out of the window, `null` while nothing is.
    private var outwardDrag: OutwardDrag? = null

    // The files to fill once the drag leaves the window.
    private class OutwardDrag(val drag: DragExport.Drag) {
        var droppedInside = false
    }

    //region Files of the application

    /**
     * Sets where the files of the application are; without it those of [AppHome] are used.
     *
     * @param dragDirectory where the temporary files of what is dragged or copied out are written
     */
    fun useFiles(statusFile: Path, settingsFile: Path, templatesDirectory: Path, dragDirectory: Path) {
        statusStore = StatusStore(statusFile)
        this.settingsFile = settingsFile
        templateStore = ProjectTemplateStore(templatesDirectory)
        dragExport = DragExport(dragDirectory)
    }

    /** The stored settings. */
    fun loadSettings(): Settings = SettingsStore(settingsFile).load()

    /** The stored state of the main window. */
    fun loadStatus(): MainWindowStatus = statusStore.load()

    /** The project templates, after the directory of those of the user was created. */
    fun loadTemplates(): List<ProjectTemplate> {
        templateStore.createDirectory()
        return templateStore.load()
    }

    /** The project templates as the files hold them now. */
    fun readTemplates(): List<ProjectTemplate> = templateStore.load()

    /** Makes [settings] those of the application; a change of them is written into the settings file. */
    fun applySettings(settings: Settings) {
        AppSettings.load(settingsFile, settings)
    }

    /** Removes the temporary files of runs that ended without doing so, when nothing else has to be done. */
    fun deleteLeftovers() {
        val export = dragExport
        AsyncTasks.submit(
            asyncTask(TaskKinds.CLEANUP, TaskPriority.VERY_LOW, cancellable = false, visible = false) {
                asyncStep { export.deleteLeftovers() }
            },
        )
    }

    /** Ends the window: stores [status], takes the files of this run off the clipboard and removes them. */
    fun close(status: MainWindowStatus) {
        statusStore.save(status)
        systemClipboard.release()
        dragExport.close()
    }

    //endregion

    //region Project

    /** Replaces the project by a new one with the folders of [template] in [language]. */
    fun newProject(template: ProjectTemplate, language: String) {
        ProjectManager.reset(template.folderStructure(language))
    }

    /**
     * Whether [file] needs a password. A recent file that does not exist any more is forgotten.
     *
     * @throws IOException if the file cannot be read
     */
    fun requiresPassword(file: Path): Boolean = try {
        ProjectManager.requiresPassword(file)
    } catch (e: IOException) {
        forgetIfMissing(file)
        throw e
    }

    /** Loads [file] in the background; a loaded file is remembered, a missing one is forgotten. */
    fun load(file: Path, password: CharArray?, onResult: (Result<Unit>) -> Unit) {
        ProjectManager.load(file, password) { result ->
            result.onSuccess { AppSettings.recordOpened(file) }.onFailure { forgetIfMissing(file) }
            onResult(result)
        }
    }

    /** Saves the project into the file it is held in, in the background; a saved file is remembered. */
    fun save(onResult: (Result<Unit>) -> Unit) {
        val file = checkNotNull(ProjectManager.projectFile) { "The project has no file" }
        ProjectManager.save { result ->
            result.onSuccess { AppSettings.recordSaved(file) }
            onResult(result)
        }
    }

    /** Saves the project into [file], protected by [password] if given, in the background; a saved file is remembered. */
    fun saveAs(file: Path, password: CharArray?, onResult: (Result<Unit>) -> Unit) {
        ProjectManager.save(file, password) { result ->
            result.onSuccess { AppSettings.recordSaved(file) }
            onResult(result)
        }
    }

    // A recent file that does not exist any more is not offered again.
    private fun forgetIfMissing(file: Path) {
        if (Files.notExists(file)) AppSettings.removeRecent(file)
    }

    //endregion

    //region Import and export

    /**
     * Imports [files] into [target] in the background. [rejected] are files that were not taken before; they are
     * reported together with those the import could not take. [ended] runs before the report.
     */
    fun importFiles(
        target: ProjectContainerModel,
        files: List<Path>,
        prompts: MainWindowPrompts,
        rejected: List<ImportFailure> = emptyList(),
        ended: () -> Unit = {},
    ) {
        ProjectManager.import(target, files) { result ->
            ended()
            prompts.importEnded(result.getOrThrow().failed + rejected)
        }
    }

    /** Imports the files dropped from outside into [target]; what is no supported medium is reported as rejected. */
    fun importDropped(target: ProjectContainerModel, files: List<Path>, prompts: MainWindowPrompts) {
        val (supported, rejected) = MediaFiles.split(files)
        importFiles(target, supported, prompts, rejected)
    }

    /** What an export of [medium] into the file [target] writes. */
    fun exportIntoFile(medium: ProjectMediaModel, target: Path): List<ExportItem> = MediaExport.toFile(medium, target)

    /**
     * What an export of [media] into [folder] writes, `null` if the user cancelled.
     *
     * @param onCollision asks what happens with the files that exist already, given by their names
     */
    fun exportIntoFolder(
        media: List<ProjectMediaModel>,
        folder: Path,
        onCollision: (List<String>) -> ExportCollision,
    ): List<ExportItem>? = MediaExport.toFolder(media, folder, onCollision)

    /** Writes [items] in the background; [onResult] gets the media that could not be written. */
    fun export(items: List<ExportItem>, onResult: (List<ExportFailure>) -> Unit) {
        ProjectManager.export(items) { onResult(it.getOrThrow()) }
    }

    //endregion

    //region Media and folders

    /** Renames [medium]. */
    fun renameMedia(medium: ProjectMediaModel, name: String) {
        ProjectManager.renameMedia(medium, name)
    }

    /** Removes [media] from the project; returns how many were removed. */
    fun delete(media: List<ProjectMediaModel>): Int = ProjectManager.delete(media)

    /** Puts [media] into the clipboard to be moved. */
    fun cutMedia(media: List<ProjectMediaModel>) {
        if (media.isEmpty()) return
        ProjectManager.cutMedia(media)
        systemClipboard.putOwn(null)
    }

    /** Puts [media] into the clipboard to be copied, and as files onto the clipboard of the system. */
    fun copyMedia(media: List<ProjectMediaModel>, prompts: MainWindowPrompts) {
        if (media.isEmpty()) return
        ProjectManager.copyMedia(media)
        copyOut(prompts) { dragExport.prepare(media) }
    }

    /** Creates a folder [name] below [parent]. */
    fun createFolder(parent: ProjectContainerModel, name: String): ProjectFolderModel =
        ProjectManager.createFolder(parent, name)

    /** Renames [folder]. */
    fun renameFolder(folder: ProjectFolderModel, name: String) {
        ProjectManager.renameFolder(folder, name)
    }

    /** Puts [folder] into the clipboard to be moved. */
    fun cutFolder(folder: ProjectFolderModel) {
        ProjectManager.cutFolder(folder)
        systemClipboard.putOwn(null)
    }

    /** Puts [folder] into the clipboard to be copied, and as a directory onto the clipboard of the system. */
    fun copyFolder(folder: ProjectFolderModel, prompts: MainWindowPrompts) {
        ProjectManager.copyFolder(folder)
        copyOut(prompts) { dragExport.prepare(folder) }
    }

    /** Deletes [folder] with everything in it; returns the container it lay in, `null` if it is no part of the project. */
    fun deleteFolder(folder: ProjectFolderModel): ProjectContainerModel? {
        val parent = ProjectManager.parentOf(folder) ?: return null
        ProjectManager.deleteFolder(folder)
        return parent
    }

    //endregion

    //region Moving and pasting

    /** Moves [media] into [target]; names that are taken there are asked about first. */
    fun moveMedia(media: List<ProjectMediaModel>, target: ProjectContainerModel, prompts: MainWindowPrompts) {
        if (!ProjectManager.canMoveMedia(media, target)) return
        val duplicates = ProjectManager.mediaDuplicates(media, target)
        val conflict = if (duplicates.isEmpty()) null else prompts.mediaConflict(duplicates, target) ?: return
        ProjectManager.moveMedia(media, target, conflict) { prompts.moveEnded(it) }
    }

    /**
     * Moves [folder] into [target]; a name that is taken there is asked about first. [onMoved] gets the folder it ended
     * up in.
     */
    fun moveFolder(
        folder: ProjectFolderModel,
        target: ProjectContainerModel,
        prompts: MainWindowPrompts,
        onMoved: (ProjectFolderModel) -> Unit,
    ) {
        if (!ProjectManager.canMove(folder, target)) return
        val namesake = ProjectManager.namesakeOf(folder, target)
        val conflict = if (namesake == null) null else prompts.folderConflict(folder, target, namesake) ?: return
        ProjectManager.moveFolder(folder, target, conflict) { result ->
            result.onSuccess(onMoved)
            prompts.moveEnded(result)
        }
    }

    /**
     * "Paste" of the media: what another application put onto the clipboard of the system is imported into [target],
     * or else the media of the clipboard go there.
     *
     * @param pictureName the name a picture without a file gets
     */
    fun paste(target: ProjectContainerModel, pictureName: String, prompts: MainWindowPrompts) {
        if (!pasteFromOutside(target, pictureName, prompts)) pasteMedia(target, prompts)
    }

    /**
     * "Paste" of the folder tree: like [paste], but the clipboard may hold a folder as well; a cut one is moved, a
     * copied one is copied. [onFolder] gets the folder that was pasted.
     */
    fun pasteIntoFolder(
        target: ProjectContainerModel,
        pictureName: String,
        prompts: MainWindowPrompts,
        onFolder: (ProjectFolderModel) -> Unit,
    ) {
        if (pasteFromOutside(target, pictureName, prompts)) return
        if (ProjectManager.clipboardProperty.get() is ProjectClipboard.Media) return pasteMedia(target, prompts)
        val cut = ProjectManager.cutFolderInClipboard()
        if (cut != null) return moveFolder(cut, target, prompts, onFolder)
        // Copying the content writes files, which can fail; nothing is added to the project then.
        try {
            onFolder(ProjectManager.pasteFolder(target))
        } catch (e: IOException) {
            prompts.pasteEnded(Result.failure<Unit>(e))
        }
    }

    // The media of the clipboard go into [target]: cut ones are moved, copied ones are copied.
    private fun pasteMedia(target: ProjectContainerModel, prompts: MainWindowPrompts) {
        val held = ProjectManager.clipboardProperty.get() as? ProjectClipboard.Media ?: return
        if (!ProjectManager.canPaste(target)) return
        if (held.isCut) return moveMedia(ProjectManager.mediaInClipboard(), target, prompts)
        val duplicates = ProjectManager.pasteDuplicates(target)
        val conflict = if (duplicates.isEmpty()) null else prompts.mediaConflict(duplicates, target) ?: return
        ProjectManager.pasteMedia(target, conflict) { prompts.pasteEnded(it) }
    }

    // Imports the media files or the picture another application put onto the clipboard; false without any.
    private fun pasteFromOutside(target: ProjectContainerModel, pictureName: String, prompts: MainWindowPrompts): Boolean {
        val files = systemClipboard.externalFiles()
        if (files.any(MediaFiles::isSupported)) {
            importDropped(target, files, prompts)
            return true
        }
        val image = systemClipboard.externalImage() ?: return false
        pastePicture(target, image, pictureName, prompts)
        return true
    }

    // A picture without a file is written into one, which is imported and removed again. Its name is numbered if taken.
    private fun pastePicture(target: ProjectContainerModel, image: Image, base: String, prompts: MainWindowPrompts) {
        val taken = target.mediaModels.map { it.name.orEmpty().lowercase() }.toSet()
        val name = generateSequence(1) { it + 1 }
            .map { if (it == 1) base else "$base ($it)" }
            .first { it.lowercase() !in taken }
        val file = try {
            dragExport.emptyDirectory().resolve("$name.png").also { ImageFiles.write(image, it, ImageFormat.PNG) }
        } catch (e: IOException) {
            return prompts.pasteEnded(Result.failure<Unit>(e))
        }
        importFiles(target, listOf(file), prompts, ended = {
            runCatching {
                Files.delete(file)
                Files.delete(file.parent)
            }
        })
    }

    //endregion

    //region Clipboard of the system and dragging out

    /** Whether the clipboard of the system holds something from outside, which "Paste" follows. */
    fun hasExternalContent(): Boolean = systemClipboard.hasExternalContent()

    // Copies are files with their content at once, because nothing tells when they are pasted.
    private fun copyOut(prompts: MainWindowPrompts, prepare: () -> DragExport.Drag) {
        val files = try {
            prepare().also { it.fill(ProjectManager::resolveContent) }
        } catch (e: IOException) {
            prompts.copyOutFailed(e)
            null
        }
        systemClipboard.putOwn(files)
    }

    /** Starts to drag [folder], or else [media], out of the window; returns the files of the drag, still empty. */
    fun dragOut(folder: ProjectFolderModel?, media: List<ProjectMediaModel>): List<Path> {
        val drag = folder?.let { dragExport.prepare(it) } ?: dragExport.prepare(media)
        outwardDrag = OutwardDrag(drag)
        return drag.files
    }

    /** The drag was dropped inside the window. */
    fun droppedInside() {
        outwardDrag?.droppedInside = true
    }

    /** The drag leaves the window; the content of the files is written now. */
    fun dragLeft() {
        outwardDrag?.takeUnless { it.droppedInside }?.drag?.fill(ProjectManager::resolveContent)
    }

    /** The drag has ended; files that were not taken are removed. */
    fun dragDone() {
        val current = outwardDrag ?: return
        outwardDrag = null
        if (!current.drag.filled || current.droppedInside) current.drag.discard()
    }

    //endregion

    //region Background actions

    /** Drops the open edits of images. */
    fun discardEdits() {
        AsyncTasks.discard { it.priority == TaskPriority.LOW }
    }

    /** Cancels the background task [id], if it allows that now. */
    fun cancelTask(id: Long) {
        AsyncTasks.cancel(id)
    }

    /** Aborts the running operation of the project; no other one is possible afterwards. */
    fun abort() {
        ProjectManager.abort()
    }

    //endregion
}
