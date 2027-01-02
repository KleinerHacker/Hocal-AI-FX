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
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.Slider
import javafx.scene.control.SplitPane
import javafx.scene.control.ToggleButton
import javafx.scene.image.ImageView
import javafx.scene.image.PixelFormat
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.StackPane
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.StatusStore
import org.pcsoft.app.hocal.app.data.VideoEditorWindowDividers
import org.pcsoft.app.hocal.app.data.VideoEditorWindowGroups
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.app.data.VideoEditorWindowTabs
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.ProjectManagerSupport
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.TimelineSupport
import org.pcsoft.app.hocal.app.ui.component.VideoFilterButton
import org.pcsoft.app.hocal.app.ui.component.VideoTimeline
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.awaitThumbnails
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.VideoPreview
import org.pcsoft.app.hocal.app.ui.component.VideoView
import org.pcsoft.app.hocal.app.ui.component.VideoViewTestData.nothingRuns
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.AsyncTasks
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.video.VideoTools
import org.pcsoft.app.hocal.video.player.VideoPlayerState
import org.pcsoft.framework.panelium.chrome.MenuChromePane
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.ResourceBundle
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Integration tests of [VideoEditorWindow] with the real FFmpeg: the window of one video medium, used as the user does.
 * The medium "Clip" is a video of 64 x 48 pixels without sound that plays 10 seconds.
 */
@ExtendWith(ApplicationExtension::class)
class VideoEditorWindowIT {
    private val bundle = ResourceBundle.getBundle("messages/bundle")

    private lateinit var directory: Path
    private lateinit var medium: ProjectMediaModel
    private lateinit var window: VideoEditorWindow
    private var previous: VideoTools? = null

    // A status file of the test, so that the state of the user neither shows nor changes.
    private val statusFile: Path get() = directory.resolve("status.yaml")

    /**
     * Starts on an empty project with the default settings.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        ProjectManager.reset()
        directory = Files.createTempDirectory("hocal-video-window-it")
        AppSettings.load(directory.resolve("settings.yaml"))
        previous = ProjectManager.videoTools
    }

    /** Imports a generated video; without FFmpeg the test is skipped. */
    @BeforeEach
    fun importVideo() {
        val programs = VideoSupport.programs()
        onFx { ProjectManager.videoTools = VideoTools(programs) }
        val file = VideoSupport.video(programs, directory, "Clip.mp4", seconds = 10)
        ProjectManagerSupport.import(ProjectManager.projectProperty, listOf(file))
        medium = onFx { ProjectManager.projectProperty.mediaModels[0] }
    }

    /** Closes the window, restores the tools and leaves an empty project behind, because the manager is a singleton. */
    @AfterEach
    fun cleanUp() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        onFx { if (::window.isInitialized) window.hide() }
        awaitThumbnails()
        onFx {
            ProjectManager.reset()
            ProjectManager.videoTools = previous
        }
    }

    /**
     * Use case: the window opens for a video. It has its default and minimum size, the application icons, no owner, is
     * not modal, shows all sides and is named after the medium, also after a rename.
     */
    @Test
    fun opensWithDefaultsAndTitle() {
        open()

        assertEquals(1200.0, window.width)
        assertEquals(800.0, window.height)
        assertEquals(900.0, window.minWidth)
        assertEquals(600.0, window.minHeight)
        assertTrue(window.isResizable)
        assertNull(window.owner)
        assertEquals(Modality.NONE, window.modality)
        assertEquals(HocalIcons.appSizes.size, window.icons.size)
        listOf("barLeft", "pnlTools", "vidView", "pnlFilters", "pnlHistory", "barRightTop", "barRightBottom")
            .forEach { assertTrue(node(it).isVisible, it) }
        assertEquals(0.13, (node("pnlSplit") as SplitPane).dividerPositions[0], 0.01)
        assertEquals("Clip - Hocal AI", window.title)

        onFx { ProjectManager.renameMedia(medium, "Evening") }

        assertEquals("Evening - Hocal AI", window.title)
    }

    /** Use case: the ribbon has the tab "View", which is open and holds no group, and there is no "File" tab. */
    @Test
    fun ribbonHasAnEmptyViewTabAndNoFileTab() {
        open()

        assertTrue(window.scene.root is MenuChromePane)
        val ribbon = RibbonSupport.ribbon(window.scene)
        assertNull(ribbon.fileTab)
        assertEquals(listOf(bundle.getString("window.videoEditor.ribbon.tab.view")), ribbon.tabs.map { it.title })
        assertEquals(ribbon.tabs.single(), ribbon.activeTab)
        assertTrue(ribbon.tabs.single().groups.isEmpty())
    }

    /** Use case: the video is shown paused at its start, with its time and without an error. */
    @Test
    fun showsTheVideoPaused() {
        open()

        assertEquals(VideoPlayerState.PAUSED, state())
        assertEquals("0:00 / 0:10", label("lblTime"))
        assertEquals(0.0, slider("sldPosition").value)
        assertEquals(10.0, slider("sldPosition").max, 0.2)
        assertFalse(node("lblError").isVisible)
        assertTrue(node("btnPlay").isVisible)
        assertFalse(node("btnPause").isVisible)
    }

    /** Use case: "Play" starts the video and gives way to "Pause", which stops it; the slider follows. */
    @Test
    fun playsAndPauses() {
        open()

        click("btnPlay")
        await { state() == VideoPlayerState.PLAYING }
        assertTrue(node("btnPause").isVisible)
        assertFalse(node("btnPlay").isVisible)
        await { slider("sldPosition").value > 0.3 }

        click("btnPause")

        await { state() == VideoPlayerState.PAUSED }
        assertTrue(node("btnPlay").isVisible)
        assertFalse(node("btnPause").isVisible)
    }

    /**
     * Use case: a value chosen on the position slider seeks the video. While the user drags it, nothing happens until
     * the release.
     */
    @Test
    fun seeksThroughTheSlider() {
        open()

        onFx { slider("sldPosition").value = 4.0 }
        await { position() == Duration.ofSeconds(4) }
        assertEquals("0:04 / 0:10", label("lblTime"))

        onFx {
            slider("sldPosition").isValueChanging = true
            slider("sldPosition").value = 7.0
        }
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)
        assertEquals(Duration.ofSeconds(4), position())

        onFx { slider("sldPosition").isValueChanging = false }

        await { position() == Duration.ofSeconds(7) }
    }

    /** Use case: the volume slider and the volume of the video are one value, in both directions. */
    @Test
    fun volumeSliderSetsTheVolume() {
        open()
        assertEquals(1.0, slider("sldVolume").value)

        onFx { slider("sldVolume").value = 0.25 }
        assertEquals(0.25, video().volume)

        onFx { video().volume = 0.75 }
        assertEquals(0.75, slider("sldVolume").value)
    }

    /** Use case: the button of the endless loop and the loop of the video are one value, in both directions. */
    @Test
    fun loopButtonSetsTheLoop() {
        open()
        assertFalse(toggle("tglLoop").isSelected)

        onFx { toggle("tglLoop").fire() }
        assertTrue(video().loop)

        onFx { video().loop = false }
        assertFalse(toggle("tglLoop").isSelected)
    }

    /**
     * Use case: the space key plays and pauses from anywhere, also while a button has the key: the button is not
     * pressed as well.
     */
    @Test
    fun spaceTogglesPlayback() {
        open()

        space(window.scene.root)
        await { state() == VideoPlayerState.PLAYING }
        space(node("operation-trim"))
        await { state() == VideoPlayerState.PAUSED }
        space(node("btnPlay"))
        await { state() == VideoPlayerState.PLAYING }
        WaitForAsyncUtils.sleep(300, TimeUnit.MILLISECONDS)
        assertEquals(VideoPlayerState.PLAYING, state())
    }

    /**
     * Use case: without a marked range the trim tool is disabled; one mark is not enough, the second one enables it.
     */
    @Test
    fun trimNeedsAMarkedRange() {
        open()
        assertTrue(trim().isDisabled)
        assertEquals(bundle.getString("component.videoToolPanel.tool.trim"), onFx { trim().tooltip.text })

        mark(0.2)
        assertTrue(trim().isDisabled)
        mark(0.5)

        assertFalse(trim().isDisabled)
    }

    /**
     * Use case: trimming keeps the marked range as a new version of the video, which the window shows without marks.
     */
    @Test
    fun trimmingKeepsTheMarkedRange() {
        open()
        mark(0.2)
        mark(0.5)
        val range = checkNotNull(onFx { timeline().range })
        val length = Duration.between(range.start, range.end)

        onFx { trim().fire() }
        await { medium.historyModels.size == 2 && video().duration?.let { it < Duration.ofSeconds(5) } == true }
        await { state() == VideoPlayerState.PAUSED }

        val version = onFx { medium.historyModels.last() }
        assertEquals(bundle.getString("component.videoToolPanel.tool.trim"), onFx { version.name })
        assertEquals("mp4", onFx { version.extension })
        assertEquals(TrimEntryData(range.start.toMillis(), range.end.toMillis()), onFx { version.data })
        val duration = checkNotNull(onFx { video().duration })
        assertTrue(duration.minus(length).abs() <= Duration.ofMillis(200)) { "$duration instead of $length" }
        assertNull(onFx { timeline().range })
        assertTrue(trim().isDisabled)
    }

    /** Use case: while an edit of the medium waits or runs, no trim can be asked for. */
    @Test
    fun trimIsLockedWhileAnEditIsOpen() {
        open()
        mark(0.2)
        mark(0.5)
        val release = CountDownLatch(1)

        onFx {
            AsyncTasks.submit(
                asyncTask(TaskKinds.FILTER, TaskPriority.MEDIUM, "Clip", "Hold", tag = medium.id) {
                    asyncStep { release.await() }
                },
            )
        }
        try {
            await { trim().isDisabled }
        } finally {
            release.countDown()
        }

        await { !trim().isDisabled }
    }

    /** Use case: only with the button of the range is the video limited to the marked range. */
    @Test
    fun rangeButtonLimitsTheVideo() {
        open()
        mark(0.2)
        mark(0.5)
        assertNull(onFx { video().range })

        onFx { toggle("tglRange").fire() }
        assertEquals(onFx { timeline().range }, onFx { video().range })

        onFx { toggle("tglRange").fire() }
        assertNull(onFx { video().range })
    }

    /**
     * Use case: the filters and the AI tab do nothing yet: they are usable, and neither the project nor the picture
     * changes.
     */
    @Test
    fun unfinishedActionsChangeNothing() {
        open()
        val before = pixels()
        val windows = onFx { Window.getWindows().size }
        val filter = onFx { (node("operation-negative") as VideoFilterButton).lookup("#btnFilter") as Button }
        assertFalse(filter.isDisabled)

        onFx { filter.fire() }
        onFx { tab("barRightTop", "ai").fire() }

        assertTrue(node("pnlAi").isVisible)
        assertFalse(node("pnlFilters").isVisible)
        assertEquals(windows, onFx { Window.getWindows().size })
        assertEquals(1, onFx { medium.historyModels.size })
        assertEquals(Duration.ZERO, position())
        assertArrayEquals(before, pixels())
    }

    /** Use case: the status bar names resolution, frame rate and length of the video and the number of its versions. */
    @Test
    fun statusBarDescribesTheVideo() {
        open()

        assertEquals("64 × 48", label("lblResolution"))
        assertEquals("10 fps", label("lblFrameRate"))
        assertEquals("0:10", label("lblDuration"))
        assertTrue(label("lblSize").isNotBlank())
        assertTrue(label("lblHistory").contains("1"))
        assertTrue(label("lblTotalSize").isNotBlank())
        assertNull(window.scene.lookup("#lblZoom"))
        assertNull(window.scene.lookup("#lblGpuWarning"))
    }

    /** Use case: the history lists the one version of the video; selecting it leaves the picture as it is. */
    @Test
    fun selectingAVersionOnlyMarksIt() {
        open()
        val history = node("lstHistory") as ListView<*>
        assertEquals(1, history.items.size)
        val source = onFx { video().source }

        onFx { history.selectionModel.select(0) }

        assertEquals(source, onFx { video().source })
        assertEquals(VideoPlayerState.PAUSED, state())
    }

    /** Use case: the preview in the history moves as the setting of the history says. */
    @Test
    fun historyPreviewFollowsTheSetting() {
        useHistoryPreview("always")
        open()

        await { preview()?.animated == true }

        useHistoryPreview("never")
        await { preview()?.animated == false }
    }

    /** Use case: the medium is moved into a folder and given to the window again. The video is not restarted. */
    @Test
    fun aMovedMediumKeepsItsVideo() {
        open()
        onFx { slider("sldPosition").value = 4.0 }
        await { position() == Duration.ofSeconds(4) }
        val source = onFx { video().source }
        val id = checkNotNull(onFx { medium.id })

        onFx { ProjectManager.moveMedia(listOf(medium), ProjectManager.createFolder(ProjectManager.projectProperty, "Clips")) }
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { !ProjectManager.isBusy }
        onFx { window.media = ProjectManager.findMedium(id) }

        assertTrue(onFx { video().source } === source)
        assertEquals(Duration.ofSeconds(4), position())
    }

    /**
     * Use case: the newest version of the medium cannot be played. A message says so, the controls are disabled and the
     * space key does nothing.
     */
    @Test
    fun aBrokenVideoShowsTheError() {
        open()

        onFx {
            ProjectManager.addHistoryEntry(medium, "Broken", ByteArray(64) { 1 }, CropEntryData(0, 0, 1, 1))
        }

        await { state() == VideoPlayerState.FAILED }
        assertTrue(node("lblError").isVisible)
        assertEquals(bundle.getString("window.videoEditor.error.playback"), label("lblError"))
        assertTrue(button("btnPlay").isDisabled)
        assertTrue(slider("sldPosition").isDisabled)
        space(window.scene.root)
        assertEquals(VideoPlayerState.FAILED, state())
    }

    /** Use case: the window was closed before. It opens again with the remembered place, sides, tab, volume and loop. */
    @Test
    fun opensWithTheRememberedState() {
        StatusStore(statusFile).save(
            VideoEditorWindowStatus(
                bounds = WindowBounds(25.0, 35.0, 1000.0, 700.0),
                dividers = VideoEditorWindowDividers(0.2, 0.7, 0.4),
                tabs = VideoEditorWindowTabs(VideoEditorWindowTabs.AI),
                groups = VideoEditorWindowGroups(filters = ""),
                volume = 0.3,
                loop = true,
                playRange = true,
            ),
        )

        open()

        assertEquals(25.0, window.x, 1.0)
        assertEquals(35.0, window.y, 1.0)
        assertEquals(1000.0, window.width, 1.0)
        assertEquals(700.0, window.height, 1.0)
        val sides = (node("pnlSplit") as SplitPane).dividerPositions
        assertEquals(0.2, sides[0], 0.01)
        assertEquals(0.7, sides[1], 0.01)
        assertTrue(tab("barRightTop", "ai").isSelected)
        assertEquals(0.3, slider("sldVolume").value)
        assertTrue(toggle("tglLoop").isSelected)
        assertTrue(toggle("tglRange").isSelected)
    }

    /** Use case: the user arranges the window and closes it; the state is written to the status file. */
    @Test
    fun writesItsStateWhenItCloses() {
        open()
        val split = node("pnlSplit") as SplitPane
        val widthBefore = onFx { split.width }

        onFx {
            window.width = 1100.0
            window.height = 750.0
        }
        // The layout of the new size would overwrite dividers that are set before it.
        await { split.width < widthBefore }
        onFx {
            (node("pnlSplit") as SplitPane).setDividerPositions(0.25, 0.75)
            tab("barRightTop", "ai").fire()
            slider("sldVolume").value = 0.5
            toggle("tglLoop").fire()
            toggle("tglRange").fire()
        }
        onFx { window.hide() }

        val written = StatusStore(statusFile).loadVideoEditorWindow()
        assertEquals(1100.0, written.bounds.width, 1.0)
        assertEquals(750.0, written.bounds.height, 1.0)
        assertEquals(0.25, written.dividers.toolsVideo, 0.01)
        assertEquals(VideoEditorWindowTabs.AI, written.tabs.rightTop)
        assertEquals(0.5, written.volume)
        assertTrue(written.loop)
        assertTrue(written.playRange)
    }

    /** Use case: the window is closed while the video plays. No player thread and no process of FFmpeg is left. */
    @Test
    fun closingEndsTheProcesses() {
        open()
        click("btnPlay")
        await { state() == VideoPlayerState.PLAYING }

        onFx { window.hide() }

        awaitThumbnails()
        WaitForAsyncUtils.waitFor(20, TimeUnit.SECONDS) { nothingRuns() }
    }

    // Shows the window and waits for the first picture of the video.
    private fun open() {
        onFx { window = VideoEditorWindow(statusFile).also { it.media = medium; it.show() } }
        await { state() == VideoPlayerState.PAUSED && frame() != null }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun await(condition: () -> Boolean) {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { onFx { condition() } }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun useHistoryPreview(mode: String) {
        val text = "appearance:\n  historyVideoPreview: \"$mode\"\n"
        val file = Files.writeString(directory.resolve("$mode.yaml"), text)
        onFx { AppSettings.load(file) }
    }

    // The preview in the only row of the history, once its thumbnail is there.
    private fun preview(): VideoPreview? =
        (node("lstHistory").lookup("#pnlContent") as StackPane?)?.children?.singleOrNull() as? VideoPreview

    private fun node(id: String): Node = checkNotNull(window.scene.lookup("#$id")) { "No node $id" }

    private fun button(id: String): Button = node(id) as Button

    private fun slider(id: String): Slider = node(id) as Slider

    private fun toggle(id: String): ToggleButton = node(id) as ToggleButton

    private fun label(id: String): String = (node(id) as Label).text

    private fun tab(bar: String, id: String): ToggleButton = (node(bar) as Parent).lookup("#tab-$id") as ToggleButton

    private fun click(id: String) = onFx { button(id).fire() }

    private fun video(): VideoView = node("vidView") as VideoView

    private fun timeline(): VideoTimeline = node("timeline") as VideoTimeline

    private fun trim(): Button = node("operation-trim") as Button

    // Marks with Ctrl at the given share of the width of the timeline.
    private fun mark(share: Double) {
        onFx {
            val slider = slider("sldPosition")
            TimelineSupport.mark(slider, slider.width * share)
        }
        WaitForAsyncUtils.waitForFxEvents()
    }

    private fun state(): VideoPlayerState? = video().state

    private fun position(): Duration = video().position

    private fun frame() = (video().lookup("#imgFrame") as ImageView).image

    private fun pixels(): IntArray = onFx {
        val image = checkNotNull(frame())
        val width = image.width.toInt()
        val height = image.height.toInt()
        IntArray(width * height).also {
            image.pixelReader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), it, 0, width)
        }
    }

    // Presses and releases the space key on [target], as the keyboard does.
    private fun space(target: Node) = onFx {
        listOf(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED).forEach {
            Event.fireEvent(target, KeyEvent(it, " ", " ", KeyCode.SPACE, false, false, false, false))
        }
    }
}
