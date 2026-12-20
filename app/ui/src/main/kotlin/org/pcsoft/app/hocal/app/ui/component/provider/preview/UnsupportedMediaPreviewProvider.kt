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
import javafx.scene.control.Tooltip
import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.app.HocalIcons
import java.util.ResourceBundle

/**
 * Fallback preview: handles every extension and shows an icon with a tooltip saying that the content cannot be
 * displayed. It reads no media content.
 */
class UnsupportedMediaPreviewProvider : MediaPreviewProvider {

    override fun handles(extension: String): Boolean = true

    override fun createNode(resources: ResourceBundle): Node =
        ImageView(HocalIcons.image(ICON, ICON_SIZE)).apply {
            userData = ICON
            Tooltip.install(this, Tooltip(resources.getString(TEXT_KEY)))
        }

    private companion object {
        const val ICON = "media-unsupported"
        const val ICON_SIZE = 32
        const val TEXT_KEY = "component.mediaPreview.unsupported"
    }
}
