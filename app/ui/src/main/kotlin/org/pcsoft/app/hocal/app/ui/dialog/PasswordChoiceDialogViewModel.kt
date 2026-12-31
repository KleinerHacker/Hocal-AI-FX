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
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * Holds the input of the password choice and its result.
 *
 * Limit: a `PasswordField` delivers its content as a `String`, which cannot be erased from memory. The texts live in
 * [password] and [repeat] only while the dialog is open; [confirm] and [discard] empty them. The result holds a
 * `CharArray` the caller can overwrite. The password is never logged.
 */
class PasswordChoiceDialogViewModel : ViewModel {

    /** Whether the file is to be protected by a password; off by default. */
    val protect: BooleanProperty = SimpleBooleanProperty(this, "protect", false)

    /** The text of the password field. */
    val password: StringProperty = SimpleStringProperty(this, "password", "")

    /** The text of the repeat field. */
    val repeat: StringProperty = SimpleStringProperty(this, "repeat", "")

    /** `true` while the password is wanted and the two fields differ, so the mismatch label is shown. */
    val mismatch: BooleanBinding = protect.and(password.isNotEqualTo(repeat))

    /** `true` while OK is not allowed: a password is wanted, but it is empty or the fields differ. */
    val okDisabled: BooleanBinding = protect.and(Bindings.isEmpty(password).or(password.isNotEqualTo(repeat)))

    private val resultWrapper = ReadOnlyObjectWrapper<PasswordChoice>(this, "result", PasswordChoice.Cancelled)

    /** The outcome, [PasswordChoice.Cancelled] until [confirm] ran. */
    val result: ReadOnlyObjectProperty<PasswordChoice> = resultWrapper.readOnlyProperty

    /**
     * Builds the result from the current input, reading the password exactly once into characters, and empties both
     * fields.
     *
     * @return [PasswordChoice.Unprotected] when the box is off, otherwise [PasswordChoice.Protected]
     */
    fun confirm(): PasswordChoice {
        val choice = if (protect.get()) PasswordChoice.Protected(password.get().toCharArray()) else PasswordChoice.Unprotected
        clearFields()
        resultWrapper.set(choice)
        return choice
    }

    /** Empties both fields and sets the result to [PasswordChoice.Cancelled]. */
    fun discard() {
        clearFields()
        resultWrapper.set(PasswordChoice.Cancelled)
    }

    private fun clearFields() {
        password.set("")
        repeat.set("")
    }
}
