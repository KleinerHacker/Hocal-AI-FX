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

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.Bindings
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Slider
import javafx.scene.control.SplitPane
import javafx.scene.control.ToggleButton
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.AppSettings
import org.pcsoft.app.hocal.app.data.VideoEditorWindowDividers
import org.pcsoft.app.hocal.app.data.VideoEditorWindowGroups
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.app.data.VideoEditorWindowTabs
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.component.ImageFilterPanel
import org.pcsoft.app.hocal.app.ui.component.ImageHistoryPanel
import org.pcsoft.app.hocal.app.ui.component.SideTabBar
import org.pcsoft.app.hocal.app.ui.component.TaskCancelEvent
import org.pcsoft.app.hocal.app.ui.component.VideoAiPanel
import org.pcsoft.app.hocal.app.ui.component.VideoStatusBar
import org.pcsoft.app.hocal.app.ui.component.VideoToolPanel
import org.pcsoft.app.hocal.app.ui.component.VideoView
import org.pcsoft.app.hocal.app.ui.util.ReentryGuard
import org.pcsoft.app.hocal.app.util.toPlayingTime
import org.pcsoft.app.hocal.video.player.VideoPlayerState
import org.pcsoft.framework.panelium.menupane.FXMenuPane
import org.pcsoft.framework.panelium.menupane.FXMenuTab
import java.net.URL
import java.util.ResourceBundle
import kotlin.math.ceil
import kotlin.math.roundToLong

/**
 * View of [VideoEditorWindow]; its content lives in `VideoEditorWindowView.fxml`. It joins the video view, the bar that
 * plays it and the panels, which know nothing of each other.
 *
 * The ribbon has the tab "View" without any group and no "File" tab. The space key, see [registerShortcuts], plays and
 * pauses the video.
 */
class VideoEditorWindowView : FxmlView<VideoEditorWindowViewModel>, Initializable {
    @FXML
    private lateinit var menuPane: FXMenuPane

    // The only tab of the ribbon.
    @FXML
    private lateinit var tabView: FXMenuTab

    @FXML
    private lateinit var barRightTop: SideTabBar

    @FXML
    private lateinit var pnlSplit: SplitPane

    @FXML
    private lateinit var pnlRightSplit: SplitPane

    @FXML
    private lateinit var pnlTools: VideoToolPanel

    @FXML
    private lateinit var vidView: VideoView

    @FXML
    private lateinit var lblError: Label

    @FXML
    private lateinit var btnPlay: Button

    @FXML
    private lateinit var btnPause: Button

    @FXML
    private lateinit var sldPosition: Slider

    @FXML
    private lateinit var lblTime: Label

    @FXML
    private lateinit var sldVolume: Slider

    @FXML
    private lateinit var tglLoop: ToggleButton

    @FXML
    private lateinit var pnlFilters: ImageFilterPanel

    @FXML
    private lateinit var pnlAi: VideoAiPanel

    @FXML
    private lateinit var pnlHistory: ImageHistoryPanel

    @FXML
    private lateinit var barStatus: VideoStatusBar

    @InjectViewModel
    private lateinit var viewModel: VideoEditorWindowViewModel

    // Keeps the position written into the slider from being taken as a choice of the user.
    private val positionGuard = ReentryGuard()

    // Whether the user has moved the slider in the drag that goes on.
    private var dragged = false

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        menuPane.activate(tabView)

        // Only the upper bar on the right has more than one tab, so only there the content changes.
        val tab = barRightTop.selectedTabProperty
        pnlFilters.visibleProperty().bind(tab.map { it?.id == "filters" })
        pnlAi.visibleProperty().bind(tab.map { it?.id == "ai" })

        vidView.sourceProperty.bind(viewModel.source)
        bindTransport()

        pnlHistory.mediaProperty.bind(viewModel.media)
        pnlHistory.videoPreviewModeProperty.bind(AppSettings.historyVideoPreviewProperty)
        pnlHistory.refreshIntervalProperty.bind(
            AppSettings.historyRefreshSecondsProperty.map { Duration.seconds(it.toDouble()) },
        )

        barStatus.mediaProperty.bind(viewModel.media)
        barStatus.resolutionProperty.bind(vidView.resolutionProperty)
        barStatus.frameRateProperty.bind(vidView.frameRateProperty)
        barStatus.durationProperty.bind(vidView.durationProperty)
        Bindings.bindContent(barStatus.tasks, viewModel.tasks)
    }

    private fun bindTransport() {
        val state = vidView.stateProperty
        val playing = state.map { it == VideoPlayerState.PLAYING }.orElse(false)
        btnPause.visibleProperty().bind(playing)
        btnPause.managedProperty().bind(btnPause.visibleProperty())
        btnPlay.visibleProperty().bind(btnPause.visibleProperty().not())
        btnPlay.managedProperty().bind(btnPlay.visibleProperty())

        // Without a player the state is null, which the mapping skips, so the controls are disabled then as well.
        val disabled = state.map { it == VideoPlayerState.OPENING || it == VideoPlayerState.FAILED }.orElse(true)
        btnPlay.disableProperty().bind(disabled)
        btnPause.disableProperty().bind(disabled)
        sldPosition.disableProperty().bind(disabled)

        lblError.visibleProperty().bind(state.map { it == VideoPlayerState.FAILED }.orElse(false))
        lblTime.textProperty().bind(
            Bindings.createStringBinding(
                { "${vidView.position.toPlayingTime()} / ${vidView.duration?.toPlayingTime() ?: "–"}" },
                vidView.positionProperty,
                vidView.durationProperty,
            ),
        )
        sldVolume.valueProperty().bindBidirectional(vidView.volumeProperty)
        tglLoop.selectedProperty().bindBidirectional(vidView.loopProperty)

        // The slider follows the video and seeks it; a drag seeks once, when it is released.
        vidView.positionProperty.addListener { _, _, _ -> showPosition() }
        vidView.durationProperty.addListener { _, _, _ -> showPosition() }
        sldPosition.valueProperty().addListener { _, _, _ ->
            positionGuard.tryRun { if (sldPosition.isValueChanging) dragged = true else seekToSlider() }
        }
        sldPosition.valueChangingProperty().addListener { _, _, changing ->
            if (!changing) {
                if (dragged) seekToSlider() else showPosition()
                dragged = false
            }
        }
        showPosition()
    }

    // Length and position together, because a new length limits the value of the slider.
    private fun showPosition() = positionGuard.runGuarded {
        sldPosition.max = seconds(vidView.duration ?: java.time.Duration.ZERO)
        if (!sldPosition.isValueChanging) sldPosition.value = seconds(vidView.position)
    }

    private fun seconds(time: java.time.Duration): Double = time.toMillis() / 1000.0

    private fun seekToSlider() = vidView.seek(java.time.Duration.ofMillis((sldPosition.value * 1000).roundToLong()))

    /**
     * Registers the space key at the [scene] of the window: it plays and pauses from anywhere. The key is taken before
     * the focused element sees it, so a focused button is not pressed as well. While the video cannot be played, the key
     * is left alone.
     */
    internal fun registerShortcuts(scene: Scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED) { event ->
            if (event.code != KeyCode.SPACE || btnPlay.isDisabled) return@addEventFilter
            if (vidView.state == VideoPlayerState.PLAYING) vidView.pause() else vidView.play()
            event.consume()
        }
    }

    /** Restores what can be set before the window is shown: the chosen tab, the open groups, volume and loop. */
    fun restore(status: VideoEditorWindowStatus) {
        barRightTop.selectedTab = barRightTop.tabs.first { it.id == status.tabs.rightTop }
        status.groups.tools?.let { pnlTools.expandedGroup = it }
        status.groups.filters?.let { pnlFilters.expandedGroup = it }
        vidView.volume = status.volume
        vidView.loop = status.loop
    }

    /**
     * Sets the dividers; they keep their place only if the window already has its final size. Without a remembered
     * position of the right side, it gets the width of its filters.
     */
    fun restoreDividers(dividers: VideoEditorWindowDividers) {
        pnlSplit.setDividerPositions(dividers.toolsVideo)
        val videoPanels = dividers.videoPanels
        if (videoPanels == null) fitPanelsToFilters() else pnlSplit.setDividerPosition(1, videoPanels)
        pnlRightSplit.setDividerPositions(dividers.filtersHistory)
    }

    /** Moves the right divider so that the panels are as wide as the filters prefer: two of them next to each other. */
    private fun fitPanelsToFilters() {
        pnlSplit.applyCss()
        pnlSplit.layout()
        val insets = pnlRightSplit.insets
        // Rounded up with a pixel to spare, because a pixel too little already wraps the second button.
        val width = ceil(pnlFilters.prefWidth(-1.0)) + insets.left + insets.right + 1.0
        val surplus = pnlRightSplit.width - width
        pnlSplit.setDividerPosition(1, pnlSplit.dividerPositions[1] + surplus / pnlSplit.width)
    }

    /** What is remembered of the window: its [bounds] and [maximized] state and what its content shows. */
    fun status(bounds: WindowBounds, maximized: Boolean) = VideoEditorWindowStatus(
        bounds = bounds,
        maximized = maximized,
        dividers = VideoEditorWindowDividers(
            toolsVideo = pnlSplit.dividerPositions[0],
            videoPanels = pnlSplit.dividerPositions[1],
            filtersHistory = pnlRightSplit.dividerPositions[0],
        ),
        tabs = VideoEditorWindowTabs(checkNotNull(barRightTop.selectedTab).id),
        groups = VideoEditorWindowGroups(
            tools = pnlTools.expandedGroup.orEmpty(),
            filters = pnlFilters.expandedGroup.orEmpty(),
        ),
        volume = vidView.volume,
        loop = vidView.loop,
    )

    /** Called by the FXML loader for the button "Play". */
    @FXML
    private fun play() = vidView.play()

    /** Called by the FXML loader for the button "Pause". */
    @FXML
    private fun pause() = vidView.pause()

    /** Called by the FXML loader when the user cancels a background action of the status bar. */
    @FXML
    private fun cancelTask(event: TaskCancelEvent) = viewModel.cancelTask(event.taskId)
}
