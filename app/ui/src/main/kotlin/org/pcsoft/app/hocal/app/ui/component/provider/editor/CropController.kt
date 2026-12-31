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

import javafx.scene.image.Image
import javafx.scene.image.WritableImage
import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.model.project.history.CropEntryData

/**
 * Controller of [CropTool]: it computes the cut of an image and builds the edit that does it in the background. The
 * result has the size of the region; what lies outside of the shape is transparent.
 *
 * @param shape The form that is cut out.
 */
internal class CropController(private val shape: RegionShape) {

    /**
     * The edit that cuts the shape inside [region] out of the picture.
     *
     * @param name the name of the history entry
     */
    fun request(region: ImageRegion, name: String): ImageEditRequest =
        ImageEditRequest(TaskKinds.CROP, name) { input, result ->
            asyncStep(cancellable = true) { result(cut(input(), region, name)) }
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
