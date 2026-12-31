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
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.collections.ObservableList
import javafx.scene.layout.VBox

/**
 * A vertical bar of tabs at the edge of a window, like a tool window bar of an IDE (Component, View, ViewModel).
 *
 * The bar only chooses a tab; the content of a tab is up to the caller. While there are tabs, exactly one of them is
 * selected, see [selectedTab]. The [side] changes the arrangement only.
 *
 * Its content lives in `SideTabBarView.fxml`.
 */
class SideTabBar : VBox() {
    private val viewModel: SideTabBarViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(SideTabBarView::class.java)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The place of the bar in its window, [SideTabBarSide.LEFT] at first. */
    var side: SideTabBarSide
        get() = viewModel.side.get()
        set(value) = viewModel.side.set(value)

    /** The property of [side]. */
    val sideProperty: ObjectProperty<SideTabBarSide> get() = viewModel.side

    /** The property of [tabs]; the caller sets or binds it. */
    val tabsProperty: ListProperty<SideTab> get() = viewModel.tabs

    /** The tabs in the order they are shown; their ids must be unique. */
    val tabs: ObservableList<SideTab> get() = viewModel.tabs.get()

    /**
     * The selected tab; it reports the choice of the user and is writable from outside, a caller keeps it in step with
     * `bindBidirectional`.
     *
     * While there are tabs, exactly one is selected: a written tab of the list is taken, `null` or a tab that is not
     * in the list keeps the current selection, otherwise the first tab is selected. If the selected tab leaves the
     * list, the first tab is selected; with an empty list the selection is `null`.
     *
     * A value that is corrected while it arrives over a binding is not written back over that binding, so the other
     * side keeps what it wrote.
     */
    var selectedTab: SideTab?
        get() = viewModel.selectedTab.get()
        set(value) = viewModel.selectedTab.set(value)

    /** The property of [selectedTab]. */
    val selectedTabProperty: ObjectProperty<SideTab?> get() = viewModel.selectedTab
}
