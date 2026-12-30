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

package org.pcsoft.app.hocal.app.ui.component.provider.preview

import javafx.beans.value.ObservableValue
import javafx.scene.Node
import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.app.ui.component.PictureView
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.util.ResourceBundle

/**
 * Preview of the image files: shows the stored picture in the space of the preview, as the [PreviewFit] says.
 * It handles every extension the image reader of the Java runtime knows, regardless of case.
 *
 * The content comes from the `ProjectManager`, which hands out the decoded bytes of the version as a stream; the image
 * reader of the Java runtime decodes it, on every call, without a cache and without a cache file. Content that cannot be decoded shows the
 * fallback icon "content cannot be displayed". A version without any stored content - the project holds none, as in a
 * project that was built in memory - shows the image icon as a placeholder, like a medium without a version does.
 */
class ImageMediaPreviewProvider : MediaPreviewProvider {

    override fun handles(extension: String): Boolean = ImageFiles.isImageExtension(extension)

    override fun createNode(resources: ResourceBundle): Node =
        ImageView(HocalIcons.image(ICON, ICON_SIZE)).apply { userData = ICON }

    override fun createNode(resources: ResourceBundle, entry: HistoryEntryModel?, fit: ObservableValue<PreviewFit>): Node {
        if (entry == null) return createNode(resources)
        val picture = try {
            ProjectManager.resolveContent(entry).use(ImageFiles::read)
        } catch (_: NoSuchElementException) {
            return createNode(resources)
        }
        return if (picture == null) {
            UnsupportedMediaPreviewProvider().createNode(resources)
        } else {
            PictureView().apply {
                image = picture
                fitProperty.bind(fit)
                userData = CONTENT
            }
        }
    }

    /** Names the nodes this provider builds in their `userData`. */
    companion object {
        /** `userData` of the pane that shows the stored picture. */
        const val CONTENT = "image-content"

        private const val ICON = "media-image"
        private const val ICON_SIZE = 32
    }
}
