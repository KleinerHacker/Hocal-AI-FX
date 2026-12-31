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

package org.pcsoft.app.hocal.app.ui

import javafx.beans.value.ObservableValue
import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.image.ImageView
import javafx.stage.DirectoryChooser
import javafx.stage.FileChooser
import javafx.stage.Window
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.dialog.BusyDialog
import org.pcsoft.app.hocal.app.ui.dialog.CloseBusyChoice
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollisionDialog
import org.pcsoft.app.hocal.app.ui.dialog.FolderConflictChoice
import org.pcsoft.app.hocal.app.ui.dialog.FolderNameDialog
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoiceDialog
import org.pcsoft.app.hocal.app.ui.dialog.PasswordPromptDialog
import org.pcsoft.app.hocal.app.ui.dialog.PendingEditsChoice
import org.pcsoft.app.hocal.app.ui.dialog.UnsavedChoice
import org.pcsoft.app.hocal.app.ui.dialog.useIcon
import org.pcsoft.app.hocal.fx.model.MediaConflict
import java.io.File
import java.nio.file.Path
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * Registration of all dialogs of the application. A dialog that a plain `Alert` covers is built here; a dialog with
 * content of its own lives in the package `ui.dialog` and is reached through a factory function of this object. The
 * file choosers of the system are built here as well.
 * Every function blocks until the dialog is closed and has to be called on the FX thread.
 */
object HocalDialog {

    private const val PROJECT_EXTENSION = ".hai"

    private const val OPEN_NOTE_FOLDER = "dialog.openInEditor.folder"

    // The folder of the last chosen project file, where the next chooser starts.
    private var lastDirectory: File? = null

    /**
     * Shows an error alert with the standard OK button and waits until it is closed. The alert shows the icon `error`
     * of the application as its symbol and as the icon of its window.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param message the text of the error
     */
    fun error(owner: Window?, message: String) {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val alert = Alert(Alert.AlertType.ERROR, message, ButtonType.OK)
        alert.title = bundle.getString("dialog.error.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("error", 32))
        alert.useIcon("error")
        if (owner != null) alert.initOwner(owner)
        alert.showAndWait()
    }

    /**
     * Asks what happens with the unsaved changes of the project, with a question alert that offers the standard
     * buttons Yes, No and Cancel and waits until it is closed. It shows the icon `question` of the application as its
     * symbol and as the icon of its window. ESC and the close button of the window answer Cancel.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @return [UnsavedChoice.SAVE] for Yes, [UnsavedChoice.DISCARD] for No, [UnsavedChoice.CANCEL] otherwise
     */
    fun confirmUnsavedChanges(owner: Window?): UnsavedChoice {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val alert = Alert(
            Alert.AlertType.CONFIRMATION,
            bundle.getString("dialog.unsavedChanges.message"),
            ButtonType.YES,
            ButtonType.NO,
            ButtonType.CANCEL,
        )
        alert.title = bundle.getString("dialog.unsavedChanges.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        if (owner != null) alert.initOwner(owner)
        return when (alert.showAndWait().orElse(ButtonType.CANCEL)) {
            ButtonType.YES -> UnsavedChoice.SAVE
            ButtonType.NO -> UnsavedChoice.DISCARD
            else -> UnsavedChoice.CANCEL
        }
    }

    /**
     * Asks what happens when the window is closed while an operation (save, import, export) runs, with a question alert
     * that offers "Wait and exit" (the default), "Exit now" and the standard button Cancel, and waits until it is closed. ESC and
     * the close button of the window answer Cancel. It shows the icon `question` of the application as its symbol and
     * as the icon of its window.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @return the choice of the user
     */
    fun confirmCloseWhileBusy(owner: Window?): CloseBusyChoice {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val wait = ButtonType(bundle.getString("dialog.closeBusy.wait"), ButtonBar.ButtonData.YES)
        val now = ButtonType(bundle.getString("dialog.closeBusy.now"), ButtonBar.ButtonData.NO)
        val alert = Alert(Alert.AlertType.CONFIRMATION, bundle.getString("dialog.closeBusy.message"), wait, now, ButtonType.CANCEL)
        alert.title = bundle.getString("dialog.closeBusy.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        (alert.dialogPane.lookupButton(wait) as Button).isDefaultButton = true
        (alert.dialogPane.lookupButton(now) as Button).isDefaultButton = false
        (alert.dialogPane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton = false
        if (owner != null) alert.initOwner(owner)
        return when (alert.showAndWait().orElse(ButtonType.CANCEL)) {
            wait -> CloseBusyChoice.WAIT
            now -> CloseBusyChoice.EXIT_NOW
            else -> CloseBusyChoice.CANCEL
        }
    }

    /**
     * Asks what happens with the edits of images that are not stored yet when the project is about to be replaced, with a
     * question alert that offers "Wait" (the default), "Discard" and the standard button Cancel, and waits until it is
     * closed. ESC and the close button of the window answer Cancel. It shows the icon `question` of the application as
     * its symbol and as the icon of its window.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @return the choice of the user
     */
    fun confirmPendingEdits(owner: Window?): PendingEditsChoice {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val wait = ButtonType(bundle.getString("dialog.pendingEdits.wait"), ButtonBar.ButtonData.YES)
        val discard = ButtonType(bundle.getString("dialog.pendingEdits.discard"), ButtonBar.ButtonData.NO)
        val message = bundle.getString("dialog.pendingEdits.message")
        val alert = Alert(Alert.AlertType.CONFIRMATION, message, wait, discard, ButtonType.CANCEL)
        alert.title = bundle.getString("dialog.pendingEdits.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        (alert.dialogPane.lookupButton(wait) as Button).isDefaultButton = true
        (alert.dialogPane.lookupButton(discard) as Button).isDefaultButton = false
        (alert.dialogPane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton = false
        if (owner != null) alert.initOwner(owner)
        return when (alert.showAndWait().orElse(ButtonType.CANCEL)) {
            wait -> PendingEditsChoice.WAIT
            discard -> PendingEditsChoice.DISCARD
            else -> PendingEditsChoice.CANCEL
        }
    }

    /**
     * Shows the pop-up [BusyDialog] that blocks [owner] while the application waits, and returns at once; the caller ends it
     * with [BusyDialog.finish]. Has to be called on the FX thread.
     *
     * @param owner the window the pop-up is modal to, `null` for application modal
     * @param messageKey the bundle key of the text of the pop-up
     */
    fun showBusy(owner: Window?, messageKey: String): BusyDialog = BusyDialog(owner, messageKey).also { it.show() }

    /**
     * Asks whether the selected media are deleted, with a question alert that offers Yes and the standard button Cancel
     * and waits until it is closed. Cancel is the default button, so a key press cannot delete by accident; ESC and the close
     * button of the window answer Cancel. It shows the icon `question` of the application as its symbol and as the icon of
     * its window. Deleting is never done without this question.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param count how many media are deleted; the text names a single medium or the number
     * @param openInEditor whether one of them is open in an editor window, which the text then says
     * @return `true` only if the user chose Yes
     */
    fun confirmDeleteMedia(owner: Window?, count: Int, openInEditor: Boolean = false): Boolean {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val message = if (count == 1) {
            bundle.getString("dialog.deleteMedia.message.one")
        } else {
            MessageFormat.format(bundle.getString("dialog.deleteMedia.message.many"), count)
        }
        val noted = withOpenNote(message, openInEditor, openNoteKey(count))
        val alert = Alert(Alert.AlertType.CONFIRMATION, noted, ButtonType.YES, ButtonType.CANCEL)
        alert.title = bundle.getString("dialog.deleteMedia.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        (alert.dialogPane.lookupButton(ButtonType.YES) as Button).isDefaultButton = false
        (alert.dialogPane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton = true
        if (owner != null) alert.initOwner(owner)
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.YES
    }

    /**
     * Asks for the name of a new folder, with the dialog [FolderNameDialog]; the field is empty at first.
     *
     * @param owner the window the dialog is modal to, `null` for application modal
     * @param siblingNames the names of the folders the new one will lie beside, which it must differ from
     * @return the name, `null` if cancelled
     */
    fun newFolderName(owner: Window?, siblingNames: List<String>): String? =
        FolderNameDialog(owner, "dialog.folderName.new.title", "folder-new", "", siblingNames).showAndSelect()

    /**
     * Asks for the new name of a folder, with the dialog [FolderNameDialog]; the field holds the current name.
     *
     * @param owner the window the dialog is modal to, `null` for application modal
     * @param currentName the name of the folder
     * @param siblingNames the names of the other folders beside it, which the new name must differ from
     * @return the name, `null` if cancelled
     */
    fun renameFolderName(owner: Window?, currentName: String, siblingNames: List<String>): String? =
        FolderNameDialog(owner, "dialog.folderName.rename.title", "rename", currentName, siblingNames).showAndSelect()

    /**
     * Asks for the new name of a medium, with the dialog [FolderNameDialog]; the field holds the current name.
     *
     * @param owner the window the dialog is modal to, `null` for application modal
     * @param currentName the name of the medium
     * @param takenNames the names of the other media beside it, which the new name must differ from
     * @return the name, `null` if cancelled
     */
    fun renameMediaName(owner: Window?, currentName: String, takenNames: List<String>): String? = FolderNameDialog(
        owner,
        "dialog.mediaName.rename.title",
        "rename",
        currentName,
        takenNames,
        "dialog.mediaName.duplicate",
    ).showAndSelect()

    /**
     * Asks whether a folder is deleted with everything in it, with a question alert that offers Yes and the standard
     * button Cancel and waits until it is closed. Cancel is the default button; ESC and the close button of the window
     * answer Cancel. It shows the icon `question` as its symbol and as the icon of its window. A folder is never deleted
     * without this question.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param name the name of the folder
     * @param folderCount how many folders lie below it
     * @param mediaCount how many media lie in it and below it
     * @param openInEditor whether one of these media is open in an editor window, which the text then says
     * @return `true` only if the user chose Yes
     */
    fun confirmDeleteFolder(
        owner: Window?,
        name: String,
        folderCount: Int,
        mediaCount: Int,
        openInEditor: Boolean = false,
    ): Boolean {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val message = MessageFormat.format(bundle.getString("dialog.deleteFolder.message"), name, folderCount, mediaCount)
        val noted = withOpenNote(message, openInEditor, OPEN_NOTE_FOLDER)
        val alert = Alert(Alert.AlertType.CONFIRMATION, noted, ButtonType.YES, ButtonType.CANCEL)
        alert.title = bundle.getString("dialog.deleteFolder.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        (alert.dialogPane.lookupButton(ButtonType.YES) as Button).isDefaultButton = false
        (alert.dialogPane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton = true
        if (owner != null) alert.initOwner(owner)
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.YES
    }

    /**
     * Asks what happens with a moved folder whose name the target holds already, with a question alert that offers
     * "Replace", "Merge", "Rename" and the standard button Cancel and waits until it is closed. Cancel is the default
     * button; ESC and the close button of the window answer Cancel.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param name the name of the moved folder
     * @param targetName the name of the folder or project it is moved into
     * @param replaceDisabled while `true`, "Replace" cannot be chosen
     * @return the choice of the user
     */
    fun confirmFolderConflict(
        owner: Window?,
        name: String,
        targetName: String,
        replaceDisabled: ObservableValue<Boolean>,
    ): FolderConflictChoice {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val replace = ButtonType(bundle.getString("dialog.move.replace"), ButtonBar.ButtonData.OTHER)
        val merge = ButtonType(bundle.getString("dialog.move.merge"), ButtonBar.ButtonData.OTHER)
        val rename = ButtonType(bundle.getString("dialog.move.rename"), ButtonBar.ButtonData.OTHER)
        val message = MessageFormat.format(bundle.getString("dialog.moveFolder.message"), name, targetName)
        val alert = conflictAlert(owner, "dialog.moveFolder.title", message, listOf(replace, merge, rename))
        alert.dialogPane.lookupButton(replace).disableProperty().bind(replaceDisabled)
        return when (alert.showAndWait().orElse(ButtonType.CANCEL)) {
            replace -> FolderConflictChoice.REPLACE
            merge -> FolderConflictChoice.MERGE
            rename -> FolderConflictChoice.RENAME
            else -> FolderConflictChoice.CANCEL
        }
    }

    /**
     * Asks once what happens with all moved media whose names the target holds already, with a question alert that
     * offers "Replace", "Rename" and the standard button Cancel and waits until it is closed. Cancel is the default
     * button; ESC and the close button of the window answer Cancel.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param count how many names are used already
     * @param targetName the name of the folder or project the media are moved into
     * @param replaceDisabled while `true`, "Replace" cannot be chosen
     * @return the choice of the user, `null` for Cancel
     */
    fun confirmMediaConflict(
        owner: Window?,
        count: Int,
        targetName: String,
        replaceDisabled: ObservableValue<Boolean>,
    ): MediaConflict? {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val replace = ButtonType(bundle.getString("dialog.move.replace"), ButtonBar.ButtonData.OTHER)
        val rename = ButtonType(bundle.getString("dialog.move.rename"), ButtonBar.ButtonData.OTHER)
        val message = MessageFormat.format(bundle.getString("dialog.moveMedia.message"), targetName, count)
        val alert = conflictAlert(owner, "dialog.moveMedia.title", message, listOf(replace, rename))
        alert.dialogPane.lookupButton(replace).disableProperty().bind(replaceDisabled)
        return when (alert.showAndWait().orElse(ButtonType.CANCEL)) {
            replace -> MediaConflict.REPLACE
            rename -> MediaConflict.RENAME
            else -> null
        }
    }

    /**
     * Asks a second time before a folder of the target is replaced, with a question alert that offers Yes and the
     * standard button Cancel, which is the default.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param name the name of the replaced folder
     * @param folderCount how many folders below it are deleted
     * @param mediaCount how many media are deleted
     * @param openInEditor whether one of these media is open in an editor window, which the text then says
     * @return `true` only if the user chose Yes
     */
    fun confirmReplaceFolder(
        owner: Window?,
        name: String,
        folderCount: Int,
        mediaCount: Int,
        openInEditor: Boolean = false,
    ): Boolean {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val message = MessageFormat.format(bundle.getString("dialog.replaceFolder.message"), name, folderCount, mediaCount)
        val noted = withOpenNote(message, openInEditor, OPEN_NOTE_FOLDER)
        return confirmIrreversible(owner, "dialog.replaceFolder.title", noted)
    }

    /**
     * Asks a second time before media of the target are replaced, with a question alert that offers Yes and the standard
     * button Cancel, which is the default.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param count how many media are deleted
     * @param openInEditor whether one of them is open in an editor window, which the text then says
     * @return `true` only if the user chose Yes
     */
    fun confirmReplaceMedia(owner: Window?, count: Int, openInEditor: Boolean = false): Boolean {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val message = MessageFormat.format(bundle.getString("dialog.replaceMedia.message"), count)
        val noted = withOpenNote(message, openInEditor, openNoteKey(count))
        return confirmIrreversible(owner, "dialog.replaceMedia.title", noted)
    }

    /**
     * Asks whether the application goes on although editor windows are open and are closed by it, with a question alert
     * that offers the standard buttons Yes and No and waits until it is closed. No is the default button; ESC and the
     * close button of the window answer No. It shows the icon `question` as its symbol and as the icon of its window.
     *
     * @param owner the window the alert is modal to, `null` for none
     * @param quitting whether the application is left, otherwise the project is replaced; the text says which
     * @return `true` only if the user chose Yes
     */
    fun confirmCloseEditors(owner: Window?, quitting: Boolean): Boolean {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val key = if (quitting) "dialog.closeEditors.message.quit" else "dialog.closeEditors.message.replace"
        val alert = Alert(Alert.AlertType.CONFIRMATION, bundle.getString(key), ButtonType.YES, ButtonType.NO)
        alert.title = bundle.getString("dialog.closeEditors.title")
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        (alert.dialogPane.lookupButton(ButtonType.YES) as Button).isDefaultButton = false
        (alert.dialogPane.lookupButton(ButtonType.NO) as Button).isDefaultButton = true
        if (owner != null) alert.initOwner(owner)
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES
    }

    private fun openNoteKey(count: Int): String = if (count == 1) "dialog.openInEditor.one" else "dialog.openInEditor.many"

    // A question about removing media says in addition that one of them is open, because its editor window closes.
    private fun withOpenNote(message: String, openInEditor: Boolean, noteKey: String): String {
        if (!openInEditor) return message
        return message + "\n\n" + ResourceBundle.getBundle("messages/bundle").getString(noteKey)
    }

    // A question with own answers beside Cancel, which is the default, so no key press changes anything.
    private fun conflictAlert(owner: Window?, titleKey: String, message: String, answers: List<ButtonType>): Alert {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val alert = Alert(Alert.AlertType.CONFIRMATION, message, *answers.toTypedArray(), ButtonType.CANCEL)
        alert.title = bundle.getString(titleKey)
        alert.headerText = null
        alert.graphic = ImageView(HocalIcons.image("question", 32))
        alert.useIcon("question")
        answers.forEach { (alert.dialogPane.lookupButton(it) as Button).isDefaultButton = false }
        (alert.dialogPane.lookupButton(ButtonType.CANCEL) as Button).isDefaultButton = true
        if (owner != null) alert.initOwner(owner)
        return alert
    }

    private fun confirmIrreversible(owner: Window?, titleKey: String, message: String): Boolean {
        val alert = conflictAlert(owner, titleKey, message, listOf(ButtonType.YES))
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.YES
    }

    /**
     * Asks for the password of an encrypted file that is opened.
     *
     * @param owner the window the dialog is modal to, `null` for application modal
     * @param fileName the name of the file
     * @return the password, `null` if cancelled; the caller SHOULD overwrite the array after use
     */
    fun passwordPrompt(owner: Window?, fileName: String): CharArray? =
        PasswordPromptDialog(owner, fileName).showAndSelect()

    /**
     * Asks whether a file is saved with a password and which one.
     *
     * @param owner the window the dialog is modal to, `null` for application modal
     * @return the choice; [PasswordChoice.Cancelled] means saving is aborted
     */
    fun passwordChoice(owner: Window?): PasswordChoice = PasswordChoiceDialog(owner).showAndSelect()

    /**
     * Lets the user choose an existing project file (`*.hai`) with the file chooser of the system.
     *
     * @param owner the window the chooser is modal to, `null` for none
     * @return the chosen file, `null` if cancelled
     */
    fun openProjectFile(owner: Window?): Path? {
        val file = projectChooser("dialog.file.open.title").showOpenDialog(owner) ?: return null
        lastDirectory = file.parentFile
        return file.toPath()
    }

    /**
     * Lets the user choose the project file (`*.hai`) to save to with the file chooser of the system. The system asks
     * itself before it overwrites an existing file. A name without the extension `.hai` gets it, see
     * [withProjectExtension].
     *
     * @param owner the window the chooser is modal to, `null` for none
     * @param current the file the project is held in; the chooser starts with its folder and name, `null` for none
     * @param directory the folder the chooser starts in instead of the folder of [current], `null` for none; a folder
     * that does not exist is ignored
     * @return the chosen file, `null` if cancelled
     */
    fun saveProjectFile(owner: Window?, current: Path?, directory: Path? = null): Path? {
        val chooser = projectChooser("dialog.file.save.title")
        saveStartDirectory(current, directory)?.let { chooser.initialDirectory = it }
        current?.fileName?.toString()?.let { chooser.initialFileName = it }
        val file = chooser.showSaveDialog(owner) ?: return null
        lastDirectory = file.parentFile
        return withProjectExtension(file.toPath())
    }

    /**
     * The folder the chooser of [saveProjectFile] starts in: [directory] if it exists, otherwise the folder of
     * [current]; `null` leaves the folder of the last chosen file.
     */
    internal fun saveStartDirectory(current: Path?, directory: Path?): File? =
        sequenceOf(directory, current?.parent).mapNotNull { it?.toFile() }.firstOrNull(File::isDirectory)

    /**
     * Lets the user choose one or more image files to import with the file chooser of the system. The chooser offers
     * the extensions the image reader of the Java runtime knows, in lower and upper case.
     *
     * @param owner the window the chooser is modal to, `null` for none
     * @return the chosen files in the order the chooser reports them, empty if cancelled
     */
    fun openImageFiles(owner: Window?): List<Path> {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val chooser = FileChooser()
        chooser.title = bundle.getString("dialog.file.import.title")
        val patterns = ImageFiles.extensions.flatMap { listOf(it, it.uppercase()) }.map { "*.$it" }
        chooser.extensionFilters.add(FileChooser.ExtensionFilter(bundle.getString("dialog.file.import.filter"), patterns))
        lastDirectory?.takeIf(File::isDirectory)?.let { chooser.initialDirectory = it }
        val files = chooser.showOpenMultipleDialog(owner) ?: return emptyList()
        files.firstOrNull()?.let { lastDirectory = it.parentFile }
        return files.map(File::toPath)
    }

    /**
     * Lets the user choose the file one medium is exported to with the file chooser of the system. The system asks
     * itself before it overwrites an existing file.
     *
     * @param owner the window the chooser is modal to, `null` for none
     * @param fileName the name the chooser proposes, the name of the medium with its extension
     * @return the chosen file, `null` if cancelled
     */
    fun saveExportFile(owner: Window?, fileName: String): Path? {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val chooser = FileChooser()
        chooser.title = bundle.getString("dialog.file.export.title")
        chooser.initialFileName = fileName
        lastDirectory?.takeIf(File::isDirectory)?.let { chooser.initialDirectory = it }
        val file = chooser.showSaveDialog(owner) ?: return null
        lastDirectory = file.parentFile
        return file.toPath()
    }

    /**
     * Lets the user choose the folder several media are exported into with the folder chooser of the system.
     *
     * @param owner the window the chooser is modal to, `null` for none
     * @return the chosen folder, `null` if cancelled
     */
    fun chooseExportFolder(owner: Window?): Path? {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val chooser = DirectoryChooser()
        chooser.title = bundle.getString("dialog.folder.export.title")
        lastDirectory?.takeIf(File::isDirectory)?.let { chooser.initialDirectory = it }
        val folder = chooser.showDialog(owner) ?: return null
        lastDirectory = folder
        return folder.toPath()
    }

    /**
     * Asks what happens with files that exist already in the folder of an export, with the dialog
     * [ExportCollisionDialog]: a list of ALL these files, which scrolls when there are many, and the buttons Rename, Overwrite,
     * Skip and Cancel. Rename is the default; ESC and the close button of the window answer Cancel. It blocks until it is
     * closed.
     *
     * @param owner the window the dialog is modal to, `null` for application modal
     * @param fileNames the names of the files that exist already
     * @return the choice of the user
     */
    fun confirmExportCollision(owner: Window?, fileNames: List<String>): ExportCollision =
        ExportCollisionDialog(owner, fileNames).showAndSelect()

    /**
     * The file [file] with the extension `.hai` of a project file: unchanged if it carries it already, in any case of
     * letters, otherwise with `.hai` appended.
     */
    internal fun withProjectExtension(file: Path): Path {
        val name = file.fileName?.toString() ?: return file
        return if (name.endsWith(PROJECT_EXTENSION, ignoreCase = true)) file else file.resolveSibling(name + PROJECT_EXTENSION)
    }

    // One chooser with the filter of the project files, started in the folder of the last chosen file.
    private fun projectChooser(titleKey: String): FileChooser {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val chooser = FileChooser()
        chooser.title = bundle.getString(titleKey)
        chooser.extensionFilters.add(FileChooser.ExtensionFilter(bundle.getString("dialog.file.filter"), "*$PROJECT_EXTENSION"))
        lastDirectory?.takeIf(File::isDirectory)?.let { chooser.initialDirectory = it }
        return chooser
    }
}
