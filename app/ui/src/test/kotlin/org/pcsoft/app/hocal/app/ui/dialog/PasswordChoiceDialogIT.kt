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
import javafx.scene.control.CheckBox
import javafx.scene.control.PasswordField
import org.controlsfx.control.decoration.Decorator
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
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

/** Integration test of the [PasswordChoiceDialog] on its real controls, shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class PasswordChoiceDialogIT {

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

    private fun open() = DialogTestSupport.open({ PasswordChoiceDialog(null) }) { it.showAndSelect() }

    // The marker of the validation sits on the field as a decoration.
    private fun marked(field: PasswordField): Boolean = !Decorator.getDecorations(field).isNullOrEmpty()

    /** Use case: initially the box is off, the fields are disabled, no mismatch is shown and OK is enabled. */
    @Test
    fun initialState() {
        val opened = open()
        assertEquals("Save project", opened.dialog.title)
        assertFalse(opened.node<CheckBox>("chkProtect").isSelected)
        assertTrue(opened.node<PasswordField>("pwdPassword").isDisabled)
        assertTrue(opened.node<PasswordField>("pwdRepeat").isDisabled)
        assertFalse(marked(opened.node<PasswordField>("pwdRepeat")))
        assertFalse(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /** Use case: OK with the box off delivers Unprotected. */
    @Test
    fun okWithoutPassword() {
        val opened = open()
        opened.press(ButtonType.OK)
        assertSame(PasswordChoice.Unprotected, opened.await())
    }

    /**
     * Use case: the box enables the fields; different texts mark the repeat field and disable OK, equal texts remove
     * the mark again - also when the password field is the one that changes - and the layout of the dialog stays
     * the same size all the time.
     */
    @Test
    fun mismatchDisablesOk() {
        val opened = open()
        opened.fx { opened.node<CheckBox>("chkProtect").isSelected = true }
        assertFalse(opened.node<PasswordField>("pwdPassword").isDisabled)
        assertTrue(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled, "empty password")
        assertFalse(marked(opened.node<PasswordField>("pwdRepeat")), "both empty are equal")
        opened.fx { opened.node<PasswordField>("pwdPassword").text = "secret" }
        opened.fx { }
        assertTrue(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled, "repetition missing")
        opened.fx { opened.node<PasswordField>("pwdRepeat").text = "other" }
        opened.fx { }
        val repeat = opened.node<PasswordField>("pwdRepeat")
        assertTrue(marked(repeat))
        assertTrue(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        val height = opened.dialog.dialogPane.height
        opened.fx { opened.node<PasswordField>("pwdPassword").text = "other" }
        opened.fx { }
        assertFalse(marked(repeat))
        assertFalse(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        assertEquals(height, opened.dialog.dialogPane.height)
        opened.fx { opened.node<PasswordField>("pwdPassword").text = "secret" }
        opened.fx { }
        assertTrue(marked(repeat))
        assertEquals(height, opened.dialog.dialogPane.height)
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /** Use case: with the box off again, OK ignores the fields, even if they differ, and no mismatch is marked. */
    @Test
    fun boxOffIgnoresTheFields() {
        val opened = open()
        opened.fx {
            opened.node<CheckBox>("chkProtect").isSelected = true
            opened.node<PasswordField>("pwdPassword").text = "secret"
            opened.node<PasswordField>("pwdRepeat").text = "other"
        }
        opened.fx { }
        assertTrue(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        opened.fx { opened.node<CheckBox>("chkProtect").isSelected = false }
        opened.fx { }
        assertFalse(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        assertFalse(marked(opened.node<PasswordField>("pwdRepeat")))
        opened.press(ButtonType.OK)
        assertSame(PasswordChoice.Unprotected, opened.await())
    }

    /** Use case: equal passwords enable OK and deliver Protected with the characters. */
    @Test
    fun okWithPassword() {
        val opened = open()
        opened.fx {
            opened.node<CheckBox>("chkProtect").isSelected = true
            opened.node<PasswordField>("pwdPassword").text = "secret"
            opened.node<PasswordField>("pwdRepeat").text = "secret"
        }
        opened.fx { }
        assertFalse(marked(opened.node<PasswordField>("pwdRepeat")))
        assertFalse(opened.dialog.dialogPane.lookupButton(ButtonType.OK).isDisabled)
        opened.press(ButtonType.OK)
        val choice = opened.await() as PasswordChoice.Protected
        assertEquals("secret", String(choice.password))
        assertEquals("", opened.node<PasswordField>("pwdPassword").text)
        assertEquals("", opened.node<PasswordField>("pwdRepeat").text)
    }

    /** Use case: Cancel and closing the window both deliver Cancelled; Cancel also empties the typed fields. */
    @Test
    fun cancelAndCloseDeliverCancelled() {
        val cancelled = open()
        cancelled.fx {
            cancelled.node<CheckBox>("chkProtect").isSelected = true
            cancelled.node<PasswordField>("pwdPassword").text = "secret"
            cancelled.node<PasswordField>("pwdRepeat").text = "secret"
        }
        cancelled.press(ButtonType.CANCEL)
        assertSame(PasswordChoice.Cancelled, cancelled.await())
        assertEquals("", cancelled.node<PasswordField>("pwdPassword").text)
        assertEquals("", cancelled.node<PasswordField>("pwdRepeat").text)

        val closed = open()
        closed.fx { closed.dialog.close() }
        assertSame(PasswordChoice.Cancelled, closed.await())
    }
}
