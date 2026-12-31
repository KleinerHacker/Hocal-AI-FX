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
import javafx.beans.property.StringProperty
import javafx.scene.control.ToggleButton
import java.util.ResourceBundle

/**
 * The button of one tab of a [SideTabBar] (Component, View, ViewModel): an icon without text, explained by a tooltip.
 *
 * Within a toggle group a selected button is not deselected by firing it, as with a radio button.
 *
 * The graphic and the tooltip belong to the component and must not be set from outside. Its content lives in
 * `SideTabButtonView.fxml`.
 */
class SideTabButton : ToggleButton() {
    private val viewModel: SideTabButtonViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(SideTabButtonView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The name of the icon as `HocalIcons` knows it; `null` shows none. */
    var icon: String?
        get() = viewModel.icon.get()
        set(value) = viewModel.icon.set(value)

    /** The property of [icon]. */
    val iconProperty: StringProperty get() = viewModel.icon

    /** The key of the tooltip text in the message bundle; `null` shows no tooltip. */
    var tooltipKey: String?
        get() = viewModel.tooltipKey.get()
        set(value) = viewModel.tooltipKey.set(value)

    /** The property of [tooltipKey]. */
    val tooltipKeyProperty: StringProperty get() = viewModel.tooltipKey

    /** Fires the button, unless it is the selected one of a toggle group. */
    override fun fire() {
        if (toggleGroup == null || !isSelected) super.fire()
    }
}
