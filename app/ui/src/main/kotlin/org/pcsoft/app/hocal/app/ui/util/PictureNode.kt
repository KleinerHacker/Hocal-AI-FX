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

package org.pcsoft.app.hocal.app.ui.util

import javafx.beans.InvalidationListener
import javafx.beans.WeakInvalidationListener
import javafx.beans.value.ObservableValue
import javafx.geometry.Rectangle2D
import javafx.scene.image.Image
import javafx.scene.image.ImageView
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit

// Key of the property of the pane that holds its layout listener.
private const val LAYOUT = "picture-layout"

/**
 * A pane that shows [picture] in the space it gets, as [fit] says: [PreviewFit.COVER] shows the centered part of the
 * picture that has the proportions of the pane, [PreviewFit.CONTAIN] the whole picture. The picture follows the size of
 * the pane and every change of the fit.
 *
 * The pane asks for no size of its own, so the picture never keeps its parent from becoming smaller. The fit holds the
 * pane only weakly, so it may live longer than the pane.
 */
fun pictureNode(picture: Image, fit: ObservableValue<PreviewFit>): StackPane {
    val width = picture.width
    val height = picture.height
    val view = ImageView(picture).apply { isSmooth = true }
    val pane = StackPane(view).apply {
        setMinSize(0.0, 0.0)
        setPrefSize(0.0, 0.0)
    }
    val layout = InvalidationListener {
        val paneWidth = pane.width
        val paneHeight = pane.height
        if (paneWidth > 0.0 && paneHeight > 0.0) {
            view.fitWidth = paneWidth
            view.fitHeight = paneHeight
            if (fit.value == PreviewFit.COVER) {
                view.isPreserveRatio = false
                view.viewport = centeredPart(width, height, paneWidth, paneHeight)
            } else {
                view.isPreserveRatio = true
                view.viewport = null
            }
        }
    }
    pane.properties[LAYOUT] = layout
    pane.widthProperty().addListener(layout)
    pane.heightProperty().addListener(layout)
    fit.addListener(WeakInvalidationListener(layout))
    layout.invalidated(null)
    return pane
}

// The part of the picture in the middle that has the proportions of the space and is scaled to fill it.
private fun centeredPart(width: Double, height: Double, spaceWidth: Double, spaceHeight: Double): Rectangle2D {
    val scale = maxOf(spaceWidth / width, spaceHeight / height)
    val partWidth = spaceWidth / scale
    val partHeight = spaceHeight / scale
    return Rectangle2D((width - partWidth) / 2, (height - partHeight) / 2, partWidth, partHeight)
}
