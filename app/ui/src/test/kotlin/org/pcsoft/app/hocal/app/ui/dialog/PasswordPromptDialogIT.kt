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

import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.PasswordField
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.Locale

/** Integration test of the [PasswordPromptDialog] on its real controls, shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class PasswordPromptDialogIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first dialog is built. */
        @JvmStatic
        @BeforeAll
        fun useEnglish() {
            previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
        }

        /** Restores the default locale of the machine. */
        @JvmStatic
        @AfterAll
        fun restoreLocale() {
            Locale.setDefault(previousLocale)
        }
    }

    /** Provides the toolkit; the dialogs open their own windows. */
    @Start
    fun start(stage: Stage) {
    }

    private fun open() = DialogTestSupport.open({ PasswordPromptDialog(null, "project.hai") }) { it.showAndSelect() }

    /** Use case: the message names the file, the title comes from the bundle and OK is disabled while empty. */
    @Test
    fun textsAndInitialState() {
        val opened = open()
        assertEquals("Password required", opened.dialog.title)
        assertEquals("The project file 'project.hai' is protected by a password.", opened.node<Label>("lblMessage").text)
        assertTrue(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /** Use case: the typed password is delivered as characters on OK and the field is emptied. */
    @Test
    fun okDeliversPassword() {
        val opened = open()
        val field = opened.node<PasswordField>("pwdPassword")
        opened.fx { field.text = "secret" }
        assertTrue(!opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        opened.press(ButtonType.OK)
        assertEquals("secret", String(opened.await()!!))
        assertEquals("", field.text)
    }

    /** Use case: the button OK follows the input: disabled with an empty field, enabled with any text, disabled again. */
    @Test
    fun okFollowsTheInput() {
        val opened = open()
        val ok = opened.dialog.dialogPane.lookupButton(ButtonType.OK)
        assertTrue(ok.isDisabled)
        opened.fx { opened.node<PasswordField>("pwdPassword").text = "secret" }
        assertFalse(ok.isDisabled)
        opened.fx { opened.node<PasswordField>("pwdPassword").text = "" }
        assertTrue(ok.isDisabled)
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /** Use case: Cancel delivers null even if a password was typed, and the field is emptied. */
    @Test
    fun cancelDeliversNull() {
        val opened = open()
        val field = opened.node<PasswordField>("pwdPassword")
        opened.fx { field.text = "secret" }
        opened.press(ButtonType.CANCEL)
        assertNull(opened.await())
        assertEquals("", field.text)
    }

    /** Use case: closing the window (ESC or the close button) is a cancel and delivers null. */
    @Test
    fun closeDeliversNull() {
        val opened = open()
        opened.fx { opened.dialog.close() }
        assertNull(opened.await())
    }
}
