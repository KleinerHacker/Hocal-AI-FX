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

package org.pcsoft.app.hocal.app.ui.window

import javafx.event.Event
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TableView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Stage
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.fx
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import org.pcsoft.app.hocal.fx.model.TypeStatistics
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.Locale

/** Integration test of the window of the folder properties, shown on the headless toolkit. */
@ExtendWith(ApplicationExtension::class)
class FolderPropertiesWindowIT {

    companion object {
        private var previousLocale: Locale = Locale.getDefault()

        /** Fixes the default locale to English before the first window is built. */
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

    private lateinit var window: FolderPropertiesWindow

    private val statistics = FolderStatistics(
        folderCount = 2,
        mediaCount = 3,
        versionCount = 5,
        currentSize = 1536,
        totalSize = 3 * 1024 * 1024,
        currentTypes = listOf(TypeStatistics("jpg", 1, 512), TypeStatistics("png", 2, 1024)),
        versionTypes = listOf(TypeStatistics("png", 5, 3 * 1024 * 1024)),
    )

    /** Shows the window with fixed statistics. */
    @Start
    fun start(stage: Stage) {
        stage.show()
        window = FolderPropertiesWindow()
        window.initOwner(stage)
        window.nameProperty().set("Images")
        window.statisticsProperty().set(statistics)
        window.show()
    }

    private fun text(id: String): String = (window.scene.lookup("#$id") as Label).text

    @Suppress("UNCHECKED_CAST")
    private fun rows(id: String): List<List<String>> {
        val table = window.scene.lookup("#$id") as TableView<TypeStatistics>
        return table.items.indices.map { row -> table.columns.map { it.getCellData(row).toString() } }
    }

    /**
     * Use case: the window names the folder in its title, has a fixed size and counts the folders and media.
     */
    @Test
    fun showsNameAndCounts() {
        assertEquals("Properties - Images", window.title)
        assertFalse(window.isResizable)
        assertEquals(420.0, window.width)
        assertEquals("2", text("lblFolders"))
        assertEquals("3", text("lblMedia"))
    }

    /**
     * Use case: the tab of the current versions shows their rough size and each type.
     */
    @Test
    fun showsTheCurrentVersions() {
        assertEquals("≈ 1.5 KB", text("lblCurrentSize"))
        assertEquals(listOf(listOf("JPG", "1", "512 B"), listOf("PNG", "2", "≈ 1.0 KB")), rows("tblCurrent"))
    }

    /**
     * Use case: the tab of all versions shows their number, rough size and each type.
     */
    @Test
    fun showsAllVersions() {
        assertEquals("5", text("lblVersions"))
        assertEquals("≈ 3.0 MB", text("lblTotalSize"))
        assertEquals(listOf(listOf("PNG", "5", "≈ 3.0 MB")), rows("tblVersions"))
    }

    /**
     * Use case: the button "Close" closes the window.
     */
    @Test
    fun closeButtonCloses() {
        fx { (window.scene.lookup("#btnClose") as Button).fire() }

        assertFalse(window.isShowing)
    }

    /**
     * Use case: Escape closes the window.
     */
    @Test
    fun escapeCloses() {
        assertTrue(window.isShowing)

        fx {
            Event.fireEvent(
                window.scene.root,
                KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false),
            )
        }

        assertFalse(window.isShowing)
    }
}
