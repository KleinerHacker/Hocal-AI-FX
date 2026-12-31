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

package org.pcsoft.app.hocal.app.ui.component

import javafx.scene.input.DataFormat

/**
 * The formats of what can be dragged inside of the application. A dragboard only says what kind of thing is dragged; the
 * thing itself stays with the component or the window it is dragged from.
 */
object DragFormats {

    /** Marks everything the application drags itself, so its own files are never taken for files from outside. */
    val OWN = DataFormat("application/x-hocal-item")

    /** A folder of the project tree. */
    val FOLDER = DataFormat("application/x-hocal-folder")

    /** The selected media of the gallery. */
    val MEDIA = DataFormat("application/x-hocal-media")
}
