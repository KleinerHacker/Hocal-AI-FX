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
import javafx.animation.Animation
import javafx.animation.KeyFrame
import javafx.animation.Timeline
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.scene.image.Image
import javafx.util.Duration
import org.pcsoft.app.hocal.app.util.AnimatedPicture
import org.pcsoft.app.hocal.video.VideoTools

/**
 * View model of the preview of a video: which of its pictures is shown. A timer runs only between [onShow] and [onHide]
 * while the preview is [animated]; whatever ends that shows the first picture again and frees the others.
 */
class VideoPreviewViewModel : ViewModel {

    /** The pictures of the preview; writable from outside, `null` for none. */
    val picture: ObjectProperty<AnimatedPicture?> = SimpleObjectProperty(this, "picture")

    /** Whether the preview moves; writable and bindable from outside. */
    val animated: BooleanProperty = SimpleBooleanProperty(this, "animated")

    private val frameWrapper = ReadOnlyObjectWrapper<Image?>(this, "frame")

    /** The picture shown at the moment. */
    val frame: ReadOnlyObjectProperty<Image?> = frameWrapper.readOnlyProperty

    /** Tells whether the component can be seen, which the screen state alone does not: it may be scrolled away. */
    var inView: () -> Boolean = { true }

    private var shown = false
    private var index = 0
    private var timer: Timeline? = null

    init {
        picture.addListener { _, previous, _ ->
            previous?.release()
            rest()
            update()
        }
        animated.addListener { _, _, _ -> update() }
    }

    /** The component came on screen. */
    fun onShow() {
        shown = true
        update()
    }

    /** The component left the screen: stops the animation and frees the pictures. */
    fun onHide() {
        shown = false
        update()
    }

    // Starts or stops the timer as the state asks for.
    private fun update() {
        val running = shown && animated.get() && (picture.get()?.count ?: 0) > 1
        if (!running) {
            timer?.stop()
            timer = null
            rest()
        } else if (timer == null) {
            timer = Timeline(KeyFrame(INTERVAL, { next() })).apply {
                cycleCount = Animation.INDEFINITE
                play()
            }
        }
    }

    private fun next() {
        val pictures = picture.get() ?: return
        // Out of view the timer only waits for the component to come back.
        if (!inView()) {
            rest()
            return
        }
        index = (index + 1) % pictures.count
        pictures.picture(index)?.let(frameWrapper::set)
    }

    private fun rest() {
        index = 0
        frameWrapper.set(picture.get()?.first)
        picture.get()?.release()
    }

    private companion object {
        val INTERVAL: Duration = Duration.millis(1000.0 / VideoTools.PREVIEW_FRAME_RATE)
    }
}
