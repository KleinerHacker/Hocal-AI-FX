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

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The document of the status file `status.yaml`, described by `status.schema.json`: one entry per window.
 *
 * @property mainWindow the state of the main window
 * @property imageEditorWindow the state of the image editor window; `null` until one was closed
 * @property videoEditorWindow the state of the video window; `null` until one was closed
 */
data class ApplicationStatus(
    @get:JsonProperty("mainWindow") val mainWindow: MainWindowStatus = MainWindowStatus(),
    @get:JsonProperty("imageEditorWindow") @get:JsonInclude(JsonInclude.Include.NON_NULL)
    val imageEditorWindow: ImageEditorWindowStatus? = null,
    @get:JsonProperty("videoEditorWindow") @get:JsonInclude(JsonInclude.Include.NON_NULL)
    val videoEditorWindow: VideoEditorWindowStatus? = null,
)
