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

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.FxmlView
import de.saxsys.mvvmfx.InjectViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.DoubleBinding
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.scene.control.Slider
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent
import javafx.scene.layout.Pane
import javafx.scene.layout.StackPane
import javafx.scene.shape.Rectangle
import org.pcsoft.app.hocal.app.ui.util.ReentryGuard
import java.net.URL
import java.time.Duration
import java.util.ResourceBundle
import kotlin.math.roundToLong

/** View living in the component itself (`fx:root`): the slider follows the position, the marks lie above it. */
class VideoTimelineView : FxmlView<VideoTimelineViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: StackPane

    @FXML
    private lateinit var sldPosition: Slider

    @FXML
    private lateinit var pnlMarks: Pane

    @FXML
    private lateinit var rctRange: Rectangle

    @FXML
    private lateinit var rctStart: Rectangle

    @FXML
    private lateinit var rctEnd: Rectangle

    @InjectViewModel
    private lateinit var viewModel: VideoTimelineViewModel

    // Keeps the position written into the slider from being taken as a choice of the user.
    private val positionGuard = ReentryGuard()

    // Whether the user has moved the slider in the drag that goes on.
    private var dragged = false

    // Whether the mouse button that is down marks, so the slider must not see it.
    private var marking = false

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        bindSlider()
        bindMarks()
        pnlRoot.addEventFilter(MouseEvent.ANY, ::mouse)
        pnlRoot.focusWithinProperty().addListener { _, _, within -> if (!within) viewModel.dropSingleMark() }
    }

    // The slider follows the video and asks for positions; a drag asks once, when it is released.
    private fun bindSlider() {
        viewModel.position.addListener { _, _, _ -> showPosition() }
        viewModel.duration.addListener { _, _, _ -> showPosition() }
        sldPosition.valueProperty().addListener { _, _, _ ->
            positionGuard.tryRun {
                viewModel.dropSingleMark()
                if (sldPosition.isValueChanging) dragged = true else seekToSlider()
            }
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
        sldPosition.max = seconds(viewModel.duration.get() ?: Duration.ZERO)
        if (!sldPosition.isValueChanging) sldPosition.value = seconds(viewModel.position.get())
    }

    private fun seconds(time: Duration): Double = time.toMillis() / MILLIS

    private fun seekToSlider() {
        val position = Duration.ofMillis((sldPosition.value * MILLIS).roundToLong())
        viewModel.onSeek.get()?.handle(VideoSeekEvent(position))
    }

    private fun bindMarks() {
        val start = viewModel.start
        val range = viewModel.range
        rctStart.visibleProperty().bind(start.isNotNull)
        rctEnd.visibleProperty().bind(range.isNotNull)
        rctRange.visibleProperty().bind(range.isNotNull)

        val startX = xBinding { start.get() }
        val endX = xBinding { range.get()?.end }
        rctStart.layoutXProperty().bind(startX.subtract(rctStart.widthProperty().divide(2.0)))
        rctEnd.layoutXProperty().bind(endX.subtract(rctEnd.widthProperty().divide(2.0)))
        rctRange.layoutXProperty().bind(startX)
        rctRange.widthProperty().bind(Bindings.max(0.0, endX.subtract(startX)))
        listOf(rctRange, rctStart, rctEnd).forEach { it.heightProperty().bind(pnlMarks.heightProperty()) }
    }

    private fun xBinding(time: () -> Duration?): DoubleBinding = Bindings.createDoubleBinding(
        { time()?.let(::xOf) ?: 0.0 },
        viewModel.start,
        viewModel.range,
        viewModel.duration,
        sldPosition.widthProperty(),
    )

    // The centre of the thumb runs from half its width behind the left edge to half its width before the right one.
    private fun trackStart(): Double = sldPosition.insets.left + thumbWidth() / 2

    private fun trackLength(): Double =
        sldPosition.width - sldPosition.insets.left - sldPosition.insets.right - thumbWidth()

    private fun thumbWidth(): Double = sldPosition.lookup(".thumb")?.prefWidth(-1.0) ?: 0.0

    private fun xOf(time: Duration): Double {
        val duration = viewModel.duration.get()?.takeUnless { it.isZero } ?: return 0.0
        val share = (seconds(time) / seconds(duration)).coerceIn(0.0, 1.0)
        return sldPosition.layoutX + trackStart() + share * trackLength()
    }

    private fun timeAt(x: Double): Duration? {
        val duration = viewModel.duration.get()?.takeUnless { it.isZero } ?: return null
        val length = trackLength().takeIf { it > 0 } ?: return null
        val share = ((x - sldPosition.layoutX - trackStart()) / length).coerceIn(0.0, 1.0)
        return Duration.ofMillis((share * duration.toMillis()).roundToLong())
    }

    // With the shortcut key the mouse marks; nothing of that press reaches the slider.
    private fun mouse(event: MouseEvent) {
        val type = event.eventType
        if (type == MouseEvent.MOUSE_PRESSED) {
            marking = event.isShortcutDown && event.button == MouseButton.PRIMARY
            if (marking) {
                sldPosition.requestFocus()
                timeAt(event.x)?.let(viewModel::mark)
            }
        }
        if (marking && type in MARKING_EVENTS) event.consume()
    }

    private companion object {
        const val MILLIS = 1000.0

        val MARKING_EVENTS = setOf(
            MouseEvent.MOUSE_PRESSED,
            MouseEvent.MOUSE_DRAGGED,
            MouseEvent.MOUSE_RELEASED,
            MouseEvent.MOUSE_CLICKED,
        )
    }
}
