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

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import tools.jackson.databind.annotation.JsonDeserialize
import java.math.BigInteger

/**
 * `settings.yaml` as it is read: the structure of the file, every value missing that the file does not give or that is
 * unusable. [Settings] is what the application works with.
 */
internal data class SettingsDocument @JsonCreator constructor(
    @param:JsonProperty("general") @param:JsonDeserialize(using = GeneralSectionDeserializer::class)
    val general: GeneralDocument?,
    @param:JsonProperty("appearance") @param:JsonDeserialize(using = AppearanceSectionDeserializer::class)
    val appearance: AppearanceDocument?,
    @param:JsonProperty("imageEditor") @param:JsonDeserialize(using = ImageEditorSectionDeserializer::class)
    val imageEditor: ImageEditorDocument?,
)

/** The category `general` of `settings.yaml`, see [GeneralSettings]. */
internal data class GeneralDocument @JsonCreator constructor(
    @param:JsonProperty("openRecent") @param:JsonDeserialize(using = TextListDeserializer::class)
    val openRecent: List<String>?,
    @param:JsonProperty("recentlySaved") @param:JsonDeserialize(using = TextListDeserializer::class)
    val recentlySaved: List<String>?,
    @param:JsonProperty("maxOpenRecent") @param:JsonDeserialize(using = IntegerDeserializer::class)
    val maxOpenRecent: BigInteger?,
)

/** The category `appearance` of `settings.yaml`, see [AppearanceSettings]. */
internal data class AppearanceDocument @JsonCreator constructor(
    @param:JsonProperty("tileScale") @param:JsonDeserialize(using = NumberDeserializer::class)
    val tileScale: Double?,
    @param:JsonProperty("hoverZoom") @param:JsonDeserialize(using = NumberDeserializer::class)
    val hoverZoom: Double?,
    @param:JsonProperty("historyRefreshSeconds") @param:JsonDeserialize(using = IntegerDeserializer::class)
    val historyRefreshSeconds: BigInteger?,
    @param:JsonProperty("galleryVideoPreview") @param:JsonDeserialize(using = TextDeserializer::class)
    val galleryVideoPreview: String?,
    @param:JsonProperty("historyVideoPreview") @param:JsonDeserialize(using = TextDeserializer::class)
    val historyVideoPreview: String?,
)

/** The category `imageEditor` of `settings.yaml`, see [ImageEditorSettings]. */
internal data class ImageEditorDocument @JsonCreator constructor(
    @param:JsonProperty("zoomStep") @param:JsonDeserialize(using = NumberDeserializer::class)
    val zoomStep: Double?,
)

/** Reads the section `general`. */
internal class GeneralSectionDeserializer : SectionDeserializer<GeneralDocument>(GeneralDocument::class.java)

/** Reads the section `appearance`. */
internal class AppearanceSectionDeserializer : SectionDeserializer<AppearanceDocument>(AppearanceDocument::class.java)

/** Reads the section `imageEditor`. */
internal class ImageEditorSectionDeserializer : SectionDeserializer<ImageEditorDocument>(ImageEditorDocument::class.java)
