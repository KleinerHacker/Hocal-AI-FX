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

import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.value.ObservableBooleanValue
import javafx.beans.value.ObservableStringValue
import javafx.scene.input.KeyCombination

/**
 * One action of the main window: its text, icon, shortcut, enabled state and what it does. The menu and the toolbar
 * both present this one definition, so the two can never differ.
 *
 * @param text the localized text; a binding on the message bundle
 * @param icon the name of the icon in [org.pcsoft.app.hocal.app.HocalIcons]
 * @param accelerator the shortcut, `null` for none
 * @param enabled whether the action can be run right now
 * @param handler what the action does
 */
class MainWindowAction(
    val text: ObservableStringValue,
    val icon: String,
    val accelerator: KeyCombination?,
    val enabled: ObservableBooleanValue,
    private val handler: () -> Unit,
) {
    /** The negation of [enabled], what a control binds its `disable` state to. */
    val disabled: BooleanBinding = Bindings.not(enabled)

    /**
     * Runs the action if it is enabled; a disabled action does nothing, whatever way it was triggered.
     *
     * @return `true` if the action ran
     */
    fun run(): Boolean {
        if (!enabled.get()) return false
        handler()
        return true
    }
}
