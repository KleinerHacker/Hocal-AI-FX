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
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.app.util.ImageFormat
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData

/**
 * A change of the image together with everything its history entry needs; there is no change without it. It is the
 * result of every kind of [ImageOperation].
 *
 * @property name The name of the history entry, in the language of the user interface.
 * @property data How the image was changed.
 * @property image The changed image.
 */
class ImageEdit(
    val name: String,
    val data: HistoryEntryData,
    val image: Image,
) {
    /** The changed image as PNG, the content of the history entry. */
    val content: ByteArray = ImageFiles.encode(image, ImageFormat.PNG)
}
