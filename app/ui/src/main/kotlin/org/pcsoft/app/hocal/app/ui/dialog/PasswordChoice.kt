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

/**
 * The outcome of the [PasswordChoiceDialog]. Three cases are told apart, so "cancelled" is never mixed up with
 * "no password".
 */
sealed class PasswordChoice {

    /** The user cancelled (button, ESC or the close button of the window): saving MUST be aborted. */
    object Cancelled : PasswordChoice() {
        override fun toString(): String = "Cancelled"
    }

    /** The user wants the file saved without password protection. */
    object Unprotected : PasswordChoice() {
        override fun toString(): String = "Unprotected"
    }

    /**
     * The user wants the file protected by [password].
     *
     * The array is owned by the receiver, who SHOULD overwrite it as soon as the key is derived. [toString] never
     * shows the password.
     *
     * @property password the chosen password, never empty
     */
    class Protected(val password: CharArray) : PasswordChoice() {
        override fun toString(): String = "Protected"
    }
}
