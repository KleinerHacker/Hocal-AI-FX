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
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.framework.panelium.menupane.FXBackstageMenuPane
import org.pcsoft.framework.panelium.menupane.FXMenuPane

/**
 * Finds the elements of the ribbon, the caption bar and the backstage of the main window by the `fx:id` they have in the
 * FXML, as the tests of the window need them.
 *
 * The elements of the backstage ("File" tab) only belong to the scene while the backstage is open and their page is
 * selected, so an element that is not found at first is looked up again after the "File" tab was opened and its pages
 * were selected one after the other, exactly as the user does it.
 */
internal object RibbonSupport {

    /**
     * Returns the button with the given `fx:id`; a button of the backstage opens the backstage and its page first.
     * Callable from the FX thread and from the test thread.
     *
     * @param scene the scene of the main window
     * @param id the `fx:id` of the button, without `#`
     * @return the button
     */
    fun button(scene: Scene, id: String): Button = node(scene, id) as Button

    /**
     * Returns the element with the given `fx:id`, like [button].
     *
     * @param scene the scene of the main window
     * @param id the `fx:id` of the element, without `#`
     * @return the element
     */
    fun node(scene: Scene, id: String): Node {
        find(scene, id)?.let { return it }
        var found: Node? = null
        onFxThread {
            val ribbon = ribbon(scene)
            ribbon.isFileTabActive = true
            found = find(scene, id) ?: findOnPages(scene, ribbon, id)
            if (found == null) {
                ribbon.isFileTabActive = false
                found = find(scene, id)
            }
        }
        return checkNotNull(found) { "No element with the id $id in the window" }
    }

    /**
     * Returns the button of the icon only action at the bottom of the backstage whose icon has the given `fx:id`; opens
     * the backstage first.
     *
     * @param scene the scene of the main window
     * @param iconId the `fx:id` of the icon of the action, without `#`
     * @return the button that carries the icon
     */
    fun quickAction(scene: Scene, iconId: String): Button {
        onFxThread {
            ribbon(scene).isFileTabActive = true
            layout(scene)
        }
        return node(scene, iconId).parent as Button
    }

    // The ribbon sets the id "root" for itself, so the id of the FXML does not reach it; it is found by that id and its type.
    internal fun ribbon(scene: Scene): FXMenuPane =
        scene.root.lookupAll("#root").filterIsInstance<FXMenuPane>().first()

    /** The backstage of the "File" tab. */
    fun backstage(scene: Scene): FXBackstageMenuPane = ribbon(scene).backstageContent as FXBackstageMenuPane

    private fun findOnPages(scene: Scene, ribbon: FXMenuPane, id: String): Node? {
        val pane = ribbon.backstageContent as FXBackstageMenuPane
        return pane.items.firstNotNullOfOrNull {
            pane.selectedItem = it
            layout(scene)
            find(scene, id)
        }
    }

    // The content of a scroll pane only belongs to the scene after its skin was built.
    private fun layout(scene: Scene) {
        scene.root.applyCss()
        scene.root.layout()
    }

    private fun find(scene: Scene, id: String): Node? = scene.lookup("#$id")

    private fun onFxThread(action: () -> Unit) {
        if (Platform.isFxApplicationThread()) action() else fx { action() }
    }
}
