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

package org.pcsoft.app.hocal.app.ui

import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.app.HocalIcons

/**
 * An icon of the application as a node that an FXML file can name, for instance as the `graphic` of a menu entry or
 * a button: `<HocalIcon name="open"/>`. The file name never appears in the FXML, [HocalIcons] resolves it.
 *
 * By default the icon is loaded from the 32 px file and shown at 16 px, so it stays sharp on screens of a high
 * resolution. A larger icon names its file through [size] and is shown at that size: `<HocalIcon size="64"
 * name="browse"/>`. In an FXML file [size] stands BEFORE [name], because an icon need not exist in 32 px. Another
 * display size is set through `fitWidth` and `fitHeight` as for every [ImageView], after [size].
 */
class HocalIcon : ImageView() {

    /**
     * The name of the icon as [HocalIcons] knows it, without size and extension; setting it loads the image.
     *
     * @throws IllegalArgumentException when setting a name for which no icon exists in [size]
     */
    var name: String? = null
        set(value) {
            field = value
            load()
        }

    /**
     * The edge length in pixels of the file that is loaded; setting it shows the icon at that size. The default loads
     * the 32 px file and shows it at 16 px.
     *
     * @throws IllegalArgumentException when [name] is set and no icon exists in this size
     */
    var size: Int = DEFAULT_FILE_SIZE
        set(value) {
            field = value
            fitWidth = value.toDouble()
            fitHeight = value.toDouble()
            load()
        }

    init {
        fitWidth = DEFAULT_DISPLAY_SIZE
        fitHeight = DEFAULT_DISPLAY_SIZE
        isPreserveRatio = true
        isSmooth = true
    }

    private fun load() {
        image = name?.let { HocalIcons.image(it, size) }
    }

    private companion object {
        const val DEFAULT_FILE_SIZE = 32
        const val DEFAULT_DISPLAY_SIZE = 16.0
    }
}
