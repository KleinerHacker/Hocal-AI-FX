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

package org.pcsoft.app.hocal.app.data

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import tools.jackson.databind.annotation.JsonDeserialize

/**
 * `status.yaml` as it is read: the structure of the file, every value missing that the file does not give or that is
 * unusable. [MainWindowStatus] is what the application works with.
 */
internal data class StatusDocument @JsonCreator constructor(
    @param:JsonProperty("mainWindow") @param:JsonDeserialize(using = MainWindowSectionDeserializer::class)
    val mainWindow: MainWindowDocument?,
)

/** The entry `mainWindow` of `status.yaml`, see [MainWindowStatus]. */
internal data class MainWindowDocument @JsonCreator constructor(
    @param:JsonProperty("bounds") @param:JsonDeserialize(using = BoundsSectionDeserializer::class)
    val bounds: BoundsDocument?,
    @param:JsonProperty("maximized") @param:JsonDeserialize(using = FlagDeserializer::class)
    val maximized: Boolean?,
    @param:JsonProperty("dividers") @param:JsonDeserialize(using = DividersSectionDeserializer::class)
    val dividers: DividersDocument?,
)

/** The section `bounds` of a window, see [WindowBounds]. */
internal data class BoundsDocument @JsonCreator constructor(
    @param:JsonProperty("x") @param:JsonDeserialize(using = NumberDeserializer::class) val x: Double?,
    @param:JsonProperty("y") @param:JsonDeserialize(using = NumberDeserializer::class) val y: Double?,
    @param:JsonProperty("width") @param:JsonDeserialize(using = NumberDeserializer::class) val width: Double?,
    @param:JsonProperty("height") @param:JsonDeserialize(using = NumberDeserializer::class) val height: Double?,
)

/** The section `dividers` of the main window, see [MainWindowDividers]. */
internal data class DividersDocument @JsonCreator constructor(
    @param:JsonProperty("treeGallery") @param:JsonDeserialize(using = NumberDeserializer::class)
    val treeGallery: Double?,
)

/** Reads the entry `mainWindow`. */
internal class MainWindowSectionDeserializer : SectionDeserializer<MainWindowDocument>(MainWindowDocument::class.java)

/** Reads the section `bounds`. */
internal class BoundsSectionDeserializer : SectionDeserializer<BoundsDocument>(BoundsDocument::class.java)

/** Reads the section `dividers`. */
internal class DividersSectionDeserializer : SectionDeserializer<DividersDocument>(DividersDocument::class.java)
