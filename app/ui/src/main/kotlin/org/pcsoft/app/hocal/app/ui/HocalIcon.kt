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

package org.pcsoft.app.hocal.app.ui

import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.app.HocalIcons

/**
 * An icon of the application as a node that an FXML file can name, for instance as the `graphic` of a menu entry or
 * a button: `<HocalIcon name="open"/>`. The file name never appears in the FXML, [HocalIcons] resolves it.
 *
 * The icon is stored at 32 px and shown at 16 px, so it stays sharp on screens of a high resolution; the display size
 * can be set through `fitWidth` and `fitHeight` as for every [ImageView].
 */
class HocalIcon : ImageView() {

    /**
     * The name of the icon as [HocalIcons] knows it, without size and extension; setting it loads the image.
     *
     * @throws IllegalArgumentException when setting a name for which no icon exists
     */
    var name: String? = null
        set(value) {
            field = value
            image = value?.let { HocalIcons.image(it, FILE_SIZE) }
        }

    init {
        fitWidth = DISPLAY_SIZE
        fitHeight = DISPLAY_SIZE
        isPreserveRatio = true
        isSmooth = true
    }

    private companion object {
        const val FILE_SIZE = 32
        const val DISPLAY_SIZE = 16.0
    }
}
