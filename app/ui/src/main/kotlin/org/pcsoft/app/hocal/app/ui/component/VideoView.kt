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

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.player.VideoPlayerState
import java.time.Duration

/**
 * Shows and plays one video (Component, View, ViewModel, Controller): the bridge between the video player of the
 * application and Java FX. The picture is centred and keeps its ratio. A video opens paused; it loops only if asked for, see [loop].
 *
 * A player exists only while the component is on screen and has a [source]. Off screen the player and the picture are
 * released; [position], [duration], [resolution] and [frameRate] stay, and on screen again the video is opened paused at that position. Its content
 * lives in `VideoViewView.fxml`.
 */
class VideoView : StackPane() {
    // Kept as a field for the life of the component: the showing binding lives in the view and its observers hold it
    // only weakly, so a view nobody references would be collected and the player would never be closed.
    private val tuple: ViewTuple<VideoViewView, VideoViewViewModel>
    private val viewModel: VideoViewViewModel

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        tuple = FluentViewLoader.fxmlView(VideoViewView::class.java)
            .root(this)
            .load()
        viewModel = tuple.viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The video; written from outside, `null` shows nothing. */
    val sourceProperty: ObjectProperty<ContentSource?> get() = viewModel.source

    /** Value of [sourceProperty]. */
    var source: ContentSource?
        get() = sourceProperty.get()
        set(value) = sourceProperty.set(value)

    /** What the player does; `null` without a player, that is without a source or off screen. */
    val stateProperty: ReadOnlyObjectProperty<VideoPlayerState?> get() = viewModel.state

    /** Value of [stateProperty]. */
    val state: VideoPlayerState? get() = stateProperty.get()

    /** Where in the video the picture stands; zero at first and after the source has changed. */
    val positionProperty: ReadOnlyObjectProperty<Duration> get() = viewModel.position

    /** Value of [positionProperty]. */
    val position: Duration get() = positionProperty.get()

    /** How long the video plays; `null` until it is known or if the video does not tell. */
    val durationProperty: ReadOnlyObjectProperty<Duration?> get() = viewModel.duration

    /** Value of [durationProperty]. */
    val duration: Duration? get() = durationProperty.get()

    /** The size of the video as it is shown; `null` until it is known. */
    val resolutionProperty: ReadOnlyObjectProperty<VideoResolution?> get() = viewModel.resolution

    /** Value of [resolutionProperty]. */
    val resolution: VideoResolution? get() = resolutionProperty.get()

    /** The pictures per second of the video; `null` until it is known or if the video does not tell. */
    val frameRateProperty: ReadOnlyObjectProperty<Double?> get() = viewModel.frameRate

    /** Value of [frameRateProperty]. */
    val frameRate: Double? get() = frameRateProperty.get()

    /** How loud the sound is, from `0.0` (silent) to `1.0` (as recorded, the start value). */
    val volumeProperty: DoubleProperty get() = viewModel.volume

    /** Value of [volumeProperty]. */
    var volume: Double
        get() = volumeProperty.get()
        set(value) = volumeProperty.set(value)

    /** Whether the video starts again at its end; `false` at first. */
    val loopProperty: BooleanProperty get() = viewModel.loop

    /** Value of [loopProperty]. */
    var loop: Boolean
        get() = loopProperty.get()
        set(value) = loopProperty.set(value)

    /**
     * The part of the video that is played, `null` for the whole video. Playing from outside of it begins at its start,
     * and playing stops at its end, or begins at its start again with [loop].
     */
    val rangeProperty: ObjectProperty<VideoRange?> get() = viewModel.range

    /** Value of [rangeProperty]. */
    var range: VideoRange?
        get() = rangeProperty.get()
        set(value) = rangeProperty.set(value)

    /** Plays from the position, after the end from the start; does nothing without a player. */
    fun play() = viewModel.play()

    /** Stops at the position; does nothing without a player. */
    fun pause() = viewModel.pause()

    /** Goes to [position], limited to the video; does nothing without a player. */
    fun seek(position: Duration) = viewModel.seek(position)
}
