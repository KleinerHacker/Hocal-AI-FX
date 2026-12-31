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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import javafx.fxml.FXMLLoader
import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import javafx.scene.shape.Path
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.model.project.history.CropEntryData
import java.util.ResourceBundle

/**
 * Cuts the image to the shape inside the region the user drags, see [RegionImageTool]. The result has the size of the
 * region; what lies outside of the shape is transparent. While dragging everything outside of the shape is darkened, so
 * only what stays is clear.
 *
 * The data of the history entry names the region only.
 *
 * @param resources The message bundle the name of the history entry comes from.
 * @param shape The form that is cut out.
 */
class CropTool(
    private val resources: ResourceBundle,
    shape: RegionShape = RectangleShape,
) : RegionImageTool(shape) {
    override val id: String = "crop"
    override val textKey: String = "component.imageToolPanel.tool.crop"
    override val icon: String = "crop"
    override val group: ImageOperationGroup = GeneralOperationGroup

    override val overlay: Path = FXMLLoader.load(CropTool::class.java.getResource("CropOverlay.fxml"))

    override fun draw(image: Image, region: ImageRegion?) {
        val whole = ImageRegion(0, 0, image.width.toInt(), image.height.toInt())
        overlay.elements.setAll(RectangleShape.outline(whole))
        // The fill rule of the overlay leaves the inner outline clear.
        if (region != null) overlay.elements.addAll(shape.outline(region))
    }

    override fun apply(image: Image, region: ImageRegion?): ImageEditRequest? {
        if (region == null) return null
        val name = resources.getString(textKey)
        return ImageEditRequest(TaskKinds.CROP, name) { input, result ->
            asyncStep(cancellable = true) { result(cut(input(), region, name)) }
        }
    }

    private fun cut(image: Image, region: ImageRegion, name: String): ImageEdit {
        val cut = WritableImage(image.pixelReader, region.x, region.y, region.width, region.height)
        for (x in 0 until region.width) {
            for (y in 0 until region.height) {
                if (!shape.covers(region, region.x + x, region.y + y)) cut.pixelWriter.setArgb(x, y, 0)
            }
        }
        val data = CropEntryData(region.x, region.y, region.width, region.height)
        return ImageEdit(name, data, cut)
    }
}
