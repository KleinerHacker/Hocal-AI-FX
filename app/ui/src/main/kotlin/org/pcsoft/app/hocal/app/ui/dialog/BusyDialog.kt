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

package org.pcsoft.app.hocal.app.ui.dialog

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.Node
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.control.DialogPane
import javafx.scene.input.KeyEvent
import javafx.stage.Modality
import javafx.stage.StageStyle
import javafx.stage.Window
import javafx.stage.WindowEvent
import java.util.ResourceBundle

/**
 * Pop-up that blocks a window while the application waits (Component, View, ViewModel): an undecorated alert without
 * buttons that shows an endless progress indicator and a text. It is modal to its owner, so nothing in the window below
 * can be operated, and the user cannot close it: key events and close requests are consumed. The program ends it with
 * [finish]. It is shown with [show], which does not block.
 *
 * @param ownerWindow the window the pop-up is modal to and centered over, `null` for application modal
 * @param messageKey the bundle key of the text next to the indicator
 */
class BusyDialog(ownerWindow: Window?, messageKey: String) : Alert(AlertType.NONE) {

    // A dialog pane without a button bar: even without a button the standard pane keeps the room of the bar below the content.
    private class BareDialogPane : DialogPane() {
        override fun createButtonBar(): Node? = null
    }

    init {
        dialogPane = BareDialogPane()
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(BusyDialogView::class.java).resourceBundle(bundle).load()
        tuple.viewModel.message.set(bundle.getString(messageKey))

        title = bundle.getString("dialog.busy.title")
        headerText = null
        graphic = null
        dialogPane.header = null
        dialogPane.graphic = null
        dialogPane.content = tuple.view
        dialogPane.buttonTypes.clear()
        initStyle(StageStyle.UNDECORATED)
        // The user can neither type into it nor close it; only the program ends it.
        dialogPane.addEventFilter(KeyEvent.ANY) { it.consume() }
        setOnShowing { dialogPane.scene.window.addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST) { event -> event.consume() } }

        if (ownerWindow != null) {
            initOwner(ownerWindow)
            initModality(Modality.WINDOW_MODAL)
        } else {
            initModality(Modality.APPLICATION_MODAL)
        }
    }

    /** Ends the pop-up: it closes and the window below can be operated again. Harmless if it is closed already. */
    fun finish() {
        // A result lets the dialog close although it has no button the user could press.
        result = ButtonType.CLOSE
    }
}
