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

package org.pcsoft.app.hocal.app.ui.window

import javafx.event.Event
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.TabPane
import javafx.scene.control.TableCell
import javafx.scene.control.TableView
import javafx.scene.image.ImageView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.StageStyle
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.util.doubleClickCaption
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import org.pcsoft.app.hocal.fx.model.MediaCategory
import org.pcsoft.app.hocal.fx.model.TypeStatistics
import org.pcsoft.framework.panelium.chrome.ChromePane
import org.testfx.api.FxRobot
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
        currentTypes = listOf(TypeStatistics(MediaCategory.IMAGE, 2, 1024), TypeStatistics(MediaCategory.AUDIO, 1, 512)),
        versionTypes = listOf(
            TypeStatistics(MediaCategory.IMAGE, 2, 1024),
            TypeStatistics(MediaCategory.VIDEO, 1, 3 * 1024 * 1024),
            TypeStatistics(MediaCategory.AUDIO, 1, 512),
            TypeStatistics(MediaCategory.OTHER, 1, 100),
        ),
    )

    /** Shows the window with fixed statistics. */
    @Start
    fun start(stage: Stage) {
        stage.show()
        window = FolderPropertiesWindow()
        window.initOwner(stage)
        window.nameProperty.set("Images")
        window.statisticsProperty.set(statistics)
        window.show()
    }

    private fun text(id: String): String = (window.scene.lookup("#$id") as Label).text

    @Suppress("UNCHECKED_CAST")
    private fun rows(id: String): List<List<String>> {
        val table = window.scene.lookup("#$id") as TableView<TypeStatistics>
        return table.items.indices.map { row -> table.columns.map { it.getCellData(row).toString() } }
    }

    // What the cells of the type column of a table read: their text and whether they carry an icon.
    private fun typeCells(id: String): List<Pair<String, Boolean>> {
        var cells: List<Pair<String, Boolean>> = emptyList()
        fx {
            window.scene.root.applyCss()
            window.scene.root.layout()
            cells = window.scene.lookup("#$id").lookupAll(".table-cell")
                .filterIsInstance<TableCell<*, *>>()
                .filter { it.item is MediaCategory }
                .sortedBy { it.tableRow.index }
                .map { it.text to ((it.graphic as? ImageView)?.image != null) }
        }
        return cells
    }

    /**
     * Use case: the window has the frame of the application, modal and of a fixed size, so it offers the close button
     * only.
     */
    @Test
    fun hasTheFrameOfTheApplication() {
        fx { window.scene.root.applyCss() }

        assertTrue(window.scene.root is ChromePane)
        assertEquals(StageStyle.TRANSPARENT, window.style)
        assertEquals(Modality.WINDOW_MODAL, window.modality)
        assertTrue(window.scene.root.lookup(".chrome-button.close").isVisible)
        assertFalse(window.scene.root.lookup(".chrome-button.minimize").isVisible)
        assertFalse(window.scene.root.lookup(".chrome-button.max-restore").isVisible)
    }

    /**
     * Use case: the window can only be closed. A double click on the caption bar or a maximized or minimized state asked
     * for in another way changes nothing.
     */
    @Test
    fun canOnlyBeClosed(robot: FxRobot) {
        robot.doubleClickCaption(window)
        fx { window.isMaximized = true }
        fx { window.isIconified = true }

        assertFalse(window.isMaximized)
        assertFalse(window.isIconified)
        assertEquals(444.0, window.width)
        assertEquals(458.0, window.height)
    }

    /**
     * Use case: the window names the folder in its title, has a fixed size and counts the folders and media.
     */
    @Test
    fun showsNameAndCounts() {
        assertEquals("Properties - Images", window.title)
        assertFalse(window.isResizable)
        assertEquals(444.0, window.width)
        assertEquals(458.0, window.height)
        assertEquals("2", text("lblFolders"))
        assertEquals("3", text("lblMedia"))
    }

    /**
     * Use case: the tab of the current versions shows their rough size and each kind of media with icon and name.
     */
    @Test
    fun showsTheCurrentVersions() {
        assertEquals("≈ 1.5 KB", text("lblCurrentSize"))
        assertEquals(listOf(listOf("IMAGE", "2", "≈ 1.0 KB"), listOf("AUDIO", "1", "512 B")), rows("tblCurrent"))
        assertEquals(listOf("Image" to true, "Audio" to true), typeCells("tblCurrent"))
    }

    /**
     * Use case: the tab of all versions shows their number, rough size and each kind of media with icon and name.
     */
    @Test
    fun showsAllVersions() {
        assertEquals("5", text("lblVersions"))
        assertEquals("≈ 3.0 MB", text("lblTotalSize"))
        fx { (window.scene.lookup("#pnlTabs") as TabPane).selectionModel.select(1) }
        assertEquals(listOf("IMAGE", "VIDEO", "AUDIO", "OTHER"), rows("tblVersions").map { it[0] })
        assertEquals(
            listOf("Image" to true, "Video" to true, "Audio" to true, "Other" to true),
            typeCells("tblVersions"),
        )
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
