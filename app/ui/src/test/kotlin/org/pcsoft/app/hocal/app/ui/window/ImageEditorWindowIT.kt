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
import javafx.event.EventType
import javafx.geometry.Point2D
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.SplitPane
import javafx.scene.control.ToggleButton
import javafx.scene.image.ImageView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.input.ScrollEvent
import javafx.scene.layout.FlowPane
import javafx.scene.layout.Pane
import javafx.scene.paint.Color
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window
import javafx.util.Duration
import org.controlsfx.control.PopOver
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.ImageEditorWindowDividers
import org.pcsoft.app.hocal.app.data.ImageEditorWindowGroups
import org.pcsoft.app.hocal.app.data.ImageEditorWindowStatus
import org.pcsoft.app.hocal.app.data.ImageEditorWindowTabs
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.component.ImageFilterButton
import org.pcsoft.app.hocal.app.ui.component.ImageFilterPanel
import org.pcsoft.app.hocal.app.ui.component.ImageHistoryPanel
import org.pcsoft.app.hocal.app.ui.component.ImageToolPanel
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.ZoomImageView
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.framework.panelium.chrome.MenuChromePane
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.text.MessageFormat
import java.util.ResourceBundle
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Integration tests of [ImageEditorWindow]: the window of one medium with its components, used as the user does. The
 * medium is a red picture of 200 x 100 pixels.
 */
@ExtendWith(ApplicationExtension::class)
class ImageEditorWindowIT {
    private val bundle = ResourceBundle.getBundle("messages/bundle")

    private lateinit var directory: Path
    private lateinit var medium: ProjectMediaModel
    private lateinit var window: ImageEditorWindow
    private var anchor: Stage? = null

    // A status file of the test, so that the state of the user neither shows nor changes.
    private val statusFile: Path get() = directory.resolve("status.yaml")

    private val remembered = ImageEditorWindowStatus(
        bounds = WindowBounds(25.0, 35.0, 1000.0, 700.0),
        dividers = ImageEditorWindowDividers(0.2, 0.7, 0.4),
        tabs = ImageEditorWindowTabs(ImageEditorWindowTabs.AI),
        zoom = 1.5,
        groups = ImageEditorWindowGroups(tools = "", filters = ""),
    )

    /** Imports the pictures into an empty project and loads the default settings. */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-editor-window-it")
        AppSettings.load(directory.resolve("settings.yaml"))
        val picture = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB)
        picture.createGraphics().apply {
            color = java.awt.Color.RED
            fillRect(0, 0, WIDTH, HEIGHT)
            dispose()
        }
        val file = directory.resolve("Sunset.png")
        check(ImageIO.write(picture, "png", file.toFile()))
        // The start of the file is that of a picture, so it is imported, but it cannot be decoded.
        val broken = Files.write(directory.resolve("broken.png"), Files.readAllBytes(file).copyOf(40))
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(file, broken))
        medium = ProjectManager.projectProperty.mediaModels[0]
    }

    /** Closes the windows and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun resetProject() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        awaitEdits()
        fx {
            if (::window.isInitialized) window.hide()
            anchor?.hide()
            ProjectManager.reset()
        }
    }

    /**
     * Use case: the window opens for a medium. It has its default size, can be resized down to its minimum size, shows
     * the application icons, the three sides and the picture of the medium.
     */
    @Test
    fun opensWithAllSidesAndDefaultSizes() {
        open()

        assertEquals(1200.0, window.width)
        assertEquals(800.0, window.height)
        assertEquals(900.0, window.minWidth)
        assertEquals(600.0, window.minHeight)
        assertTrue(window.isResizable)
        assertEquals(HocalIcons.appSizes.size, window.icons.size)
        listOf("barLeft", "pnlTools", "imgView", "pnlFilters", "pnlHistory", "barRightTop", "barRightBottom")
            .forEach { assertTrue(node(it).isVisible, it) }
        assertEquals(WIDTH.toDouble() to HEIGHT.toDouble(), shownSize())
        assertEquals(1, historySize())
        val sides = (node("pnlSplit") as SplitPane).dividerPositions
        assertEquals(0.13, sides[0], 0.01)
        assertEquals(0.55, (node("pnlRightSplit") as SplitPane).dividerPositions[0], 0.02)
    }

    /**
     * Use case: no width of the right side is remembered: it holds exactly two filter buttons next to each other, and
     * keeps that width when the window is widened.
     */
    @Test
    fun rightSideHoldsTwoFiltersNextToEachOther() {
        open()

        assertTwoFiltersSideBySide()
        fx { window.width = 1500.0 }
        assertTwoFiltersSideBySide()
    }

    /**
     * Use case: the title names the medium and the application and follows a rename of the medium.
     */
    @Test
    fun titleNamesTheMedium() {
        open()
        assertEquals("Sunset - Hocal AI", window.title)

        fx { ProjectManager.renameMedia(medium, "Evening") }

        assertEquals("Evening - Hocal AI", window.title)
    }

    /**
     * Use case: the window stands on its own: it is not modal and has no owner, also when it is centered over another
     * window.
     */
    @Test
    fun isNotModalAndHasNoOwner() {
        open(centered = true)

        assertEquals(Modality.NONE, window.modality)
        assertNull(window.owner)
    }

    /**
     * Use case: the window is placed over the middle of the window it is opened from.
     */
    @Test
    fun isCenteredOverAnotherWindow() {
        open(centered = true)

        val other = anchor!!
        assertEquals(other.x + (other.width - window.width) / 2, window.x, 1.0)
        assertEquals(other.y + (other.height - window.height) / 2, window.y, 1.0)
    }

    /**
     * Use case: the window it is opened from is outside of every screen. The editor window keeps a place it can be
     * reached at.
     */
    @Test
    fun keepsItsPlaceIfTheMiddleOfTheOtherWindowIsUnreachable() {
        fx {
            anchor = Stage().apply {
                x = -20000.0
                y = -20000.0
                width = 400.0
                height = 300.0
            }
            window = ImageEditorWindow(statusFile).also {
                it.media = medium
                it.centerOver(anchor!!)
                it.show()
            }
        }

        assertTrue(window.x > -1000.0)
    }

    /**
     * Use case: each bar always has a selected tab. Choosing the AI tab shows the AI panel instead of the filters, and
     * the filter tab brings them back.
     */
    @Test
    fun tabsSwapTheContent() {
        open()
        assertTrue(tab("barLeft", "tools").isSelected)
        assertTrue(tab("barRightTop", "filters").isSelected)
        assertTrue(tab("barRightBottom", "history").isSelected)
        assertFalse(node("pnlAi").isVisible)

        fx { tab("barRightTop", "ai").fire() }
        assertTrue(node("pnlAi").isVisible)
        assertFalse(node("pnlFilters").isVisible)

        // The selected tab cannot be switched off.
        fx { tab("barRightTop", "ai").fire() }
        assertTrue(tab("barRightTop", "ai").isSelected)

        fx { tab("barRightTop", "filters").fire() }
        assertTrue(node("pnlFilters").isVisible)
        assertFalse(node("pnlAi").isVisible)
    }

    /**
     * Use case: the user drags a region with the crop tool. Everything outside is darkened while dragging; the release
     * cuts the picture to the region and adds one version named after the tool.
     */
    @Test
    fun croppingCutsThePictureAndAddsAVersion() {
        open()

        press(Point2D(20.0, 10.0))
        drag(Point2D(120.0, 60.0))
        assertTrue(overlayShown())
        assertEquals(1, medium.historyModels.size)

        release(Point2D(120.0, 60.0))

        assertFalse(overlayShown())
        assertEquals(2, medium.historyModels.size)
        assertEquals(bundle.getString("component.imageToolPanel.tool.crop"), medium.historyModels.last().name)
        assertEquals(100.0 to 50.0, shownSize())
    }

    /**
     * Use case: a click with the crop tool holds no pixel, so it changes nothing and adds no version.
     */
    @Test
    fun aClickAddsNoVersion() {
        open()

        press(Point2D(20.0, 10.0))
        release(Point2D(20.0, 10.0))

        assertEquals(1, medium.historyModels.size)
    }

    /**
     * Use case: the user applies the negative filter. The shown picture changes and one version named after the filter
     * is added.
     */
    @Test
    fun applyingAFilterChangesThePictureAndAddsAVersion() {
        open()
        assertEquals(Color.RED, shownColor())

        applyNegative()

        assertEquals(Color.CYAN, shownColor())
        assertEquals(2, medium.historyModels.size)
        assertEquals(bundle.getString("component.imageFilterPanel.filter.negative"), medium.historyModels.last().name)
    }

    /**
     * Use case: a click on a filter opens its tool window over the editor, modal for it, with a preview. Until "Apply"
     * nothing changes, and the window goes away with the editor.
     */
    @Test
    fun aFilterOpensItsToolWindow() {
        open()

        fx { negative().fire() }

        val tool = WaitForAsyncUtils.asyncFx(Callable { filterWindow() }).get()
        assertSame(window, tool.owner)
        assertEquals(Modality.WINDOW_MODAL, tool.modality)
        assertEquals(WIDTH.toDouble(), tool.image?.width)
        assertEquals(1, medium.historyModels.size)
        assertEquals(Color.RED, shownColor())

        fx { window.hide() }

        assertFalse(tool.isShowing)
        assertEquals(1, medium.historyModels.size)
    }

    /**
     * Use case: several edits follow each other. Every change of the picture adds exactly one version, the history list
     * shows each of them, newest first, and each edit works on the result of the one before.
     */
    @Test
    fun everyChangeAddsExactlyOneVersion() {
        open()

        applyNegative()
        assertEquals(2, historySize())

        press(Point2D(0.0, 0.0))
        drag(Point2D(50.0, 40.0))
        release(Point2D(50.0, 40.0))
        assertEquals(3, historySize())
        assertEquals(50.0 to 40.0, shownSize())
        assertEquals(Color.CYAN, shownColor())

        applyNegative()
        assertEquals(4, historySize())
        assertEquals(Color.RED, shownColor())

        val names = medium.historyModels.drop(1).map { it.name }
        val negative = bundle.getString("component.imageFilterPanel.filter.negative")
        assertEquals(listOf(negative, bundle.getString("component.imageToolPanel.tool.crop"), negative), names)
    }

    /**
     * Use case: the status bar below names resolution and zoom of the picture and the number of versions and follows
     * zooming, edits and another medium. It warns if there is no GPU acceleration.
     */
    @Test
    fun theStatusBarFollowsTheEditor() {
        open()
        assertEquals("$WIDTH × $HEIGHT", statusText("lblResolution"))
        assertEquals(status("zoom", 100), statusText("lblZoom"))
        assertEquals(status("history", 1), statusText("lblHistory"))
        assertEquals(!FilterRuntime.shared.gpuAvailable, node("lblGpuWarning").isVisible)

        press(Point2D(0.0, 0.0))
        drag(Point2D(50.0, 40.0))
        release(Point2D(50.0, 40.0))
        click("btnZoomIn")

        assertEquals(status("zoom", 110), statusText("lblZoom"))
        assertEquals("50 × 40", statusText("lblResolution"))
        assertEquals(status("history", 2), statusText("lblHistory"))

        fx { window.media = ProjectManager.projectProperty.mediaModels[1] }

        assertEquals("–", statusText("lblResolution"))
        assertEquals(status("history", 1), statusText("lblHistory"))
    }

    /**
     * Use case: a waiting edit of the medium is listed in the status bar, where the user cancels it; no version is
     * added. The running task of nothing in particular is not listed.
     */
    @Test
    fun aWaitingEditIsCancelledInTheStatusBar() {
        open()
        assertFalse(node("btnQueue").isVisible)
        val release = CountDownLatch(1)
        try {
            fx {
                AsyncTasks.submit(asyncTask(TaskKinds.FILTER, TaskPriority.MEDIUM) { asyncStep { release.await() } })
                negative().fire()
                apply().fire()
            }
            assertEquals("1", button("btnQueue").text)
            val id = WaitForAsyncUtils.asyncFx(Callable { AsyncTasks.tasks.single { it.tag == medium.id }.id }).get()

            click("btnQueue")
            val popup = Window.getWindows().filterIsInstance<PopOver>().first { it.id == "popQueue" && it.isShowing }
            fx { ((popup.contentNode.lookup("#row-task-$id") as Parent).lookup("#btnCancel") as Button).fire() }

            assertFalse(node("btnQueue").isVisible)
        } finally {
            release.countDown()
        }
        awaitEdits()
        assertEquals(1, medium.historyModels.size)
    }

    /**
     * Use case: the user zooms with Ctrl and the mouse wheel over the picture.
     */
    @Test
    fun ctrlAndWheelZoomThePicture() {
        open()
        assertEquals(1.0, zoom())

        zoomWithWheel()

        assertEquals(1.1, zoom())
        assertFalse(button("btnZoomReset").isDisabled)
    }

    /**
     * Use case: the window has a ribbon with the tab "View", which is open, and its group "Zoom" with three buttons with
     * icon, text and tooltip. There is no "File" tab.
     */
    @Test
    fun ribbonOffersTheZoomAndNoFileTab() {
        open()

        assertTrue(window.scene.root is MenuChromePane)
        val ribbon = RibbonSupport.ribbon(window.scene)
        assertNull(ribbon.fileTab)
        assertTrue(ribbon.lookupAll(".menu-pane-strip-file-button").none { it.isVisible })
        assertEquals(listOf(bundle.getString("window.imageEditor.ribbon.tab.view")), ribbon.tabs.map { it.title })
        assertEquals(ribbon.tabs.single(), ribbon.activeTab)
        val group = ribbon.tabs.single().groups.single()
        assertEquals(bundle.getString("window.imageEditor.ribbon.group.zoom"), group.title)
        listOf("btnZoomIn" to "zoomIn", "btnZoomOut" to "zoomOut", "btnZoomReset" to "zoomReset").forEach { (id, key) ->
            val button = button(id)
            assertEquals(bundle.getString("window.imageEditor.action.$key"), button.text)
            assertEquals(bundle.getString("window.imageEditor.tooltip.$key"), button.tooltip.text)
            assertEquals(32.0, (button.graphic as ImageView).fitWidth)
            assertTrue((button.graphic as ImageView).image.width > 0)
        }
    }

    /**
     * Use case: the user zooms with the buttons of the ribbon. A button is disabled while it could change nothing: at
     * the largest zoom, at the smallest one and at 100 %.
     */
    @Test
    fun ribbonZoomsThePicture() {
        open()
        assertEquals(listOf(false, false, true), zoomDisabled())

        click("btnZoomIn")
        assertEquals(1.1, zoom())
        assertEquals(listOf(false, false, false), zoomDisabled())

        repeat(9) { click("btnZoomIn") }
        assertEquals(2.0, zoom())
        assertEquals(listOf(true, false, false), zoomDisabled())

        click("btnZoomReset")
        assertEquals(1.0, zoom())

        repeat(5) { click("btnZoomOut") }
        assertEquals(0.5, zoom())
        assertEquals(listOf(false, true, false), zoomDisabled())
    }

    /**
     * Use case: the user zooms with Ctrl and plus, minus or 0, on the main keys and on the number pad, also where the
     * plus needs Shift or shares its key with "=". Without Ctrl nothing happens, nor beyond the largest zoom.
     */
    @Test
    fun shortcutsZoomThePicture() {
        open()

        for (code in listOf(KeyCode.PLUS, KeyCode.EQUALS, KeyCode.ADD)) {
            key(code)
            assertEquals(1.1, zoom(), "$code")
            key(KeyCode.DIGIT0)
            assertEquals(1.0, zoom(), "$code")
        }
        key(KeyCode.EQUALS, shift = true)
        assertEquals(1.1, zoom())
        key(KeyCode.NUMPAD0)
        assertEquals(1.0, zoom())
        for (code in listOf(KeyCode.MINUS, KeyCode.SUBTRACT)) {
            key(code)
            assertEquals(0.9, zoom(), "$code")
            key(KeyCode.DIGIT0)
        }

        key(KeyCode.PLUS, ctrl = false)
        assertEquals(1.0, zoom())
        repeat(12) { key(KeyCode.PLUS) }
        assertEquals(2.0, zoom())
    }

    /**
     * Use case: the user changes the step of the zoom in the settings while the window is open. The zoom stays; wheel,
     * shortcuts and buttons take the new step.
     */
    @Test
    fun zoomFollowsTheStepOfTheSettings() {
        open()
        click("btnZoomIn")

        fx { AppSettings.apply(imageEditorZoomStep = 0.25) }
        assertEquals(1.1, zoom())

        click("btnZoomIn")
        assertEquals(1.25, zoom())
        key(KeyCode.PLUS)
        assertEquals(1.5, zoom())
        zoomWithWheel()
        assertEquals(1.75, zoom())
        key(KeyCode.MINUS)
        assertEquals(1.5, zoom())
        click("btnZoomOut")
        assertEquals(1.25, zoom())
    }

    /**
     * Use case: the project is being saved. The filters stay usable and the edit is queued: it shows as open over the
     * picture and locks the tools of the region; after the save it is computed and stored.
     */
    @Test
    fun anEditWaitsForARunningSave() {
        open()
        assertFalse(node("prgEdit").isVisible)
        var before = true to true
        var queued = listOf<Boolean>()
        var versions = 0

        fx {
            ProjectManager.save(directory.resolve("project.hai"))
            before = node("pnlTools").isDisabled to node("pnlFilters").isDisabled
            negative().fire()
            apply().fire()
            queued = listOf(node("prgEdit").isVisible, node("pnlTools").isDisabled, node("pnlFilters").isDisabled)
            versions = medium.historyModels.size
        }

        assertEquals(false to false, before)
        assertEquals(listOf(true, true, false), queued)
        assertEquals(1, versions)
        awaitEdits()
        assertEquals(2, medium.historyModels.size)
        assertFalse(node("prgEdit").isVisible)
        assertFalse(node("pnlTools").isDisabled)
        assertEquals(1, (node("pnlOverlay") as Pane).children.size)
    }

    /**
     * Use case: the user applies a filter twice without waiting. Both edits are queued and each works on the result of
     * the one before, so the picture is the original again.
     */
    @Test
    fun queuedEditsBuildOnEachOther() {
        open()

        fx {
            repeat(2) {
                negative().fire()
                apply().fire()
            }
        }
        awaitEdits()

        assertEquals(3, medium.historyModels.size)
        assertEquals(Color.RED, shownColor())
    }

    /** Use case: the window is closed while its edit is open. The edit is stored all the same. */
    @Test
    fun anEditGoesOnWithoutTheWindow() {
        open()

        fx {
            negative().fire()
            apply().fire()
            window.hide()
        }
        awaitEdits()

        assertEquals(2, medium.historyModels.size)
    }

    /** Use case: while a project is loaded, the media shown are about to go, so tools and filters are locked. */
    @Test
    fun editingIsLockedWhileAProjectLoads() {
        val file = directory.resolve("project.hai")
        fx { ProjectManager.save(file) }
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        open()
        var disabled = false to false

        fx {
            ProjectManager.load(file)
            disabled = node("pnlTools").isDisabled to node("pnlFilters").isDisabled
        }

        assertEquals(true to true, disabled)
    }

    /**
     * Use case: the content of the medium cannot be decoded. The window shows the icon "content cannot be displayed"
     * instead of an error, and no filter can be applied.
     */
    @Test
    fun unreadableContentShowsTheFallbackIcon() {
        medium = ProjectManager.projectProperty.mediaModels[1]
        open()

        assertTrue(node("imgUnsupported").isVisible)
        assertTrue(negative().isDisabled)
        assertEquals(1, medium.historyModels.size)
    }

    /**
     * Use case: the history list follows the interval of the settings for the age of the versions, also when it is
     * changed while the window is open.
     */
    @Test
    fun historyUsesTheRefreshIntervalOfTheSettings() {
        open()
        val history = node("pnlHistory") as ImageHistoryPanel
        assertEquals(Duration.seconds(30.0), history.refreshInterval)

        fx { AppSettings.apply(historyRefreshSeconds = 45) }

        assertEquals(Duration.seconds(45.0), history.refreshInterval)
    }

    /**
     * Use case: the history list follows the setting of the history for the previews of videos, not the one of the
     * gallery, also when it is changed while the window is open.
     */
    @Test
    fun historyFollowsItsVideoPreviewSetting() {
        open()
        val history = node("pnlHistory") as ImageHistoryPanel
        assertEquals(VideoPreviewMode.HOVER, history.videoPreviewModeProperty.get())

        fx { AppSettings.apply(galleryVideoPreview = VideoPreviewMode.NEVER) }
        assertEquals(VideoPreviewMode.HOVER, history.videoPreviewModeProperty.get())

        fx { AppSettings.apply(historyVideoPreview = VideoPreviewMode.ALWAYS) }
        assertEquals(VideoPreviewMode.ALWAYS, history.videoPreviewModeProperty.get())
    }

    /**
     * Use case: the medium has the largest number of versions a project file holds. A further edit is not stored and a
     * message says why.
     */
    @Test
    fun aFullHistoryIsReported() {
        fx {
            val content = ProjectManager.resolveContent(medium.historyModels[0]).use { it.readAllBytes() }
            repeat(999) { ProjectManager.addHistoryEntry(medium, "Crop", content, CropEntryData(0, 0, WIDTH, HEIGHT)) }
        }
        open()
        fx { negative().fire() }

        Platform.runLater { apply().fire() }
        val alert = AlertSupport.shown()
        assertEquals(MessageFormat.format(bundle.getString("window.imageEditor.error.full"), 1000), alert.contentText)
        AlertSupport.press(alert, ButtonType.OK)

        assertEquals(1000, medium.historyModels.size)
    }

    /**
     * Use case: two edits are queued for a medium that has room for one more version only. The first is stored, the
     * second is refused with the message.
     */
    @Test
    fun aHistoryFilledByAQueuedEditIsReported() {
        fx {
            val content = ProjectManager.resolveContent(medium.historyModels[0]).use { it.readAllBytes() }
            repeat(998) { ProjectManager.addHistoryEntry(medium, "Crop", content, CropEntryData(0, 0, WIDTH, HEIGHT)) }
        }
        open()

        fx {
            repeat(2) {
                negative().fire()
                apply().fire()
            }
        }

        val alert = AlertSupport.shown()
        assertEquals(MessageFormat.format(bundle.getString("window.imageEditor.error.full"), 1000), alert.contentText)
        AlertSupport.press(alert, ButtonType.OK)
        assertEquals(1000, medium.historyModels.size)
    }

    /**
     * Use case: the window was closed before. It opens again at the same place and size, with the same three dividers,
     * the same tab, the same zoom and the same groups, and a remembered place wins over the window it is opened from.
     */
    @Test
    fun opensWithTheRememberedState() {
        StatusStore(statusFile).save(remembered)

        open(centered = true)

        assertEquals(25.0, window.x, 1.0)
        assertEquals(35.0, window.y, 1.0)
        assertEquals(1000.0, window.width, 1.0)
        assertEquals(700.0, window.height, 1.0)
        val sides = (node("pnlSplit") as SplitPane).dividerPositions
        assertEquals(0.2, sides[0], 0.01)
        assertEquals(0.7, sides[1], 0.01)
        assertEquals(0.4, (node("pnlRightSplit") as SplitPane).dividerPositions[0], 0.02)
        assertTrue(tab("barRightTop", "ai").isSelected)
        assertTrue(node("pnlAi").isVisible)
        assertEquals(1.5, (node("imgView") as ZoomImageView).zoom)
        assertEquals(listOf(false, false, false), zoomDisabled())
        assertNull((node("pnlTools") as ImageToolPanel).expandedGroup)
        assertNull((node("pnlFilters") as ImageFilterPanel).expandedGroup)
    }

    /**
     * Use case: the window was closed while the filters were still in the group "General". Their new group is open, as
     * at first.
     */
    @Test
    fun opensTheColourFiltersForTheFormerGeneralGroup() {
        StatusStore(statusFile).save(remembered.copy(groups = ImageEditorWindowGroups("", "general")))

        open()

        assertEquals("color", (node("pnlFilters") as ImageFilterPanel).expandedGroup)
    }

    /**
     * Use case: the user arranges the window and closes it. Place, size, dividers, tab, zoom and groups are written to
     * the status file.
     */
    @Test
    fun writesItsStateWhenItCloses() {
        open()

        fx {
            window.x = 45.0
            window.y = 55.0
            window.width = 1100.0
            window.height = 750.0
        }
        fx {
            (node("pnlSplit") as SplitPane).setDividerPositions(0.25, 0.75)
            (node("pnlRightSplit") as SplitPane).setDividerPositions(0.6)
            tab("barRightTop", "ai").fire()
            (node("imgView") as ZoomImageView).zoom = 2.0
            (node("pnlTools") as ImageToolPanel).expandedGroup = null
        }
        fx { window.hide() }

        val written = StatusStore(statusFile).loadImageEditorWindow()
        assertEquals(45.0, written.bounds.x!!, 1.0)
        assertEquals(55.0, written.bounds.y!!, 1.0)
        assertEquals(1100.0, written.bounds.width, 1.0)
        assertEquals(750.0, written.bounds.height, 1.0)
        assertFalse(written.maximized)
        assertEquals(0.25, written.dividers.toolsImage, 0.01)
        assertEquals(0.75, checkNotNull(written.dividers.imagePanels), 0.01)
        assertEquals(0.6, written.dividers.filtersHistory, 0.02)
        assertEquals(ImageEditorWindowTabs.AI, written.tabs.rightTop)
        assertEquals(2.0, written.zoom)
        assertEquals(ImageEditorWindowGroups("", "color"), written.groups)
    }

    /** Use case: a maximized window is remembered as maximized, together with the size it comes back to. */
    @Test
    fun remembersTheMaximizedState() {
        StatusStore(statusFile).save(remembered.copy(maximized = true))

        open()
        assertTrue(window.isMaximized)
        fx { window.hide() }

        val written = StatusStore(statusFile).loadImageEditorWindow()
        assertTrue(written.maximized)
        assertEquals(1000.0, written.bounds.width, 1.0)
    }

    /** Use case: of two editor windows the one closed last decides how the next one opens. */
    @Test
    fun theWindowClosedLastWins() {
        open()
        val first = window
        open()

        fx { (window.scene.lookup("#imgView") as ZoomImageView).zoom = 0.5 }
        fx { (first.scene.lookup("#imgView") as ZoomImageView).zoom = 1.75 }
        fx { window.hide() }
        fx { first.hide() }
        open()

        assertEquals(1.75, (node("imgView") as ZoomImageView).zoom)
    }

    // Shows the window for [medium], if asked for over the middle of another window.
    private fun open(centered: Boolean = false) = fx {
        window = ImageEditorWindow(statusFile).also { it.media = medium }
        if (centered) {
            // Only its bounds count, so it is not shown.
            anchor = Stage().apply {
                x = 0.0
                y = 0.0
                width = 1280.0
                height = 800.0
            }
            window.centerOver(anchor!!)
        }
        window.show()
    }

    private fun statusText(id: String): String = (node(id) as Label).text

    // The text of the status bar with the key below "component.imageStatusBar" in the language of the machine.
    private fun status(key: String, argument: Int): String =
        MessageFormat.format(bundle.getString("component.imageStatusBar.$key"), argument)

    private fun assertTwoFiltersSideBySide() = fx {
        val negative = node("operation-negative")
        val blackWhite = node("operation-blackWhite")
        assertEquals(negative.boundsInParent.minY, blackWhite.boundsInParent.minY, 0.5)
        assertTrue(blackWhite.boundsInParent.minX >= negative.boundsInParent.maxX)
        // Two buttons of 72, the gap of 4 and the padding of 6 on each side.
        assertEquals(160.0, (negative.parent as FlowPane).width, 2.0)
    }

    private fun node(id: String): Node = checkNotNull(window.scene.lookup("#$id")) { "No node $id" }

    private fun tab(bar: String, id: String): ToggleButton = (node(bar) as Parent).lookup("#tab-$id") as ToggleButton

    private fun button(id: String): Button = node(id) as Button

    private fun click(id: String) = fx { button(id).fire() }

    private fun zoom(): Double = node("pnlImage").scaleX

    private fun zoomDisabled(): List<Boolean> =
        listOf("btnZoomIn", "btnZoomOut", "btnZoomReset").map { button(it).isDisabled }

    // One notch of the wheel over the picture, with Ctrl.
    private fun zoomWithWheel() = fx {
        Event.fireEvent(
            node("pnlImage"),
            ScrollEvent(
                ScrollEvent.SCROLL, 10.0, 10.0, 10.0, 10.0, false, true, false, false, false, false,
                0.0, 40.0, 0.0, 40.0, ScrollEvent.HorizontalTextScrollUnits.NONE, 0.0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0.0, 0, null,
            ),
        )
    }

    // Presses the key on the root of the scene, as the keyboard does; the accelerators of the scene see it there.
    private fun key(code: KeyCode, ctrl: Boolean = true, shift: Boolean = false) = fx {
        Event.fireEvent(window.scene.root, KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, ctrl, false, false))
    }

    private fun negative(): Button = (node("operation-negative") as ImageFilterButton).lookup("#btnFilter") as Button

    private fun filterWindow(): ImageFilterWindow =
        Window.getWindows().filterIsInstance<ImageFilterWindow>().single { it.isShowing }

    // "Apply" of the open tool window; on the FX thread only.
    private fun apply(): Button {
        val root = filterWindow().scene.root
        root.applyCss()
        root.layout()
        return root.lookup("#btnApply") as Button
    }

    private fun applyNegative() {
        fx { negative().fire() }
        fx { apply().fire() }
        awaitEdits()
    }

    private fun shown() = (node("imgImage") as ImageView).image

    private fun shownSize() = shown().width to shown().height

    private fun shownColor(): Color = shown().pixelReader.getColor(0, 0)

    private fun historySize(): Int = (node("lstHistory") as ListView<*>).items.size

    private fun overlayShown(): Boolean = (node("pnlOverlay") as Pane).children.single().isVisible

    private fun press(pixel: Point2D) = mouse(MouseEvent.MOUSE_PRESSED, pixel)

    private fun drag(pixel: Point2D) = mouse(MouseEvent.MOUSE_DRAGGED, pixel)

    // The end of a gesture asks for an edit, so the edit is waited for.
    private fun release(pixel: Point2D) {
        mouse(MouseEvent.MOUSE_RELEASED, pixel)
        awaitEdits()
    }

    // Waits until every queued edit has been stored or refused.
    private fun awaitEdits() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) {
            WaitForAsyncUtils.asyncFx(Callable { AsyncTasks.tasks.none { it.priority == TaskPriority.MEDIUM } }).get()
        }
        WaitForAsyncUtils.waitForFxEvents()
    }

    // Sends the primary button to the picture; the event is given in the coordinates of the scene.
    private fun mouse(type: EventType<MouseEvent>, pixel: Point2D) = fx {
        val picture = node("pnlImage")
        val place = picture.localToScene(pixel)
        Event.fireEvent(
            picture,
            MouseEvent(
                type, place.x, place.y, place.x, place.y, MouseButton.PRIMARY, 1, false, false, false, false,
                true, false, false, false, false, false, null,
            ),
        )
    }

    private fun fx(action: () -> Unit) {
        WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)
        WaitForAsyncUtils.waitForFxEvents()
    }

    private companion object {
        const val WIDTH = 200
        const val HEIGHT = 100
    }
}
