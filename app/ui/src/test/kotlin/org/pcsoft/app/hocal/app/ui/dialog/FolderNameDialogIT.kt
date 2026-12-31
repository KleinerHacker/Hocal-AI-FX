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

import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.TextField
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.Locale

/** Integration test of the folder name dialog, shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class FolderNameDialogIT {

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

    /** Provides the toolkit; the dialog opens its own window. */
    @Start
    fun start(stage: Stage) {
    }

    private fun open(initialName: String = "", siblings: List<String> = listOf("Images", "Videos")) =
        DialogTestSupport.open(
            { FolderNameDialog(null, "dialog.folderName.new.title", "folder-new", initialName, siblings) },
            { it.showAndSelect() },
        )

    private fun OpenedDialog<FolderNameDialog, String?>.okDisabled(): Boolean =
        (dialog.dialogPane.lookupButton(ButtonType.OK) as Button).isDisable

    private fun OpenedDialog<FolderNameDialog, String?>.type(text: String) = fx { node<TextField>("txtName").text = text }

    /**
     * Use case: the dialog renames a medium: it has its own title and refuses the name of another medium.
     */
    @Test
    fun mediumIsRenamed() {
        val dialog = DialogTestSupport.open(
            {
                FolderNameDialog(
                    null, "dialog.mediaName.rename.title", "rename", "Sunset", listOf("Forest"),
                    "dialog.mediaName.duplicate",
                )
            },
            { it.showAndSelect() },
        )

        assertEquals("Rename medium", (dialog.dialog.dialogPane.scene.window as Stage).title)
        dialog.type("forest")
        assertTrue(dialog.okDisabled())
        dialog.type("Lake")
        dialog.press(ButtonType.OK)
        assertEquals("Lake", dialog.await())
    }

    /**
     * Use case: the dialog for a new folder starts with an empty field, its title and a disabled OK button.
     */
    @Test
    fun newFolderStartsEmpty() {
        val dialog = open()

        assertEquals("", dialog.node<TextField>("txtName").text)
        assertEquals("New folder", (dialog.dialog.dialogPane.scene.window as Stage).title)
        assertTrue(dialog.okDisabled())
        dialog.press(ButtonType.CANCEL)
        assertNull(dialog.await())
    }

    /**
     * Use case: the user types a free, valid name and confirms it with OK.
     */
    @Test
    fun validNameIsReturned() {
        val dialog = open()

        dialog.type("Sounds")

        assertFalse(dialog.okDisabled())
        dialog.press(ButtonType.OK)
        assertEquals("Sounds", dialog.await())
    }

    /**
     * Use case: OK is disabled for an empty text, a forbidden character, spaces at the ends and a name a sibling has in
     * any case; it is enabled again for a usable one.
     */
    @Test
    fun unusableNamesDisableOk() {
        val dialog = open()

        listOf("", " ", "a/b", "a:b", " Sounds", "Sounds ", "images", "VIDEOS", "x".repeat(256)).forEach {
            dialog.type(it)
            assertTrue(dialog.okDisabled(), "OK must be disabled for '$it'")
        }
        dialog.type("x".repeat(255))
        assertFalse(dialog.okDisabled())
        dialog.press(ButtonType.CANCEL)
    }

    /**
     * Use case: renaming starts with the current name in the field, so OK is enabled at once.
     */
    @Test
    fun renamingStartsWithTheName() {
        val dialog = open(initialName = "Old name")

        assertEquals("Old name", dialog.node<TextField>("txtName").text)
        assertEquals("Old name", dialog.node<TextField>("txtName").selectedText)
        assertFalse(dialog.okDisabled())
        dialog.press(ButtonType.OK)
        assertEquals("Old name", dialog.await())
    }
}
