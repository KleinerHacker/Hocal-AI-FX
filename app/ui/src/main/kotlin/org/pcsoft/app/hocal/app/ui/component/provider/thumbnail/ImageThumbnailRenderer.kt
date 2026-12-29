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

package org.pcsoft.app.hocal.app.ui.component.provider.thumbnail

import javafx.beans.property.SimpleObjectProperty
import javafx.scene.Node
import org.pcsoft.app.hocal.app.ui.component.provider.preview.ImageMediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import org.pcsoft.app.hocal.app.ui.util.pictureNode
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Shows the thumbnail of a picture. It fills the space like the preview does with [PreviewFit.COVER], and its node has
 * the same `userData`, [ImageMediaPreviewProvider.CONTENT].
 */
class ImageThumbnailRenderer : ThumbnailRenderer {

    override val type: ThumbnailType = ThumbnailType.IMAGE

    override fun createNode(thumbnail: Thumbnail): Node? =
        ImageFiles.read(thumbnail.content.inputStream())?.let { picture ->
            pictureNode(picture, SimpleObjectProperty(PreviewFit.COVER)).apply {
                userData = ImageMediaPreviewProvider.CONTENT
            }
        }
}
