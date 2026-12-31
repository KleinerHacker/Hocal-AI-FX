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
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The settings of the application as they are stored: the document of `settings.yaml`, described by
 * `settings.schema.json`, ordered by category.
 *
 * @property general the category "General"
 * @property appearance the category "Appearance"
 * @property imageEditor the category "Image Editor"
 */
@JsonPropertyOrder("general", "appearance", "imageEditor")
data class Settings(
    @get:JsonProperty("general") val general: GeneralSettings = GeneralSettings(),
    @get:JsonProperty("appearance") val appearance: AppearanceSettings = AppearanceSettings(),
    @get:JsonProperty("imageEditor") val imageEditor: ImageEditorSettings = ImageEditorSettings(),
)
