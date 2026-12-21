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

package org.pcsoft.app.hocal.app.ui

import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.image.ImageView
import javafx.stage.Window
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoice
import org.pcsoft.app.hocal.app.ui.dialog.PasswordChoiceDialog
import org.pcsoft.app.hocal.app.ui.dialog.PasswordPromptDialog
import org.pcsoft.app.hocal.app.ui.dialog.useIcon
import java.util.ResourceBundle

/**
 * Registration of all dialogs of the application. A dialog that a plain `Alert` covers is built here; a dialog with
 * content of its own lives in the package `ui.dialog` and is reached through a factory function of this object.
 * Every function blocks until the dialog is closed and has to be called on the FX thread.
 */
object HocalDialog {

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
}
