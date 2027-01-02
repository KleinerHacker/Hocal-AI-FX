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

/**
 * `status.yaml` as it is read: the structure of the file, every value missing that the file does not give or that is
 * unusable. [MainWindowStatus], [ImageEditorWindowStatus] and
 * [VideoEditorWindowStatus] are what the application works with.
 */
internal data class StatusDocument @JsonCreator constructor(
    @param:JsonProperty("mainWindow") @param:JsonDeserialize(using = MainWindowSectionDeserializer::class)
    val mainWindow: MainWindowDocument?,
    @param:JsonProperty("imageEditorWindow")
    @param:JsonDeserialize(using = ImageEditorWindowSectionDeserializer::class)
    val imageEditorWindow: ImageEditorWindowDocument?,
    @param:JsonProperty("videoEditorWindow")
    @param:JsonDeserialize(using = VideoEditorWindowSectionDeserializer::class)
    val videoEditorWindow: VideoEditorWindowDocument?,
)

/** The entry `imageEditorWindow` of `status.yaml`, see [ImageEditorWindowStatus]. */
internal data class ImageEditorWindowDocument @JsonCreator constructor(
    @param:JsonProperty("bounds") @param:JsonDeserialize(using = BoundsSectionDeserializer::class)
    val bounds: BoundsDocument?,
    @param:JsonProperty("maximized") @param:JsonDeserialize(using = FlagDeserializer::class)
    val maximized: Boolean?,
    @param:JsonProperty("dividers") @param:JsonDeserialize(using = ImageEditorDividersSectionDeserializer::class)
    val dividers: ImageEditorDividersDocument?,
    @param:JsonProperty("tabs") @param:JsonDeserialize(using = ImageEditorTabsSectionDeserializer::class)
    val tabs: ImageEditorTabsDocument?,
    @param:JsonProperty("zoom") @param:JsonDeserialize(using = NumberDeserializer::class)
    val zoom: Double?,
    @param:JsonProperty("groups") @param:JsonDeserialize(using = ImageEditorGroupsSectionDeserializer::class)
    val groups: ImageEditorGroupsDocument?,
)

/** The section `dividers` of the editor window, see [ImageEditorWindowDividers]. */
internal data class ImageEditorDividersDocument @JsonCreator constructor(
    @param:JsonProperty("toolsImage") @param:JsonDeserialize(using = NumberDeserializer::class)
    val toolsImage: Double?,
    @param:JsonProperty("imagePanels") @param:JsonDeserialize(using = NumberDeserializer::class)
    val imagePanels: Double?,
    @param:JsonProperty("filtersHistory") @param:JsonDeserialize(using = NumberDeserializer::class)
    val filtersHistory: Double?,
)

/** The section `tabs` of the editor window, see [ImageEditorWindowTabs]. */
internal data class ImageEditorTabsDocument @JsonCreator constructor(
    @param:JsonProperty("rightTop") @param:JsonDeserialize(using = TextDeserializer::class)
    val rightTop: String?,
)

/** The section `groups` of the editor window, see [ImageEditorWindowGroups]. */
internal data class ImageEditorGroupsDocument @JsonCreator constructor(
    @param:JsonProperty("tools") @param:JsonDeserialize(using = TextDeserializer::class)
    val tools: String?,
    @param:JsonProperty("filters") @param:JsonDeserialize(using = TextDeserializer::class)
    val filters: String?,
)

/** The entry `videoEditorWindow` of `status.yaml`, see [VideoEditorWindowStatus]. */
internal data class VideoEditorWindowDocument @JsonCreator constructor(
    @param:JsonProperty("bounds") @param:JsonDeserialize(using = BoundsSectionDeserializer::class)
    val bounds: BoundsDocument?,
    @param:JsonProperty("maximized") @param:JsonDeserialize(using = FlagDeserializer::class)
    val maximized: Boolean?,
    @param:JsonProperty("dividers") @param:JsonDeserialize(using = VideoEditorDividersSectionDeserializer::class)
    val dividers: VideoEditorDividersDocument?,
    @param:JsonProperty("tabs") @param:JsonDeserialize(using = VideoEditorTabsSectionDeserializer::class)
    val tabs: VideoEditorTabsDocument?,
    @param:JsonProperty("groups") @param:JsonDeserialize(using = VideoEditorGroupsSectionDeserializer::class)
    val groups: VideoEditorGroupsDocument?,
    @param:JsonProperty("volume") @param:JsonDeserialize(using = NumberDeserializer::class)
    val volume: Double?,
    @param:JsonProperty("loop") @param:JsonDeserialize(using = FlagDeserializer::class)
    val loop: Boolean?,
    @param:JsonProperty("playRange") @param:JsonDeserialize(using = FlagDeserializer::class)
    val playRange: Boolean?,
)

/** The section `dividers` of the video window, see [VideoEditorWindowDividers]. */
internal data class VideoEditorDividersDocument @JsonCreator constructor(
    @param:JsonProperty("toolsVideo") @param:JsonDeserialize(using = NumberDeserializer::class)
    val toolsVideo: Double?,
    @param:JsonProperty("videoPanels") @param:JsonDeserialize(using = NumberDeserializer::class)
    val videoPanels: Double?,
    @param:JsonProperty("filtersHistory") @param:JsonDeserialize(using = NumberDeserializer::class)
    val filtersHistory: Double?,
)

/** The section `tabs` of the video window, see [VideoEditorWindowTabs]. */
internal data class VideoEditorTabsDocument @JsonCreator constructor(
    @param:JsonProperty("rightTop") @param:JsonDeserialize(using = TextDeserializer::class)
    val rightTop: String?,
)

/** The section `groups` of the video window, see [VideoEditorWindowGroups]. */
internal data class VideoEditorGroupsDocument @JsonCreator constructor(
    @param:JsonProperty("tools") @param:JsonDeserialize(using = TextDeserializer::class)
    val tools: String?,
    @param:JsonProperty("filters") @param:JsonDeserialize(using = TextDeserializer::class)
    val filters: String?,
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

/** Reads the entry `imageEditorWindow`. */
internal class ImageEditorWindowSectionDeserializer :
    SectionDeserializer<ImageEditorWindowDocument>(ImageEditorWindowDocument::class.java)

/** Reads the section `dividers` of the editor window. */
internal class ImageEditorDividersSectionDeserializer :
    SectionDeserializer<ImageEditorDividersDocument>(ImageEditorDividersDocument::class.java)

/** Reads the section `tabs` of the editor window. */
internal class ImageEditorTabsSectionDeserializer :
    SectionDeserializer<ImageEditorTabsDocument>(ImageEditorTabsDocument::class.java)

/** Reads the section `groups` of the editor window. */
internal class ImageEditorGroupsSectionDeserializer :
    SectionDeserializer<ImageEditorGroupsDocument>(ImageEditorGroupsDocument::class.java)

/** Reads the entry `videoEditorWindow`. */
internal class VideoEditorWindowSectionDeserializer :
    SectionDeserializer<VideoEditorWindowDocument>(VideoEditorWindowDocument::class.java)

/** Reads the section `dividers` of the video window. */
internal class VideoEditorDividersSectionDeserializer :
    SectionDeserializer<VideoEditorDividersDocument>(VideoEditorDividersDocument::class.java)

/** Reads the section `tabs` of the video window. */
internal class VideoEditorTabsSectionDeserializer :
    SectionDeserializer<VideoEditorTabsDocument>(VideoEditorTabsDocument::class.java)

/** Reads the section `groups` of the video window. */
internal class VideoEditorGroupsSectionDeserializer :
    SectionDeserializer<VideoEditorGroupsDocument>(VideoEditorGroupsDocument::class.java)

/** Reads the section `bounds`. */
internal class BoundsSectionDeserializer : SectionDeserializer<BoundsDocument>(BoundsDocument::class.java)

/** Reads the section `dividers`. */
internal class DividersSectionDeserializer : SectionDeserializer<DividersDocument>(DividersDocument::class.java)
