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

import de.saxsys.mvvmfx.ViewModel
import javafx.application.Platform
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.scene.image.Image
import javafx.scene.image.PixelBuffer
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import org.pcsoft.app.hocal.video.player.VideoFrame
import org.pcsoft.app.hocal.video.player.VideoFrameSink
import org.pcsoft.app.hocal.video.player.VideoPlayer
import org.pcsoft.app.hocal.video.player.VideoPlayerListener
import org.pcsoft.app.hocal.video.player.VideoPlayerState
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.time.Duration
import java.util.concurrent.atomic.AtomicReference

/**
 * View model of the video view: the picture and the state of the player. A player exists only between [onShow] and
 * [onHide] while there is a [source]. Each player has a session of its own; what arrives for a session that is over is
 * dropped.
 */
class VideoViewViewModel : ViewModel {

    /** The video; writable from outside, `null` for none. */
    val source: ObjectProperty<ContentSource?> = SimpleObjectProperty(this, "source")

    /** How loud the sound is, kept between `0.0` and `1.0`. */
    val volume: DoubleProperty = object : SimpleDoubleProperty(this, "volume", 1.0) {
        override fun set(newValue: Double) = super.set(newValue.coerceIn(0.0, 1.0))
    }

    /** Whether the video starts again at its end. */
    val loop: BooleanProperty = SimpleBooleanProperty(this, "loop")

    /** The part of the video that is played, `null` for the whole video. */
    val range: ObjectProperty<VideoRange?> = SimpleObjectProperty(this, "range")

    private val stateWrapper = ReadOnlyObjectWrapper<VideoPlayerState?>(this, "state")

    /** What the player does, `null` without one. */
    val state: ReadOnlyObjectProperty<VideoPlayerState?> = stateWrapper.readOnlyProperty

    private val positionWrapper = ReadOnlyObjectWrapper<Duration>(this, "position", Duration.ZERO)

    /** Where in the video the picture stands. */
    val position: ReadOnlyObjectProperty<Duration> = positionWrapper.readOnlyProperty

    private val durationWrapper = ReadOnlyObjectWrapper<Duration?>(this, "duration")

    /** How long the video plays, `null` if not known. */
    val duration: ReadOnlyObjectProperty<Duration?> = durationWrapper.readOnlyProperty

    private val resolutionWrapper = ReadOnlyObjectWrapper<VideoResolution?>(this, "resolution")

    /** The size of the video as it is shown, `null` if not known. */
    val resolution: ReadOnlyObjectProperty<VideoResolution?> = resolutionWrapper.readOnlyProperty

    private val frameRateWrapper = ReadOnlyObjectWrapper<Double?>(this, "frameRate")

    /** The pictures per second of the video, `null` if not known. */
    val frameRate: ReadOnlyObjectProperty<Double?> = frameRateWrapper.readOnlyProperty

    private val imageWrapper = ReadOnlyObjectWrapper<Image?>(this, "image")

    /** The picture shown at the moment, `null` without one. */
    val image: ReadOnlyObjectProperty<Image?> = imageWrapper.readOnlyProperty

    private val controller = VideoViewController()
    private var player: VideoPlayer? = null
    private var pixels: PixelBuffer<ByteBuffer>? = null
    private var shown = false

    // Read by the thread of the player.
    @Volatile
    private var session: Session? = null

    init {
        source.addListener { _, _, _ ->
            close()
            positionWrapper.set(Duration.ZERO)
            durationWrapper.set(null)
            resolutionWrapper.set(null)
            frameRateWrapper.set(null)
            open()
        }
        volume.addListener { _, _, value -> player?.volume = value.toDouble() }
        loop.addListener { _, _, value -> player?.loop = value }
        range.addListener { _, _, value -> player?.range = value }
    }

    /** The component came on screen: opens the video at the position it was left at. */
    fun onShow() {
        shown = true
        open()
    }

    /** The component left the screen: releases the player and the picture. */
    fun onHide() {
        shown = false
        close()
    }

    /** Plays the video, if there is a player. */
    fun play() {
        player?.play()
    }

    /** Stops the video, if there is a player. */
    fun pause() {
        player?.pause()
    }

    /** Goes to [position], if there is a player. */
    fun seek(position: Duration) {
        player?.seek(position)
    }

    private fun open() {
        if (!shown) return
        val content = source.get() ?: return
        val opened = Session()
        session = opened
        player = controller.open(content, volume.get(), positionWrapper.get(), opened, opened)
        player?.loop = loop.get()
        player?.range = range.get()
        stateWrapper.set(if (player == null) VideoPlayerState.FAILED else VideoPlayerState.OPENING)
    }

    private fun close() {
        val old = session
        // First, so that nothing of the old player is taken over while it ends.
        session = null
        controller.close()
        player = null
        // No call follows the closing, so this is the last frame that can be pending.
        old?.pending?.getAndSet(null)?.release()
        pixels = null
        imageWrapper.set(null)
        stateWrapper.set(null)
    }

    // Copies the newest frame into the picture of the component and gives it back at once.
    private fun draw(from: Session) {
        if (from !== session) return
        val frame = from.pending.getAndSet(null) ?: return
        try {
            val current = pixels
            val target = if (current != null &&
                current.width == frame.size.width && current.height == frame.size.height
            ) {
                current
            } else {
                PixelBuffer(
                    frame.size.width,
                    frame.size.height,
                    ByteBuffer.allocateDirect(frame.size.width * frame.size.height * BYTES_PER_PIXEL),
                    PixelFormat.getByteBgraPreInstance(),
                ).also { pixels = it }
            }
            target.updateBuffer {
                it.buffer.put(0, frame.pixels, 0, frame.pixels.limit())
                // The whole buffer has changed.
                null
            }
            if (target !== current) imageWrapper.set(WritableImage(target))
        } finally {
            frame.release()
        }
    }

    // What one player shows and tells; the calls come from its thread.
    private inner class Session : VideoFrameSink, VideoPlayerListener {

        // The newest frame that waits for the FX thread.
        val pending = AtomicReference<VideoFrame?>()

        override fun show(frame: VideoFrame) {
            if (this !== session) {
                frame.release()
                return
            }
            val previous = pending.getAndSet(frame)
            if (previous != null) previous.release() else Platform.runLater { draw(this) }
        }

        override fun opened(duration: Duration?, hasSound: Boolean, frameRate: Double?) = ifCurrent {
            durationWrapper.set(duration)
            frameRateWrapper.set(frameRate)
        }

        override fun resolutionKnown(resolution: VideoResolution) = ifCurrent { resolutionWrapper.set(resolution) }

        override fun stateChanged(state: VideoPlayerState) = ifCurrent { stateWrapper.set(state) }

        override fun positionChanged(position: Duration) = ifCurrent { positionWrapper.set(position) }

        override fun failed(failure: VideoToolException) {
            logger.warn("The video cannot be played", failure)
        }

        private fun ifCurrent(action: () -> Unit) = runOnFxThread { if (this === session) action() }
    }

    private companion object {
        const val BYTES_PER_PIXEL = 4

        val logger = LoggerFactory.getLogger(VideoViewViewModel::class.java)
    }
}
