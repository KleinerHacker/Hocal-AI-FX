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
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.control.ScrollBar
import javafx.scene.image.ImageView
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.Locale

/** Integration test of the [ExportCollisionDialog] on its real controls, shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class ExportCollisionDialogIT {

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

    private fun names(count: Int): List<String> = (1..count).map { "Picture $it.png" }

    private fun open(count: Int) =
        DialogTestSupport.open({ ExportCollisionDialog(null, names(count)) }) { it.showAndSelect() }

    private fun layout(opened: OpenedDialog<ExportCollisionDialog, ExportCollision>) = opened.fx {
        opened.dialog.dialogPane.applyCss()
        opened.dialog.dialogPane.layout()
    }

    private fun cells(list: ListView<String>): List<ListCell<String>> =
        list.lookupAll(".list-cell").filterIsInstance<ListCell<String>>().filter { !it.isEmpty }

    /**
     * Use case: the dialog shows its title, the two texts around the list, the icon `question` and the buttons Rename,
     * Overwrite, Skip and Cancel, of which Rename is the default one.
     */
    @Test
    fun textsIconAndButtons() {
        val opened = open(2)
        val labels = opened.dialog.dialogPane.content.lookupAll(".label").filterIsInstance<Label>().map { it.text }

        assertEquals("Files exist already", opened.dialog.title)
        assertEquals(
            listOf(
                "These files exist in the folder already:",
                "Rename the exported files, overwrite the existing ones or skip the exported ones?",
            ),
            labels,
        )
        assertTrue(opened.dialog.dialogPane.content.lookupAll(".image-view").any { it is ImageView })
        assertEquals(listOf("Rename", "Overwrite", "Skip", "Cancel"), opened.dialog.dialogPane.buttonTypes.map { it.text })
        val rename = opened.dialog.dialogPane.buttonTypes.first { it.text == "Rename" }
        assertTrue(rename.buttonData.isDefaultButton)
        assertEquals(ButtonBar.ButtonData.OK_DONE, rename.buttonData)
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /**
     * Use case: the list holds every file that was handed in, in the order given, also when there are far more than
     * fit; nothing is cut off or replaced by a count.
     */
    @Test
    fun listShowsAllFilesWithoutShortening() {
        val opened = open(30)
        val list = opened.node<ListView<String>>("lstFiles")

        assertEquals(names(30), list.items.toList())
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /**
     * Use case: a few files get a list as high as its rows without a scroll bar; many files get a list of eight rows
     * with a vertical scroll bar to reach the others.
     */
    @Test
    fun listScrollsOnlyWhenThereAreManyFiles() {
        val few = open(3)
        layout(few)
        val fewList = few.node<ListView<String>>("lstFiles")
        assertEquals(3 * 24.0 + 2.0, fewList.prefHeight, 0.1)
        assertFalse(fewList.lookupAll(".scroll-bar").filterIsInstance<ScrollBar>().any { it.isVisible && it.orientation == javafx.geometry.Orientation.VERTICAL })
        few.press(ButtonType.CANCEL)
        few.await()

        val many = open(30)
        layout(many)
        val manyList = many.node<ListView<String>>("lstFiles")
        assertEquals(ExportCollisionDialogView.MAX_ROWS * 24.0 + 2.0, manyList.prefHeight, 0.1)
        assertTrue(manyList.lookupAll(".scroll-bar").filterIsInstance<ScrollBar>().any { it.isVisible && it.orientation == javafx.geometry.Orientation.VERTICAL })
        many.press(ButtonType.CANCEL)
        many.await()
    }

    /**
     * Use case: the list can neither be focused nor selected: it is no part of the focus traversal, its cells ignore the
     * mouse and are no part of it either, so the selection stays empty.
     */
    @Test
    fun listIsNeitherFocusableNorSelectable() {
        val opened = open(5)
        layout(opened)
        val list = opened.node<ListView<String>>("lstFiles")

        assertFalse(list.isFocusTraversable)
        assertEquals(5, cells(list).size)
        assertTrue(cells(list).all { it.isMouseTransparent && !it.isFocusTraversable })
        assertTrue(list.selectionModel.isEmpty)
        opened.press(ButtonType.CANCEL)
        opened.await()
    }

    /**
     * Use case: every button gives its answer: Rename, Overwrite, Skip and Cancel.
     */
    @Test
    fun buttonsGiveTheirAnswers() {
        listOf("Rename" to ExportCollision.RENAME, "Overwrite" to ExportCollision.OVERWRITE, "Skip" to ExportCollision.SKIP).forEach { (text, expected) ->
            val opened = open(2)
            val type = opened.dialog.dialogPane.buttonTypes.first { it.text == text }
            opened.fx { (opened.dialog.dialogPane.lookupButton(type) as Button).fire() }
            assertEquals(expected, opened.await(), text)
        }
        val cancelled = open(2)
        cancelled.press(ButtonType.CANCEL)
        assertEquals(ExportCollision.CANCEL, cancelled.await())
    }
}
