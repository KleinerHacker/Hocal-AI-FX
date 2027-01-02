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

package org.pcsoft.app.hocal.app.ui.component.provider.videoeditor

/**
 * An operation the video editor offers to change a video, whatever it is operated with. It works on many pictures, so
 * it is not an image operation and shares nothing with one: what changes a video is asked for with a
 * [VideoEditRequest], whose computation gives a [VideoEdit].
 */
interface VideoOperation {
    /** Identifies the operation, unique among all operations of its kind. */
    val id: String

    /** The key of the name in the message bundle. */
    val textKey: String

    /** The name of the icon, see `HocalIcons`. */
    val icon: String

    /** The group the operation is shown in. */
    val group: VideoOperationGroup
}

/**
 * A group of video operations; a panel shows one pane per group.
 */
interface VideoOperationGroup {
    /** Identifies the group, unique among all groups. */
    val id: String

    /** The key of the title in the message bundle. */
    val titleKey: String
}

/** The group "Color Filters", that of the filters which change the colours of a video. */
data object ColorFilterVideoOperationGroup : VideoOperationGroup {
    override val id: String = "color"
    override val titleKey: String = "component.videoOperation.group.color"
}

/** The group "General" of the tools. */
data object GeneralVideoOperationGroup : VideoOperationGroup {
    override val id: String = "general"
    override val titleKey: String = "component.videoOperation.group.general"
}
