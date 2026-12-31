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
import javafx.beans.InvalidationListener
import javafx.fxml.FXML
import javafx.fxml.Initializable
import javafx.geometry.Rectangle2D
import javafx.scene.image.ImageView
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import java.net.URL
import java.util.ResourceBundle

/**
 * View living in the component itself (`fx:root`).
 *
 * Binds the picture and lays it out anew whenever the size of the component, the picture or the fit changes; how much
 * of the picture is shown depends on all three, so no binding of a single property expresses it.
 */
class PictureViewView : FxmlView<PictureViewViewModel>, Initializable {
    @FXML
    private lateinit var pnlRoot: StackPane

    @FXML
    private lateinit var imgPicture: ImageView

    @InjectViewModel
    private lateinit var viewModel: PictureViewViewModel

    /** Called by the FXML loader; wires the content to the view model. */
    override fun initialize(location: URL?, resources: ResourceBundle?) {
        imgPicture.imageProperty().bind(viewModel.image)

        val layout = InvalidationListener { layoutPicture() }
        pnlRoot.widthProperty().addListener(layout)
        pnlRoot.heightProperty().addListener(layout)
        viewModel.image.addListener(layout)
        viewModel.fit.addListener(layout)
    }

    private fun layoutPicture() {
        // Both are read first, so that a bound property reports its next change even while there is no space yet.
        val picture = viewModel.image.get()
        val fit = viewModel.fit.get()
        val width = pnlRoot.width
        val height = pnlRoot.height
        if (picture == null || width <= 0.0 || height <= 0.0) return

        imgPicture.fitWidth = width
        imgPicture.fitHeight = height
        if (fit == PreviewFit.COVER) {
            imgPicture.isPreserveRatio = false
            imgPicture.viewport = centeredPart(picture.width, picture.height, width, height)
        } else {
            imgPicture.isPreserveRatio = true
            imgPicture.viewport = null
        }
    }

    // The part of the picture in the middle that has the proportions of the space and is scaled to fill it.
    private fun centeredPart(width: Double, height: Double, spaceWidth: Double, spaceHeight: Double): Rectangle2D {
        val scale = maxOf(spaceWidth / width, spaceHeight / height)
        val partWidth = spaceWidth / scale
        val partHeight = spaceHeight / scale
        return Rectangle2D((width - partWidth) / 2, (height - partHeight) / 2, partWidth, partHeight)
    }
}
