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

import javafx.scene.Node
import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.app.HocalIcons
import java.util.ResourceBundle
import javax.imageio.ImageIO

/**
 * Preview of the image files: shows the image icon. It handles every extension the image reader of the Java runtime
 * knows, regardless of case, and reads no image content.
 */
class ImageMediaPreviewProvider : MediaPreviewProvider {
    private val extensions: Set<String> = ImageIO.getReaderFileSuffixes().map { it.lowercase() }.toSet()

    override fun handles(extension: String): Boolean = extension.lowercase() in extensions

    override fun createNode(resources: ResourceBundle): Node =
        ImageView(HocalIcons.image(ICON, ICON_SIZE)).apply { userData = ICON }

    private companion object {
        const val ICON = "media-image"
        const val ICON_SIZE = 32
    }
}
