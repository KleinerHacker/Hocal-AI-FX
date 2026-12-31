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
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * Holds the input of the password prompt and its result.
 *
 * Limit: a `PasswordField` delivers its content as a `String`, which cannot be erased from memory. The text lives in
 * [input] only while the dialog is open; [confirm] and [discard] empty it. The result is a `CharArray` the caller can
 * overwrite. The password is never logged.
 */
class PasswordPromptDialogViewModel : ViewModel {

    /** The name of the file that is opened, handed in from outside. */
    val fileName: StringProperty = SimpleStringProperty(this, "fileName", "")

    /** The text of the password field. */
    val input: StringProperty = SimpleStringProperty(this, "input", "")

    /** `true` while the password field is empty, so the OK button is disabled. */
    val okDisabled: BooleanBinding = Bindings.isEmpty(input)

    private val resultWrapper = ReadOnlyObjectWrapper<CharArray?>(this, "result")

    /** The confirmed password, `null` as long as the user did not confirm. */
    val result: ReadOnlyObjectProperty<CharArray?> = resultWrapper.readOnlyProperty

    /**
     * Takes the password out of [input] exactly once into the result and empties the field.
     *
     * @return the password as characters
     */
    fun confirm(): CharArray {
        val chars = input.get().toCharArray()
        input.set("")
        resultWrapper.set(chars)
        return chars
    }

    /** Empties the field without a result, after cancel. */
    fun discard() {
        input.set("")
        resultWrapper.set(null)
    }
}
