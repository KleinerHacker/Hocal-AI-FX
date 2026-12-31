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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.scene.layout.VBox
import java.util.ResourceBundle

/**
 * The panel of the AI functions for the shown picture (Component, View, ViewModel). It is empty for now: a later
 * feature fills it, without a change to the window that holds it.
 *
 * Its content lives in `ImageAiPanelView.fxml`.
 */
class ImageAiPanel : VBox() {
    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        FluentViewLoader.fxmlView(ImageAiPanelView::class.java)
            .resourceBundle(ResourceBundle.getBundle("messages/bundle"))
            .root(this)
            .load()
    }
}
