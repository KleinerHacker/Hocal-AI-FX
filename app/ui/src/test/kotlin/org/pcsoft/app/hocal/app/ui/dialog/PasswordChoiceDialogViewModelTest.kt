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

package org.pcsoft.app.hocal.app.ui.dialog

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Unit tests of [PasswordChoiceDialogViewModel]. */
class PasswordChoiceDialogViewModelTest {

    /** Use case: the box is off by default, OK is enabled and no mismatch is shown. */
    @Test
    fun defaults() {
        val viewModel = PasswordChoiceDialogViewModel()
        assertFalse(viewModel.protect.get())
        assertFalse(viewModel.okDisabled.get())
        assertFalse(viewModel.mismatch.get())
    }

    /** Use case: with the box on, OK needs a non-empty password that equals its repetition. */
    @Test
    fun okDisabledAndMismatchWhileProtected() {
        val viewModel = PasswordChoiceDialogViewModel()
        viewModel.protect.set(true)
        assertTrue(viewModel.okDisabled.get(), "empty password")
        assertFalse(viewModel.mismatch.get(), "both empty are equal")
        viewModel.password.set("secret")
        assertTrue(viewModel.okDisabled.get(), "repetition missing")
        assertTrue(viewModel.mismatch.get())
        viewModel.repeat.set("secret")
        assertFalse(viewModel.okDisabled.get())
        assertFalse(viewModel.mismatch.get())
        viewModel.repeat.set("other")
        assertTrue(viewModel.okDisabled.get())
        assertTrue(viewModel.mismatch.get())
        viewModel.protect.set(false)
        assertFalse(viewModel.okDisabled.get(), "box off ignores the fields")
        assertFalse(viewModel.mismatch.get())
    }

    /** Use case: confirming with the box off gives Unprotected. */
    @Test
    fun confirmUnprotected() {
        val viewModel = PasswordChoiceDialogViewModel()
        assertSame(PasswordChoice.Unprotected, viewModel.confirm())
        assertSame(PasswordChoice.Unprotected, viewModel.result.get())
    }

    /** Use case: confirming with the box on gives the password as characters and empties both fields. */
    @Test
    fun confirmProtectedClears() {
        val viewModel = PasswordChoiceDialogViewModel()
        viewModel.protect.set(true)
        viewModel.password.set("secret")
        viewModel.repeat.set("secret")
        val choice = viewModel.confirm() as PasswordChoice.Protected
        assertEquals("secret", String(choice.password))
        assertEquals("", viewModel.password.get())
        assertEquals("", viewModel.repeat.get())
    }

    /** Use case: the result is Cancelled before confirm and after discard, which also empties the fields. */
    @Test
    fun discardCancelsAndClears() {
        val viewModel = PasswordChoiceDialogViewModel()
        assertSame(PasswordChoice.Cancelled, viewModel.result.get())
        viewModel.protect.set(true)
        viewModel.password.set("secret")
        viewModel.repeat.set("secret")
        viewModel.discard()
        assertSame(PasswordChoice.Cancelled, viewModel.result.get())
        assertEquals("", viewModel.password.get())
        assertEquals("", viewModel.repeat.get())
    }
}
