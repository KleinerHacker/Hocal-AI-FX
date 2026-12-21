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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Unit tests of [PasswordPromptDialogViewModel]. */
class PasswordPromptDialogViewModelTest {

    /** Use case: with an empty field OK is disabled, with any text it is enabled again. */
    @Test
    fun okDisabledFollowsInput() {
        val viewModel = PasswordPromptDialogViewModel()
        assertTrue(viewModel.okDisabled.get())
        viewModel.input.set("secret")
        assertFalse(viewModel.okDisabled.get())
        viewModel.input.set("")
        assertTrue(viewModel.okDisabled.get())
    }

    /** Use case: confirming delivers the text as characters, empties the field and stores the result. */
    @Test
    fun confirmDeliversAndClears() {
        val viewModel = PasswordPromptDialogViewModel()
        viewModel.input.set("secret")
        val chars = viewModel.confirm()
        assertEquals("secret", String(chars))
        assertEquals("", viewModel.input.get())
        assertEquals("secret", String(viewModel.result.get()!!))
    }

    /** Use case: discarding after cancel empties the field and leaves no result. */
    @Test
    fun discardClears() {
        val viewModel = PasswordPromptDialogViewModel()
        viewModel.input.set("secret")
        viewModel.discard()
        assertEquals("", viewModel.input.get())
        assertNull(viewModel.result.get())
    }
}
