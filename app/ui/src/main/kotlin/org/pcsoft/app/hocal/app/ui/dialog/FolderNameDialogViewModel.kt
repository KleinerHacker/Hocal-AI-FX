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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import org.pcsoft.app.hocal.model.project.ProjectNameRules

/** Holds the input of the folder name dialog and judges it. */
class FolderNameDialogViewModel : ViewModel {

    /** The name of the icon the content shows, handed in from outside. */
    val icon: StringProperty = SimpleStringProperty(this, "icon")

    /** The bundle key of the message that marks a taken name, handed in from outside. */
    val duplicateKey: StringProperty = SimpleStringProperty(this, "duplicateKey")

    /** The text of the name field. */
    val input: StringProperty = SimpleStringProperty(this, "input", "")

    private val takenKeys = SimpleObjectProperty<Set<String>>(this, "takenKeys", emptySet())

    /** `true` while the text is no name a folder may have; an empty text is none. */
    val invalid: BooleanBinding =
        Bindings.createBooleanBinding({ !ProjectNameRules.isValidName(input.get().orEmpty()) }, input)

    /** `true` while a sibling has the name already, without regard to case. */
    val duplicate: BooleanBinding = Bindings.createBooleanBinding(
        { ProjectNameRules.comparisonKey(input.get().orEmpty()) in takenKeys.get() },
        input,
        takenKeys,
    )

    /** `true` while the name cannot be used, so the OK button is disabled. */
    val okDisabled: BooleanBinding = invalid.or(duplicate)

    /** Takes the names the name of the folder must differ from. */
    fun takeSiblings(names: List<String>) {
        takenKeys.set(names.mapTo(HashSet()) { ProjectNameRules.comparisonKey(it) })
    }
}
