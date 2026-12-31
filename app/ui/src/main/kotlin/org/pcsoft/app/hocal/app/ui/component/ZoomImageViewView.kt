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
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.geometry.Point2D
import javafx.scene.Group
import javafx.scene.control.ScrollPane
import javafx.scene.control.Tooltip
import javafx.scene.image.ImageView
import javafx.scene.input.MouseEvent
import javafx.scene.input.ScrollEvent
import javafx.scene.layout.Pane
import javafx.scene.shape.Rectangle
import org.pcsoft.app.hocal.app.ui.HocalIcon
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * The picture and the overlay share one node of the size of the picture, which is scaled by the zoom. Its own
 * coordinates are therefore the pixels of the picture, for the overlay as for the mouse. The group around it takes the
 * scaled size, so the scroll pane centres a small picture and scrolls a large one.
 */
class ZoomImageViewView : FxmlView<ZoomImageViewViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: ScrollPane

    @FXML
    private lateinit var grpImage: Group

    @FXML
    private lateinit var pnlImage: Pane

    @FXML
    private lateinit var recImage: Rectangle

    @FXML
    private lateinit var imgImage: ImageView

    @FXML
    private lateinit var pnlOverlay: Pane

    @FXML
    private lateinit var imgUnsupported: HocalIcon

    @FXML
    private lateinit var tipUnsupported: Tooltip

    @InjectViewModel
    private lateinit var viewModel: ZoomImageViewViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        imgImage.imageProperty().bind(viewModel.image)
        // The overlay must not enlarge the picture, so everything ends at its edges.
        recImage.widthProperty().bind(viewModel.image.flatMap { it?.widthProperty() }.orElse(0.0))
        recImage.heightProperty().bind(viewModel.image.flatMap { it?.heightProperty() }.orElse(0.0))
        pnlImage.scaleXProperty().bind(viewModel.zoom)
        pnlImage.scaleYProperty().bind(viewModel.zoom)

        val unsupported = viewModel.image.flatMap { it?.errorProperty() }.orElse(false)
        grpImage.visibleProperty().bind(unsupported.map { it != true })
        imgUnsupported.visibleProperty().bind(unsupported)
        Tooltip.install(imgUnsupported, tipUnsupported)

        viewModel.interaction.addListener { _, _, interaction ->
            pnlOverlay.children.setAll(listOfNotNull(interaction?.overlay))
        }

        // A filter, because the scroll pane would scroll with the event otherwise.
        pnlRoot.addEventFilter(ScrollEvent.SCROLL, ::zoomWithWheel)
    }

    /** Called by the FXML loader for a mouse button pressed on the picture. */
    @FXML
    private fun press(event: MouseEvent) = viewModel.press(event.button, event.point)

    /** Called by the FXML loader for the mouse dragged from the picture. */
    @FXML
    private fun drag(event: MouseEvent) = viewModel.drag(event.point)

    /** Called by the FXML loader for a mouse button released after a press on the picture. */
    @FXML
    private fun release(event: MouseEvent) = viewModel.release(event.button, event.point)

    private val MouseEvent.point: Point2D get() = Point2D(x, y)

    private fun zoomWithWheel(event: ScrollEvent) {
        if (!event.isControlDown) return
        if (event.deltaY > 0) viewModel.zoomIn() else if (event.deltaY < 0) viewModel.zoomOut()
        event.consume()
    }
}
