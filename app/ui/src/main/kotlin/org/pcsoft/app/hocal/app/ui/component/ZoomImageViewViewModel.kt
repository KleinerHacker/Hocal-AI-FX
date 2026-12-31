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
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.geometry.Point2D
import javafx.scene.image.Image
import javafx.scene.input.MouseButton
import org.pcsoft.app.hocal.app.data.ImageEditorSettings
import kotlin.math.roundToInt

/**
 * View model of the zoomable picture.
 *
 * Holds what is written from outside, moves the zoom through its steps and hands the gestures of the primary mouse
 * button on. A gesture goes to the interaction and the picture it started with until it ends.
 */
class ZoomImageViewViewModel : ViewModel {

    /** The picture shown; `null` for none. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** The zoom factor; a written value is limited to the range from [MIN_ZOOM] to [MAX_ZOOM]. */
    val zoom: DoubleProperty = object : SimpleDoubleProperty(this, "zoom", DEFAULT_ZOOM) {
        override fun set(newValue: Double) = super.set(newValue.coerceIn(MIN_ZOOM, MAX_ZOOM))
    }

    /** By how much one step changes the zoom; the steps count from 100 %. */
    val zoomStep: DoubleProperty = SimpleDoubleProperty(this, "zoomStep", ImageEditorSettings.DEFAULT_ZOOM_STEP)

    /** `true` while the largest zoom is reached. */
    val zoomInDisabled: BooleanBinding = zoom.greaterThanOrEqualTo(MAX_ZOOM)

    /** `true` while the smallest zoom is reached. */
    val zoomOutDisabled: BooleanBinding = zoom.lessThanOrEqualTo(MIN_ZOOM)

    /** `true` while the picture is shown at 100 %. */
    val resetZoomDisabled: BooleanBinding = zoom.isEqualTo(DEFAULT_ZOOM, 0.0)

    /** What draws over the picture and takes the mouse on it; `null` for nothing. */
    val interaction: ObjectProperty<ImageInteraction?> = SimpleObjectProperty(this, "interaction")

    private var gesture: Pair<ImageInteraction, Image>? = null

    /** Moves the zoom to the next larger step; it stays at the largest zoom. */
    fun zoomIn() {
        val step = percent(zoomStep.get())
        zoomTo((Math.floorDiv(distance(), step) + 1) * step)
    }

    /** Moves the zoom to the next smaller step; it stays at the smallest zoom. */
    fun zoomOut() {
        val step = percent(zoomStep.get())
        zoomTo((Math.ceilDiv(distance(), step) - 1) * step)
    }

    /** Sets the zoom back to 100 %. */
    fun resetZoom() {
        zoom.set(DEFAULT_ZOOM)
    }

    // The steps are counted in whole percent, because adding up fractions would miss 100 % and the limits.
    private fun distance(): Int = percent(zoom.get()) - PERCENT

    private fun zoomTo(distance: Int) = zoom.set((PERCENT + distance) / PERCENT.toDouble())

    private fun percent(factor: Double): Int = (factor * PERCENT).roundToInt()

    /**
     * A mouse [button] was pressed at [point] of the picture. Only the primary button starts a gesture, and only on a
     * picture that could be loaded.
     */
    fun press(button: MouseButton, point: Point2D) {
        if (button != MouseButton.PRIMARY) return
        val target = interaction.get() ?: return
        val shown = image.get()?.takeUnless { it.isError } ?: return
        gesture = target to shown
        target.press(shown, point)
    }

    /** The mouse was moved to [point] with a button pressed. */
    fun drag(point: Point2D) {
        val (target, shown) = gesture ?: return
        target.drag(shown, point)
    }

    /** A mouse [button] was released at [point]; the primary button ends the gesture. */
    fun release(button: MouseButton, point: Point2D) {
        if (button != MouseButton.PRIMARY) return
        val (target, shown) = gesture ?: return
        gesture = null
        target.release(shown, point)
    }

    private companion object {
        const val DEFAULT_ZOOM = 1.0
        const val MIN_ZOOM = 0.5
        const val MAX_ZOOM = 2.0
        const val PERCENT = 100
    }
}
