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
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The open group of each operation panel of the image editor window, by its id; a panel shows at most one group at a
 * time. An empty text stands for a panel with all groups closed, `null` for a panel that has nothing remembered and
 * starts as usual.
 *
 * @property tools the open group of the tool panel
 * @property filters the open group of the filter panel
 */
@JsonPropertyOrder("tools", "filters")
data class ImageEditorWindowGroups(
    @get:JsonProperty("tools") @get:JsonInclude(JsonInclude.Include.NON_NULL) val tools: String? = null,
    @get:JsonProperty("filters") @get:JsonInclude(JsonInclude.Include.NON_NULL) val filters: String? = null,
)
