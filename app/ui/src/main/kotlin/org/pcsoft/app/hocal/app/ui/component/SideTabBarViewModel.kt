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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.property.ListProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleListProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections

/**
 * View model of the side tab bar. It owns the rule of the selection: while there are tabs, exactly one is selected.
 */
class SideTabBarViewModel : ViewModel {

    /** The place of the bar in its window. */
    val side: ObjectProperty<SideTabBarSide> = SimpleObjectProperty(this, "side", SideTabBarSide.LEFT)

    /** The tabs; the list may be changed, set or bound. */
    val tabs: ListProperty<SideTab> = SimpleListProperty(this, "tabs", FXCollections.observableArrayList())

    /**
     * The selected tab. A written value of the list is taken; `null` or a tab that is not in the list keeps the
     * current selection, otherwise the first tab. It is `null` only while there are no tabs. A corrected value is not
     * written back over a binding.
     */
    val selectedTab: ObjectProperty<SideTab?> =
        object : SimpleObjectProperty<SideTab?>(this@SideTabBarViewModel, "selectedTab") {
            override fun set(newValue: SideTab?) {
                super.set(validSelection(newValue, get()))
            }
        }

    init {
        // Fires for a changed content as well as for an exchanged list. Writing the selection again validates it.
        tabs.addListener(InvalidationListener { selectedTab.set(selectedTab.get()) })
    }

    private fun validSelection(wanted: SideTab?, present: SideTab?): SideTab? = when {
        wanted != null && wanted in tabs -> wanted
        present != null && present in tabs -> present
        else -> tabs.firstOrNull()
    }
}
