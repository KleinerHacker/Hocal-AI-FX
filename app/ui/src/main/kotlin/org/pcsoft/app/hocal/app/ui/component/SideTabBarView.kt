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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.collections.ListChangeListener
import javafx.css.PseudoClass
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.geometry.Pos
import javafx.scene.control.ToggleGroup
import javafx.scene.layout.VBox
import org.pcsoft.app.hocal.app.ui.util.ReentryGuard
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`): one [SideTabButton] per tab, all in one toggle group.
 */
class SideTabBarView : FxmlView<SideTabBarViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: VBox

    @InjectViewModel
    private lateinit var viewModel: SideTabBarViewModel

    private val group = ToggleGroup()
    private val buttons = HashMap<SideTab, SideTabButton>()

    // Against the echo of the toggle group while the view writes its selection.
    private val selectionGuard = ReentryGuard()

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        pnlRoot.alignmentProperty().bind(
            Bindings.createObjectBinding(
                { if (viewModel.side.get() == SideTabBarSide.BOTTOM) Pos.BOTTOM_CENTER else Pos.TOP_CENTER },
                viewModel.side,
            ),
        )
        viewModel.side.addListener(InvalidationListener { showSide() })
        showSide()

        // The selected toggle, not the action of a button: the arrow keys select without firing.
        group.selectedToggleProperty().addListener { _, _, toggle ->
            selectionGuard.tryRun {
                (toggle?.userData as SideTab?)?.let { viewModel.selectedTab.set(it) }
            }
        }
        viewModel.selectedTab.addListener(InvalidationListener { showSelection() })
        viewModel.tabs.addListener(ListChangeListener { syncButtons() })
        syncButtons()
    }

    private fun showSide() {
        pnlRoot.pseudoClassStateChanged(LEFT_SIDE, viewModel.side.get() == SideTabBarSide.LEFT)
    }

    private fun showSelection() {
        val selected = viewModel.selectedTab.get()
        selectionGuard.runGuarded { buttons[selected]?.let(group::selectToggle) }
    }

    /** Brings the buttons in step with the tabs: adds, removes and reorders them. */
    private fun syncButtons() {
        val tabs = viewModel.tabs.toList()
        val wanted = tabs.map { buttons[it] ?: createButton(it) }
        selectionGuard.runGuarded {
            // The arrow keys follow the order of the toggle group, so every button joins it anew.
            pnlRoot.children.forEach { (it as SideTabButton).toggleGroup = null }
            wanted.forEach { it.toggleGroup = group }
            pnlRoot.children.setAll(wanted)
        }
        buttons.clear()
        tabs.zip(wanted).forEach { (tab, button) -> buttons[tab] = button }
        showSelection()
    }

    private fun createButton(tab: SideTab): SideTabButton = SideTabButton().also {
        it.id = "tab-${tab.id}"
        it.userData = tab
        it.icon = tab.icon
        it.tooltipKey = tab.tooltipKey
    }

    private companion object {
        val LEFT_SIDE: PseudoClass = PseudoClass.getPseudoClass("left-side")
    }
}
