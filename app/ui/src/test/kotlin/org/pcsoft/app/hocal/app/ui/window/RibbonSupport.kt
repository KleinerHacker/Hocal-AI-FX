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

import javafx.application.Platform
import javafx.scene.Scene
import javafx.scene.control.Button
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.framework.panelium.menupane.FXMenuPane

/**
 * Finds the buttons of the ribbon, the caption bar and the backstage of the main window by the `fx:id` they have in the
 * FXML, as the tests of the window need them.
 *
 * The buttons of the backstage ("File" tab) only belong to the scene while the backstage is open, so a button that is not
 * found at first is looked up again after the "File" tab was opened, exactly as the user does it.
 */
internal object RibbonSupport {

    /**
     * Returns the button with the given `fx:id`; a button of the backstage opens the backstage first. Callable from the
     * FX thread and from the test thread.
     *
     * @param scene the scene of the main window
     * @param id the `fx:id` of the button, without `#`
     * @return the button
     */
    fun button(scene: Scene, id: String): Button {
        find(scene, id)?.let { return it }
        onFxThread { ribbon(scene).isFileTabActive = true }
        return checkNotNull(find(scene, id)) { "No button with the id $id in the window" }
    }

    // The ribbon sets the id "root" for itself, so the id of the FXML does not reach it; it is found by that id and its type.
    internal fun ribbon(scene: Scene): FXMenuPane =
        scene.root.lookupAll("#root").filterIsInstance<FXMenuPane>().first()

    private fun find(scene: Scene, id: String): Button? = scene.lookup("#$id") as Button?

    private fun onFxThread(action: () -> Unit) {
        if (Platform.isFxApplicationThread()) action() else fx { action() }
    }
}
