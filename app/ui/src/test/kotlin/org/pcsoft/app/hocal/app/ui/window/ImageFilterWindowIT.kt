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

import javafx.event.EventHandler
import javafx.geometry.Orientation
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.Label
import javafx.scene.control.Separator
import javafx.scene.control.Slider
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.image.WritableImage
import javafx.scene.layout.StackPane
import javafx.stage.Modality
import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.MediaTestData.fx
import org.pcsoft.app.hocal.app.ui.component.provider.editor.BlackWhiteFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.NegativeFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.compute
import org.pcsoft.app.hocal.app.ui.util.doubleClickCaption
import org.pcsoft.app.hocal.model.project.history.BlackWhiteFilterSettings
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ResourceBundle

/**
 * Integration test of the tool window of an image filter, opened over an owner and operated on its real controls. The
 * filters run on the processor.
 */
@ExtendWith(ApplicationExtension::class)
class ImageFilterWindowIT {

    private lateinit var owner: Stage
    private lateinit var window: ImageFilterWindow

    private val bundle = ResourceBundle.getBundle("messages/bundle")
    private val requests = mutableListOf<ImageEditRequest>()

    /**
     * Shows the owner of the windows.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        owner = stage
        stage.scene = Scene(StackPane(), 800.0, 600.0)
        stage.x = 100.0
        stage.y = 80.0
        stage.show()
    }

    /** Closes the window of the test. */
    @AfterEach
    fun closeWindow() = fx { if (::window.isInitialized) window.hide() }

    /**
     * Use case: the window names the filter, has a fixed size, is modal for its owner and appears over the middle of it.
     */
    @Test
    fun opensOverItsOwner() {
        open(NegativeFilter)

        assertEquals("${bundle.getString(NegativeFilter.textKey)} - Hocal AI", window.title)
        assertEquals(720.0 to 480.0, window.width to window.height)
        assertFalse(window.isResizable)
        assertEquals(Modality.WINDOW_MODAL, window.modality)
        assertEquals(owner.x + (owner.width - window.width) / 2, window.x, 1.0)
        assertEquals(owner.y + (owner.height - window.height) / 2, window.y, 1.0)
    }

    /**
     * Use case: the window can only be closed. The caption bar has no button but "close", a double click on it does not
     * maximize, and the size stays.
     */
    @Test
    fun canOnlyBeClosed(robot: FxRobot) {
        open(NegativeFilter)
        node("pnlRoot")
        val root = window.scene.root

        assertTrue(root.lookup(".chrome-button.close").isVisible)
        assertNull(root.lookup(".chrome-button.minimize"))
        assertNull(root.lookup(".chrome-button.max-restore"))
        assertFalse(window.isResizable)

        robot.doubleClickCaption(window)

        assertFalse(window.isMaximized)
        assertEquals(720.0 to 480.0, window.width to window.height)
    }

    /**
     * Use case: the preview is a small copy of the picture with the filter; the picture itself stays. A filter without
     * settings says so.
     */
    @Test
    fun showsASmallPreviewOfTheFilter() {
        val picture = picture()

        open(NegativeFilter, picture)

        val preview = preview()
        assertEquals(400.0 to 300.0, preview.width to preview.height)
        assertEquals(0xFF9F9F9F.toInt(), preview.pixelReader.getArgb(0, 0))
        assertEquals(0xFF606060.toInt(), picture.pixelReader.getArgb(0, 0))
        assertTrue(node("lblNoSettings").isVisible)
        assertEquals(bundle.getString("window.imageFilter.noSettings"), text("lblNoSettings"))
    }

    /**
     * Use case: the settings stand right of the preview; changing them changes the preview only and asks for nothing.
     */
    @Test
    fun settingsChangeThePreviewOnly() {
        val picture = picture()
        open(BlackWhiteFilter, picture)
        assertFalse(node("lblNoSettings").isVisible)
        val slider = node("sldThreshold")
        val box = node("imgPreview")
        assertTrue(bounds(slider).minX >= bounds(box).maxX)
        assertEquals(0xFF000000.toInt(), preview().pixelReader.getArgb(0, 0))

        fx { (slider as Slider).value = 0.2 }
        assertEquals(0xFFFFFFFF.toInt(), preview().pixelReader.getArgb(0, 0))

        val inverted = node("chkInverted") as CheckBox
        fx { inverted.fire() }
        assertEquals(0xFF000000.toInt(), preview().pixelReader.getArgb(0, 0))

        assertEquals(0xFF606060.toInt(), picture.pixelReader.getArgb(0, 0))
        assertTrue(requests.isEmpty())
    }

    /** Use case: a vertical separator stands between the preview and the settings. */
    @Test
    fun separatorStandsBetweenPreviewAndSettings() {
        open(BlackWhiteFilter)

        val separator = node("sepSettings") as Separator

        assertEquals(Orientation.VERTICAL, separator.orientation)
        assertTrue(bounds(separator).minX >= bounds(node("pnlPreview")).maxX)
        assertTrue(bounds(separator).maxX <= bounds(node("sldThreshold")).minX)
        assertTrue(bounds(separator).height >= bounds(node("pnlPreview")).height)
    }

    /**
     * Use case: "Apply" asks for the filter with the chosen settings for the whole picture and closes the window.
     */
    @Test
    fun applyReportsTheChosenSettingsAndCloses() {
        val picture = picture()
        open(BlackWhiteFilter, picture)
        val threshold = node("sldThreshold") as Slider
        fx { threshold.value = 0.2 }

        fx { button("btnApply").fire() }

        assertFalse(window.isShowing)
        val edit = requests.single().compute(picture)
        assertEquals(bundle.getString(BlackWhiteFilter.textKey), edit.name)
        assertEquals(FilterEntryData(BlackWhiteFilterSettings(threshold = 0.2)), edit.data)
        assertEquals(800.0, edit.image.width)
        assertEquals(0xFFFFFFFF.toInt(), edit.image.pixelReader.getArgb(0, 0))
    }

    /** Use case: "Cancel" closes the window and asks for nothing. */
    @Test
    fun cancelClosesWithoutARequest() {
        open(NegativeFilter)

        fx { button("btnCancel").fire() }

        assertFalse(window.isShowing)
        assertTrue(requests.isEmpty())
    }

    /**
     * Use case: below a separator, at the right, stand "Apply" and then "Cancel"; Enter and Escape press them.
     */
    @Test
    fun buttonsStandBelowAtTheRight() {
        open(NegativeFilter)
        val apply = button("btnApply")
        val cancel = button("btnCancel")

        assertEquals(bundle.getString("window.imageFilter.action.apply"), apply.text)
        assertEquals(bundle.getString("window.imageFilter.action.cancel"), cancel.text)
        assertTrue(apply.isDefaultButton)
        assertTrue(cancel.isCancelButton)
        assertTrue(bounds(cancel).minX > bounds(apply).maxX)
        assertTrue(bounds(apply).minY > bounds(node("imgPreview")).maxY)
        assertTrue(bounds(cancel).maxY <= window.scene.height)
        assertTrue(window.scene.width - bounds(cancel).maxX < 40.0)
    }

    /**
     * Use case: without a picture, or while it must not be changed, nothing can be applied; the preview follows a new
     * picture.
     */
    @Test
    fun applyNeedsAPictureThatMayBeChanged() {
        open(NegativeFilter, null)
        assertNull(shownPreview())
        assertTrue(button("btnApply").isDisabled)

        fx { window.image = picture() }
        val first = preview()
        assertFalse(button("btnApply").isDisabled)

        fx { window.isEditingLocked = true }
        assertTrue(button("btnApply").isDisabled)

        fx { window.image = picture() }
        assertNotSame(first, preview())
    }

    private fun open(filter: ImageFilter<*>, picture: Image? = picture()) = fx {
        window = ImageFilterWindow(FilterRuntime(null))
        window.initOwner(owner)
        window.filter = filter
        window.image = picture
        window.onApply = EventHandler { requests.add(it.request) }
        window.show()
    }

    private fun node(id: String): Node {
        lateinit var found: Node
        fx {
            window.scene.root.applyCss()
            window.scene.root.layout()
            found = checkNotNull(window.scene.lookup("#$id")) { "No element with the id $id" }
        }
        return found
    }

    private fun button(id: String) = window.scene.lookup("#$id") as Button

    private fun text(id: String) = (node(id) as Label).text

    private fun bounds(node: Node) = node.localToScene(node.boundsInLocal)

    private fun preview(): Image = checkNotNull(shownPreview()) { "There is no preview" }

    private fun shownPreview(): Image? = (node("imgPreview") as ImageView).image

    // A large dark grey picture, so that the preview is smaller than it.
    private fun picture(): Image = WritableImage(800, 600).also {
        for (x in 0 until 800) for (y in 0 until 600) it.pixelWriter.setArgb(x, y, 0xFF606060.toInt())
    }
}
