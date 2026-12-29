/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.geometry.Point2D
import javafx.scene.image.Image
import javafx.scene.input.MouseButton

/**
 * View model of the zoomable picture.
 *
 * Holds what is written from outside, moves the zoom through its steps and hands the gestures of the primary mouse
 * button on. A gesture goes to the interaction and the picture it started with until it ends.
 */
class ZoomImageViewViewModel : ViewModel {

    /** The picture shown; `null` for none. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** The zoom factor; a written value is limited to the range of the steps. */
    val zoom: DoubleProperty = object : SimpleDoubleProperty(this, "zoom", DEFAULT_ZOOM) {
        override fun set(newValue: Double) = super.set(newValue.coerceIn(ZOOM_STEPS.first(), ZOOM_STEPS.last()))
    }

    /** What draws over the picture and takes the mouse on it; `null` for nothing. */
    val interaction: ObjectProperty<ImageInteraction?> = SimpleObjectProperty(this, "interaction")

    private var gesture: Pair<ImageInteraction, Image>? = null

    /** Moves the zoom to the next larger step; it stays at the largest one. */
    fun zoomIn() {
        zoom.set(ZOOM_STEPS.firstOrNull { it > zoom.get() } ?: ZOOM_STEPS.last())
    }

    /** Moves the zoom to the next smaller step; it stays at the smallest one. */
    fun zoomOut() {
        zoom.set(ZOOM_STEPS.lastOrNull { it < zoom.get() } ?: ZOOM_STEPS.first())
    }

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
        val ZOOM_STEPS = listOf(0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0)
    }
}
