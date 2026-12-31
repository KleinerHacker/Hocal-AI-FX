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

package org.pcsoft.app.hocal.app.data

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The category "Image Editor" of the settings.
 *
 * @property zoomStep by how much one step changes the zoom of the picture, as a part of its real size (0.1 for 10 %)
 */
data class ImageEditorSettings(
    @get:JsonProperty("zoomStep") val zoomStep: Double = DEFAULT_ZOOM_STEP,
) {

    companion object {
        /** Default step of the zoom. */
        const val DEFAULT_ZOOM_STEP = 0.1

        /** Smallest step of the zoom. */
        const val MIN_ZOOM_STEP = 0.05

        /** Largest step of the zoom. */
        const val MAX_ZOOM_STEP = 0.5

        /** Reads the category; a missing or unusable value has its default, every other is kept within its limits. */
        internal fun of(document: ImageEditorDocument?, problems: MutableList<String>) = ImageEditorSettings(
            zoomStep = document?.zoomStep
                ?.limited("imageEditor.zoomStep", problems, MIN_ZOOM_STEP, MAX_ZOOM_STEP) ?: DEFAULT_ZOOM_STEP,
        )
    }
}
