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

import javafx.application.Platform
import javafx.event.Event
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.Slider
import javafx.scene.control.TextField
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.Pane
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.StageStyle
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.AppearanceSettings
import org.pcsoft.app.hocal.app.data.GeneralSettings
import org.pcsoft.app.hocal.app.data.ImageEditorSettings
import org.pcsoft.app.hocal.app.data.Settings
import org.pcsoft.app.hocal.app.data.SettingsStore
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.util.doubleClickCaption
import org.pcsoft.framework.panelium.chrome.ChromePane
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.CountDownLatch

/**
 * Integration test of the window of the settings: what it shows, what OK takes over and writes, and that every other way
 * out of it changes nothing.
 */
@ExtendWith(ApplicationExtension::class)
class SettingsWindowIT {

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

    private lateinit var owner: Stage
    private lateinit var window: SettingsWindow
    private lateinit var directory: Path

    private val settingsFile: Path get() = directory.resolve("settings.yaml")

    /**
     * Loads a settings file with values of its own and one recent file per list, and shows the window over an owner.
     *
     * @param stage the stage the test framework provides; it is the owner of the window
     */
    @Start
    fun start(stage: Stage) {
        directory = Files.createTempDirectory("hocal-settings-window-it")
        SettingsStore(settingsFile).save(
            Settings(
                GeneralSettings(listOf(project("opened")), listOf(project("saved")), 7),
                AppearanceSettings(0.9, 1.4, 45),
                ImageEditorSettings(0.25),
            ),
        )
        AppSettings.load(settingsFile)
        owner = stage
        owner.scene = Scene(Pane(), 800.0, 600.0)
        owner.x = 100.0
        owner.y = 50.0
        owner.show()
        window = shownWindow()
    }

    /** Closes the window of the test. */
    @AfterEach
    fun closeWindow() {
        fx { window.hide() }
    }

    private fun project(name: String): String = directory.resolve("$name.hai").toAbsolutePath().normalize().toString()

    private fun shownWindow(): SettingsWindow = SettingsWindow().also {
        it.initOwner(owner)
        it.show()
    }

    private fun reopen() {
        fx {
            window.hide()
            window = shownWindow()
        }
    }

    private fun <T> fx(action: () -> T): T {
        var result: Result<T>? = null
        val done = CountDownLatch(1)
        Platform.runLater {
            result = runCatching(action)
            done.countDown()
        }
        done.await()
        WaitForAsyncUtils.waitForFxEvents()
        return result!!.getOrThrow()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Node> node(id: String): T = window.scene.lookup("#$id") as T

    private fun field(): TextField = node("txtMaxOpenRecent")

    private fun categories(): ListView<Label> = node("lstCategory")

    private fun slider(id: String): Slider = node(id)

    private fun text(id: String): String = node<Label>(id).text

    private fun button(id: String): Button = node(id)

    private fun click(id: String) {
        fx { button(id).fire() }
    }

    private fun type(text: String) {
        fx {
            field().selectAll()
            field().replaceSelection(text)
        }
    }

    private fun press(id: String, code: KeyCode) {
        fx {
            val target = node<Node>(id)
            target.requestFocus()
            Event.fireEvent(target, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false))
        }
    }

    private fun changeEverything() {
        type("3")
        fx {
            slider("sldTileScale").value = 125.0
            slider("sldHoverZoom").value = 150.0
            slider("sldHistoryRefresh").value = 60.0
            slider("sldZoomStep").value = 40.0
        }
        click("btnClearRecent")
    }

    private fun assertNothingChanged(content: ByteArray) {
        assertFalse(window.isShowing)
        assertEquals(7, AppSettings.maxOpenRecentProperty.get())
        assertEquals(0.9, AppSettings.tileScaleProperty.get())
        assertEquals(1.4, AppSettings.hoverZoomProperty.get())
        assertEquals(45, AppSettings.historyRefreshSecondsProperty.get())
        assertEquals(0.25, AppSettings.imageEditorZoomStepProperty.get())
        assertEquals(1, AppSettings.recentlySaved.size)
        assertArrayEquals(content, Files.readAllBytes(settingsFile))
    }

    /**
     * Use case: the window has the frame of the application, is modal, with title and icon, centered over its owner; its
     * caption bar offers the close button only.
     */
    @Test
    fun windowIsAModalWindowCenteredOverItsOwner() {
        fx { window.scene.root.applyCss() }
        assertTrue(window.scene.root is ChromePane)
        assertTrue(window.scene.root.lookup(".chrome-button.close").isVisible)
        assertNull(window.scene.root.lookup(".chrome-button.minimize"))
        assertNull(window.scene.root.lookup(".chrome-button.max-restore"))
        assertEquals("Settings", window.title)
        assertEquals(StageStyle.TRANSPARENT, window.style)
        assertEquals(Modality.WINDOW_MODAL, window.modality)
        assertTrue(window.isResizable)
        assertEquals(664.0, window.width, 0.5)
        assertEquals(478.0, window.height, 0.5)
        assertFalse(window.icons.isEmpty())
        assertEquals(owner.x + (owner.width - window.width) / 2, window.x, 1.0)
        assertEquals(owner.y + (owner.height - window.height) / 2, window.y, 1.0)
    }

    /** Use case: the user enlarges the window; its content follows, and it cannot get smaller than it started. */
    @Test
    fun canBeResizedButNotBelowItsStartSize() {
        val contentWidth = fx { window.scene.root.layout(); node<Node>("pnlRoot").boundsInParent.width }

        fx { window.width = 800.0 }
        val widened = fx { window.scene.root.layout(); node<Node>("pnlRoot").boundsInParent.width }

        assertEquals(664.0, window.minWidth)
        assertEquals(478.0, window.minHeight)
        assertEquals(contentWidth + 136.0, widened, 1.0)
    }

    /** Use case: a double click on the caption bar does not maximize the window, although it can be resized. */
    @Test
    fun aDoubleClickOnTheCaptionBarDoesNotMaximize(robot: FxRobot) {
        robot.doubleClickCaption(window)

        assertFalse(window.isMaximized)
        assertEquals(664.0, window.width, 0.5)
        assertEquals(478.0, window.height, 0.5)
    }

    /** Use case: the user opens the window and sees the stored values. */
    @Test
    fun showsTheStoredValues() {
        assertEquals("7", field().text)
        assertEquals(90.0, slider("sldTileScale").value, 0.001)
        assertEquals(140.0, slider("sldHoverZoom").value, 0.001)
        assertEquals("90%", text("lblTileScale"))
        assertEquals("140%", text("lblHoverZoom"))
        assertEquals(45.0, slider("sldHistoryRefresh").value, 0.001)
        assertEquals("45 s", text("lblHistoryRefresh"))
        assertEquals(25.0, slider("sldZoomStep").value, 0.001)
        assertEquals("25%", text("lblZoomStep"))
        assertFalse(button("btnOk").isDisabled)
    }

    /** Use case: "General" is selected at first; choosing another category shows its content instead. */
    @Test
    fun selectedCategoryDecidesTheContent() {
        assertEquals(listOf("General", "Appearance", "Image Editor"), categories().items.map { it.text })
        assertEquals(0, categories().selectionModel.selectedIndex)
        assertTrue(node<Node>("pnlGeneral").isVisible)
        assertFalse(node<Node>("pnlAppearance").isVisible)
        assertFalse(node<Node>("pnlImageEditor").isVisible)

        fx { categories().selectionModel.select(1) }

        assertFalse(node<Node>("pnlGeneral").isVisible)
        assertTrue(node<Node>("pnlAppearance").isVisible)
        assertFalse(node<Node>("pnlImageEditor").isVisible)

        fx { categories().selectionModel.select(2) }

        assertFalse(node<Node>("pnlAppearance").isVisible)
        assertTrue(node<Node>("pnlImageEditor").isVisible)
    }

    /** Use case: the user deselects the category with Ctrl+click; the content shown last stays. */
    @Test
    fun deselectingTheCategoryKeepsTheContent() {
        fx { categories().selectionModel.select(1) }

        fx { categories().selectionModel.clearSelection() }

        assertTrue(node<Node>("pnlAppearance").isVisible)
        assertFalse(node<Node>("pnlGeneral").isVisible)
    }

    /** Use case: the value beside a slider follows the slider, from its smallest to its largest value. */
    @Test
    fun valueBesideASliderFollowsIt() {
        fx {
            slider("sldTileScale").value = slider("sldTileScale").min
            slider("sldHoverZoom").value = slider("sldHoverZoom").max
        }
        assertEquals("75%", text("lblTileScale"))
        assertEquals("150%", text("lblHoverZoom"))

        fx {
            slider("sldTileScale").value = slider("sldTileScale").max
            slider("sldHoverZoom").value = slider("sldHoverZoom").min
        }
        assertEquals("125%", text("lblTileScale"))
        assertEquals("100%", text("lblHoverZoom"))
    }

    /** Use case: the sliders move in steps of five percent. */
    @Test
    fun slidersMoveInStepsOfFivePercent() {
        fx {
            slider("sldTileScale").increment()
            slider("sldHoverZoom").decrement()
        }

        assertEquals(95.0, slider("sldTileScale").value, 0.001)
        assertEquals(135.0, slider("sldHoverZoom").value, 0.001)
    }

    /** Use case: the interval of the history is set from ten seconds to a minute, in steps of five seconds. */
    @Test
    fun historyRefreshGoesFromTenToSixtySeconds() {
        fx { slider("sldHistoryRefresh").value = slider("sldHistoryRefresh").min }
        assertEquals("10 s", text("lblHistoryRefresh"))

        fx { slider("sldHistoryRefresh").increment() }
        assertEquals("15 s", text("lblHistoryRefresh"))

        fx { slider("sldHistoryRefresh").value = slider("sldHistoryRefresh").max }
        assertEquals("60 s", text("lblHistoryRefresh"))
    }

    /** Use case: the step of the zoom in the image editor is set from five to fifty percent, in steps of five percent. */
    @Test
    fun zoomStepGoesFromFiveToFiftyPercent() {
        fx { slider("sldZoomStep").value = slider("sldZoomStep").min }
        assertEquals("5%", text("lblZoomStep"))

        fx { slider("sldZoomStep").increment() }
        assertEquals("10%", text("lblZoomStep"))

        fx { slider("sldZoomStep").value = slider("sldZoomStep").max }
        assertEquals("50%", text("lblZoomStep"))
    }

    /** Use case: OK takes all values over at once, writes them and closes; before OK nothing changes. */
    @Test
    fun okTakesOverAndWritesAllValues() {
        val content = Files.readAllBytes(settingsFile)
        changeEverything()
        fx { slider("sldTileScale").value = 110.0 }
        assertEquals(0.9, AppSettings.tileScaleProperty.get())
        assertArrayEquals(content, Files.readAllBytes(settingsFile))

        click("btnOk")

        assertFalse(window.isShowing)
        assertEquals(3, AppSettings.maxOpenRecentProperty.get())
        assertEquals(1.1, AppSettings.tileScaleProperty.get())
        assertEquals(1.5, AppSettings.hoverZoomProperty.get())
        assertEquals(60, AppSettings.historyRefreshSecondsProperty.get())
        assertEquals(0.4, AppSettings.imageEditorZoomStepProperty.get())
        val stored = SettingsStore(settingsFile).load()
        assertEquals(GeneralSettings(emptyList(), emptyList(), 3), stored.general)
        assertEquals(AppearanceSettings(1.1, 1.5, 60), stored.appearance)
        assertEquals(ImageEditorSettings(0.4), stored.imageEditor)
    }

    /** Use case: "Cancel" drops all changes, the wish to clear the recent files included. */
    @Test
    fun cancelChangesNothing() {
        val content = Files.readAllBytes(settingsFile)
        changeEverything()

        click("btnCancel")

        assertNothingChanged(content)
    }

    /** Use case: the close button of the window drops all changes. */
    @Test
    fun closeButtonChangesNothing() {
        val content = Files.readAllBytes(settingsFile)
        changeEverything()

        fx { window.close() }

        assertNothingChanged(content)
    }

    /** Use case: Escape drops all changes, whether the list, the text field or a slider has the focus. */
    @Test
    fun escapeChangesNothing() {
        val content = Files.readAllBytes(settingsFile)
        listOf("lstCategory", "txtMaxOpenRecent", "sldTileScale").forEach { focused ->
            reopen()
            changeEverything()

            press(focused, KeyCode.ESCAPE)

            assertNothingChanged(content)
        }
    }

    /** Use case: Enter presses OK, whether the list, the text field or a slider has the focus. */
    @Test
    fun enterPressesOk() {
        listOf("lstCategory", "txtMaxOpenRecent", "sldTileScale").forEachIndexed { index, focused ->
            reopen()
            type("${index + 1}")

            press(focused, KeyCode.ENTER)

            assertFalse(window.isShowing, focused)
            assertEquals(index + 1, AppSettings.maxOpenRecentProperty.get(), focused)
        }
    }

    /** Use case: the field of the maximum takes digits only; letters, a minus sign and a decimal point are refused. */
    @Test
    fun fieldTakesDigitsOnly() {
        listOf("abc", "-1", "1.5", " 2").forEach { refused ->
            type(refused)
            assertEquals("7", field().text, refused)
        }

        type("12")

        assertEquals("12", field().text)
    }

    /** Use case: an empty field or a number that is too large locks OK, also for Enter. */
    @Test
    fun emptyOrTooLargeNumberLocksOk() {
        listOf("", "99999999999").forEach { unusable ->
            type(unusable)
            assertTrue(button("btnOk").isDisabled, unusable)

            press("txtMaxOpenRecent", KeyCode.ENTER)
            press("lstCategory", KeyCode.ENTER)

            assertTrue(window.isShowing, unusable)
            assertEquals(7, AppSettings.maxOpenRecentProperty.get(), unusable)
        }

        type("${Int.MAX_VALUE}")

        assertFalse(button("btnOk").isDisabled)
    }

    /** Use case: a maximum of 0 is allowed; it remembers no file any more. */
    @Test
    fun maximumOfZeroForgetsTheRecentFiles() {
        type("0")

        click("btnOk")

        assertEquals(GeneralSettings(emptyList(), emptyList(), 0), SettingsStore(settingsFile).load().general)
    }

    /** Use case: clearing the recent files is only remembered, shown by a hint, and carried out with OK. */
    @Test
    fun clearingTheRecentFilesHappensWithOk() {
        assertFalse(button("btnClearRecent").isDisabled)
        assertFalse(node<Node>("lblClearRecentHint").isVisible)

        click("btnClearRecent")

        assertTrue(button("btnClearRecent").isDisabled)
        assertTrue(node<Node>("lblClearRecentHint").isVisible)
        assertEquals(1, AppSettings.openRecent.size)
        assertEquals(1, AppSettings.recentlySaved.size)

        click("btnOk")

        assertEquals(GeneralSettings(emptyList(), emptyList(), 7), SettingsStore(settingsFile).load().general)
    }

    /** Use case: there is no recent file, so there is nothing to clear. */
    @Test
    fun nothingToClearWithoutRecentFiles() {
        fx { AppSettings.apply(clearRecent = true) }
        reopen()

        assertTrue(button("btnClearRecent").isDisabled)
        assertFalse(node<Node>("lblClearRecentHint").isVisible)
    }

    /** Use case: both lists show the stored modes by their names and offer all three. */
    @Test
    fun videoPreviewListsShowTheStoredModes() {
        val gallery = node<ComboBox<VideoPreviewMode>>("cmbGalleryVideo")
        val history = node<ComboBox<VideoPreviewMode>>("cmbHistoryVideo")

        assertEquals(VideoPreviewMode.HOVER, gallery.value)
        assertEquals(VideoPreviewMode.HOVER, history.value)
        assertEquals(
            listOf("Never animate", "Animate on mouse over", "Always animate"),
            fx { gallery.items.map(gallery.converter::toString) },
        )
        assertEquals(VideoPreviewMode.entries, history.items.toList())
    }

    /** Use case: OK takes over the chosen modes and writes them; the window shows them when it is opened again. */
    @Test
    fun okTakesOverTheVideoPreviews() {
        fx {
            node<ComboBox<VideoPreviewMode>>("cmbGalleryVideo").value = VideoPreviewMode.ALWAYS
            node<ComboBox<VideoPreviewMode>>("cmbHistoryVideo").value = VideoPreviewMode.NEVER
        }
        fx { node<Button>("btnOk").fire() }

        assertEquals(VideoPreviewMode.ALWAYS, AppSettings.galleryVideoPreviewProperty.get())
        assertEquals(VideoPreviewMode.NEVER, AppSettings.historyVideoPreviewProperty.get())
        val stored = SettingsStore(settingsFile).load().appearance
        assertEquals(VideoPreviewMode.ALWAYS, stored.galleryVideoPreview)
        assertEquals(VideoPreviewMode.NEVER, stored.historyVideoPreview)
        reopen()
        assertEquals(VideoPreviewMode.ALWAYS, node<ComboBox<VideoPreviewMode>>("cmbGalleryVideo").value)
        assertEquals(VideoPreviewMode.NEVER, node<ComboBox<VideoPreviewMode>>("cmbHistoryVideo").value)
    }

    /** Use case: Cancel leaves the modes as they were. */
    @Test
    fun cancelKeepsTheVideoPreviews() {
        fx { node<ComboBox<VideoPreviewMode>>("cmbGalleryVideo").value = VideoPreviewMode.NEVER }
        fx { node<Button>("btnCancel").fire() }

        assertEquals(VideoPreviewMode.HOVER, AppSettings.galleryVideoPreviewProperty.get())
        assertEquals(VideoPreviewMode.HOVER, SettingsStore(settingsFile).load().appearance.galleryVideoPreview)
    }
}
