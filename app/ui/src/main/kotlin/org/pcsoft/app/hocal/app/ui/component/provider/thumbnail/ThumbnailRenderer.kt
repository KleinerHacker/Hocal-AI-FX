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
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Shows the thumbnails of one kind. A new kind needs an implementation and an entry in [standard]; a thumbnail whose kind
 * has no renderer is not shown.
 */
interface ThumbnailRenderer {

    /** The kind this renderer shows. */
    val type: ThumbnailType

    /**
     * A node that shows [thumbnail] and fills the space it gets, or `null` if its content cannot be shown. Every call
     * builds a new node; called on the FX thread.
     */
    fun createNode(thumbnail: Thumbnail): Node?

    /** The known renderers. */
    companion object {
        /** The renderers of the application. */
        val standard: List<ThumbnailRenderer> = listOf(ImageThumbnailRenderer(), VideoThumbnailRenderer())
    }
}
