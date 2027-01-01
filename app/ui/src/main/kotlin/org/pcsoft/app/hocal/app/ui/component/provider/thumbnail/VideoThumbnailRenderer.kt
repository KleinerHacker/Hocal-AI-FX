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

package org.pcsoft.app.hocal.app.ui.component.provider.thumbnail

import javafx.scene.Node
import org.pcsoft.app.hocal.app.ui.component.VideoPreview
import org.pcsoft.app.hocal.app.util.AnimatedPicture
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Shows the preview of a video, see [VideoPreview]: its first picture, animated while the caller says so.
 */
class VideoThumbnailRenderer : ThumbnailRenderer {

    override val type: ThumbnailType = ThumbnailType.VIDEO

    override fun createNode(thumbnail: Thumbnail): Node? =
        AnimatedPicture.of(thumbnail.content)?.let { pictures -> VideoPreview().apply { picture = pictures } }
}
